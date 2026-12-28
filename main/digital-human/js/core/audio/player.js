// 音频播放模块（纯 PCM 下行：服务端直接下发 16bit 小端裸流）
import BlockingQueue from '../../utils/blocking-queue.js?v=0207';
import { log } from '../../utils/logger.js?v=0207';
import { createStreamingContext } from './stream-context.js?v=0207';

// Audio Player Category
export class AudioPlayer {
    constructor() {
        // 音频参数
        this.SAMPLE_RATE = 16000;           // 采集/上行采样率，也是 AudioContext 速率
        this.DOWNLINK_SAMPLE_RATE = 16000;  // 下行采样率，以服务端 hello 回显为准
        this.CHANNELS = 1;
        this.MIN_AUDIO_DURATION = 0.12;

        // Status
        this.audioContext = null;
        this.streamingContext = null;
        this.queue = new BlockingQueue();
        this.isPlaying = false;
    }

    // Get or createAudioContext
    getAudioContext() {
        if (!this.audioContext) {
            this.audioContext = new (window.AudioContext || window.webkitAudioContext)({
                sampleRate: this.SAMPLE_RATE,
                latencyHint: 'interactive'
            });
            log('Created audio context with sample rate: ' + this.SAMPLE_RATE + 'Hz', 'debug');
        }
        return this.audioContext;
    }

    // 按服务端回显更新下行采样率（裸 PCM 没有容器头，只能听服务端的）
    setDownlinkSampleRate(rate) {
        if (!rate || rate === this.DOWNLINK_SAMPLE_RATE) return;
        this.DOWNLINK_SAMPLE_RATE = rate;
        if (this.streamingContext) {
            this.streamingContext.sampleRate = rate;
        }
        log(`下行采样率设置为 ${rate}Hz`, 'info');
    }

    // Start Audio Buffer
    async startAudioBuffering() {
        log("Starting audio buffering...", 'info');

        const timeout = 400;
        while (true) {
            const packets = await this.queue.dequeue(
                6,
                timeout,
                (count) => {
                    log(`Buffer timeout: ${count} buffered packets; starting playback.`, 'info');
                }
            );
            if (packets.length) {
                log(`Buffered ${packets.length} audio packets; starting playback.`, 'info');
                this.streamingContext.pushAudioBuffer(packets);
            }

            while (true) {
                const data = await this.queue.dequeue(99, 30);
                if (data.length) {
                    this.streamingContext.pushAudioBuffer(data);
                } else {
                    break;
                }
            }
        }
    }

    // Play buffered audio
    async playBufferedAudio() {
        try {
            this.audioContext = this.getAudioContext();

            if (!this.streamingContext) {
                this.streamingContext = createStreamingContext(
                    this.audioContext,
                    this.DOWNLINK_SAMPLE_RATE,
                    this.CHANNELS,
                    this.MIN_AUDIO_DURATION
                );
            }

            this.streamingContext.decodePcmFrames();
            this.streamingContext.startPlaying();

        } catch (error) {
            log(`Error playing buffered audio: ${error.message}`, 'error');
            this.isPlaying = false;
            this.streamingContext = null;
        }
    }

    // 添加音频数据到队列
    enqueueAudioData(pcmData) {
        if (pcmData.length > 0) {
            this.queue.enqueue(pcmData);
        } else {
            log('Received an empty audio frame; it may be an end-of-stream marker.', 'warning');
            if (this.isPlaying && this.streamingContext) {
                this.streamingContext.endOfStream = true;
            }
        }
    }

    // 启动播放系统
    async start() {
        this.playBufferedAudio();
        this.startAudioBuffering();
    }

    // Get Audio Package Statistics
    getAudioStats() {
        if (!this.streamingContext) {
            return {
                pendingDecode: 0,
                pendingPlay: 0,
                totalPending: 0
            };
        }

        const pendingDecode = this.streamingContext.getPendingDecodeCount();
        const pendingPlay = this.streamingContext.getPendingPlayCount();

        return {
            pendingDecode,  // 待处理包数
            pendingPlay,    // 待播放包数
            totalPending: pendingDecode + pendingPlay  // 总待处理包数
        };
    }

    // Empty all audio buffers and stop playing
    clearAllAudio() {
        log('AudioPlayer: clearing all audio.', 'info');

        // Empty receiving queue (use)clearMethod to keep object references）
        this.queue.clear();

        // Clear all buffers in the context of the flow
        if (this.streamingContext) {
            this.streamingContext.clearAllBuffers();
        }

        log('AudioPlayer: audio cleared.', 'success');
    }
}

// Create Single Case
let audioPlayerInstance = null;

export function getAudioPlayer() {
    if (!audioPlayerInstance) {
        audioPlayerInstance = new AudioPlayer();
    }
    return audioPlayerInstance;
}
