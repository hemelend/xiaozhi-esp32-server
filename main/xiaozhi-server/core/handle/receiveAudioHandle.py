import time
import json
import asyncio
import uuid
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from core.connection import ConnectionHandler
from core.utils.util import audio_to_conn_data
from core.handle.abortHandle import handleAbortMessage
from core.handle.intentHandler import handle_user_intent
from core.utils.output_counter import check_device_output_limit
from core.handle.sendAudioHandle import send_stt_message, SentenceType

TAG = __name__


async def handleAudioMessage(conn: "ConnectionHandler", pcm_frame):
    # Check whether anyone is speaking in the current segment.
    have_voice = conn.vad.is_vad(conn, pcm_frame)
    # Temporarily ignore VAD detection if the device has just been woken up.
    if hasattr(conn, "just_woken_up") and conn.just_woken_up:
        have_voice = False
        # Resume VAD detection after a short delay.
        if not hasattr(conn, "vad_resume_task") or conn.vad_resume_task.done():
            conn.vad_resume_task = asyncio.create_task(resume_vad_detection(conn))
        return
    # Server-side AEC requires interruptions to be triggered in real time.
    if conn.client_aec and have_voice:
        if conn.client_is_speaking and conn.client_listen_mode != "manual":
            # 服务端基于当前 VAD 触发，不存在设备消息迟到问题，跳过残留判定
            await handleAbortMessage(conn, from_device=False)
    # 设备长时间空闲检测，用于say goodbye
    await no_voice_close_connect(conn, have_voice)
    # Receive audio.
    await conn.asr.receive_audio(conn, pcm_frame, have_voice)


async def resume_vad_detection(conn: "ConnectionHandler"):
    # Wait two seconds before resuming VAD detection.
    await asyncio.sleep(2)
    conn.just_woken_up = False


async def startToChat(conn: "ConnectionHandler", text, speaker=None):
    """speaker: 本轮声纹身份快照，随调用链传递。"""
    # 检查输入是否是JSON格式（包含说话人信息）
    speaker_name = None
    actual_text = text

    try:
        # Try to parse the input as JSON.
        if text.strip().startswith("{") and text.strip().endswith("}"):
            data = json.loads(text)
            if "speaker" in data and "content" in data:
                speaker_name = data["speaker"]
                actual_content = data["content"]
                conn.logger.bind(tag=TAG).info(f"Can not open message: {speaker_name}")

                # Preserve the {"speaker":...} JSON only on the speaker's first occurrence,
                # allowing the model to address them naturally once. Use plain text in
                # subsequent turns to avoid repeatedly prompting the model to use their name.
                if speaker_name not in conn.introduced_speakers:
                    conn.introduced_speakers.add(speaker_name)
                    actual_text = text
                else:
                    actual_text = actual_content
            elif "content" in data:
                # FunASR and similar systems return {"content","language","emotion"}.
                # Pass only the recognized text to the LLM so the entire JSON is not
                # added to the conversation history.
                actual_text = data["content"]
    except (json.JSONDecodeError, KeyError):
        # If parsing fails, continue with the original text.
        pass

    # 说话人名供提示词注入；声纹身份走 speaker 快照，不挂连接
    conn.current_speaker = speaker_name

    if conn.need_bind:
        await check_bind_device(conn)
        return

    # Check whether today's output exceeds the configured character limit.
    if conn.max_output_size > 0:
        if check_device_output_limit(
            conn.headers.get("device-id"), conn.max_output_size
        ):
            await max_out_size(conn)
            return

    # Do not interrupt currently playing content in manual mode.
    if conn.client_is_speaking and conn.client_listen_mode != "manual":
        # 轮前 barge-in：sentence_id 尚未换轮，残留判定会误判为上一轮残留而吞掉
        await handleAbortMessage(conn, from_device=False)

    # 首先进行意图分析，使用实际文本内容
    intent_handled = await handle_user_intent(conn, actual_text, speaker=speaker)

    if intent_handled:
        # Do not start a chat if the intent has already been handled.
        return

    # If the intent was not handled, continue the regular chat flow using the actual text.
    await send_stt_message(conn, actual_text)

    # 准备开始新会话
    # 在提交前确定轮次，避免线程池调度顺序让旧请求覆盖新轮次。
    sentence_id = uuid.uuid4().hex
    conn.sentence_id = sentence_id
    conn.client_abort = False
    conn.executor.submit(
        conn.chat, actual_text, depth=0, speaker=speaker,
        current_sentence_id=sentence_id,
    )


async def no_voice_close_connect(conn: "ConnectionHandler", have_voice):
    if have_voice:
        conn.last_activity_time = time.time() * 1000
        return
    # Check for a timeout only if the timestamp has been initialized.
    if conn.last_activity_time > 0.0:
        no_voice_time = time.time() * 1000 - conn.last_activity_time
        close_connection_no_voice_time = int(
            conn.config.get("close_connection_no_voice_time", 120)
        )
        if (
            not conn.close_after_chat
            and no_voice_time > 1000 * close_connection_no_voice_time
        ):
            conn.close_after_chat = True
            conn.client_abort = False
            end_prompt = conn.config.get("end_prompt", {})
            if end_prompt and end_prompt.get("enable", True) is False:
                conn.logger.bind(tag=TAG).info("Closing the dialogue without sending a closing message")
                await conn.close()
                return
            prompt = end_prompt.get("prompt")
            if not prompt:
                prompt = "Please.```Time travels fast.```In the future, let's end this conversation with emotion and perseverance.。！"
            await startToChat(conn, prompt)


async def max_out_size(conn: "ConnectionHandler"):
    # Play a prompt when the maximum output length is exceeded.
    conn.client_abort = False
    text = "I'm sorry, I'm busy. We'll talk about it tomorrow at this time. See you tomorrow. Bye.！"
    await send_stt_message(conn, text)
    file_path = "config/assets/max_output_size.wav"
    audio_packets = await audio_to_conn_data(conn, file_path)
    conn.tts.tts_audio_queue.put((SentenceType.LAST, audio_packets, text))
    conn.close_after_chat = True


async def check_bind_device(conn: "ConnectionHandler"):
    if conn.bind_code:
        # Ensure bind_code contains six digits.
        if len(conn.bind_code) != 6:
            conn.logger.bind(tag=TAG).error(f"Invalid binding code format: {conn.bind_code}")
            text = "Malformed binding code, check configuration。"
            await send_stt_message(conn, text)
            return

        text = f"Login control panel, enter{conn.bind_code}，Tie Devices。"
        await send_stt_message(conn, text)

        # Play the prompt audio.
        music_path = "config/assets/bind_code.wav"
        audio_packets = await audio_to_conn_data(conn, music_path)
        conn.tts.tts_audio_queue.put((SentenceType.FIRST, audio_packets, text))

        # Play each digit.
        for i in range(6):  # Ensure that only six digits are played.
            try:
                digit = conn.bind_code[i]
                num_path = f"config/assets/bind_code/{digit}.wav"
                num_packets = await audio_to_conn_data(conn, num_path)
                conn.tts.tts_audio_queue.put((SentenceType.MIDDLE, num_packets, None))
            except Exception as e:
                conn.logger.bind(tag=TAG).error(f"Failed to play digital audio: {e}")
                continue
        conn.tts.tts_audio_queue.put((SentenceType.LAST, [], None))
    else:
        # Play the unbound-device prompt.
        conn.client_abort = False
        text = f"Could not close temporary folder: %s OTAAddress, then recompile solidware。"
        await send_stt_message(conn, text)
        music_path = "config/assets/bind_not_found.wav"
        audio_packets = await audio_to_conn_data(conn, music_path)
        conn.tts.tts_audio_queue.put((SentenceType.LAST, audio_packets, text))
