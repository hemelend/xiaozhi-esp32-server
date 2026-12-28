import BlockingQueue from '../../utils/blocking-queue.js?v=0207';
import { log } from '../../utils/logger.js?v=0207';

// 音频流播放上下文类：入队的是裸 PCM 帧（16bit 小端），无需解码
export class StreamingContext {
    constructor(audioContext, sampleRate, channels, minAudioDuration) {
        this.audioContext = audioContext;

        // 音频参数
        this.sampleRate = sampleRate;   // 服务端回显的下行采样率
        this.channels = channels;
        this.minAudioDuration = minAudioDuration;

        // 初始化队列和状态
        this.queue = [];          // 已转换的PCM队列。正在播放
        this.activeQueue = new BlockingQueue(); // 已转换的PCM队列。准备播放
        this.pendingAudioBufferQueue = [];  // 待处理的缓存队列
        this.audioBufferQueue = new BlockingQueue();  // 缓存队列
        this.playing = false;     // 是否正在播放
        this.endOfStream = false; // 是否收到结束信号
        this.source = null;       // 当前音频源
        this.totalSamples = 0;    // 累积的总样本数
        this.lastPlayTime = 0;    // 上次播放的时间戳
        this.scheduledEndTime = 0; // 已调度音频的结束时间

        // Initialize the analyzer node for Live2D.
        this.analyser = this.audioContext.createAnalyser();
        this.analyser.fftSize = 256;
    }

    // Cache the audio array.
    pushAudioBuffer(item) {
        this.audioBufferQueue.enqueue(...item);
    }

    // Get the cache queue to process. This is single-threaded, so continuous updates to
    // audioBufferQueue do not cause a race.
    async getPendingAudioBufferQueue() {
        // Wait for data and retrieve it.
        const data = await this.audioBufferQueue.dequeue();
        // Assign it to the queue awaiting processing.
        this.pendingAudioBufferQueue = data;
    }

    // 获取正在播放已转换的PCM队列，单线程：在activeQueue一直更新的状态下不会出现安全问题
    async getQueue(minSamples) {
        const num = minSamples - this.queue.length > 0 ? minSamples - this.queue.length : 1;

        // Wait for data and retrieve it.
        const tempArray = await this.activeQueue.dequeue(num);
        this.queue.push(...tempArray);
    }

    // 获取待处理帧数
    getPendingDecodeCount() {
        return this.audioBufferQueue.length + this.pendingAudioBufferQueue.length;
    }

    // 获取待播放样本数（按 60ms 一帧折算）
    getPendingPlayCount() {
        // Count the samples already in the queue.
        const queuedSamples = this.activeQueue.length + this.queue.length;

        // Count samples that have been scheduled but not yet played (in the Web Audio buffer).
        let scheduledSamples = 0;
        if (this.playing && this.scheduledEndTime) {
            const currentTime = this.audioContext.currentTime;
            const remainingTime = Math.max(0, this.scheduledEndTime - currentTime);
            scheduledSamples = Math.floor(remainingTime * this.sampleRate);
        }

        const totalSamples = queuedSamples + scheduledSamples;
        const samplesPerFrame = Math.floor(this.sampleRate * 0.06);
        return Math.ceil(totalSamples / samplesPerFrame);
    }

    // Clear all audio buffers.
    clearAllBuffers() {
        log('Clearing all audio buffers.', 'info');

        // Clear all queues while preserving object references.
        this.audioBufferQueue.clear();
        this.pendingAudioBufferQueue = [];
        this.activeQueue.clear();
        this.queue = [];

        // Stop the currently playing audio source.
        if (this.source) {
            try {
                this.source.stop();
                this.source.disconnect();
            } catch (e) {
                // Ignore errors from sources that have already stopped.
            }
            this.source = null;
        }

        // Reset the state.
        this.playing = false;
        this.scheduledEndTime = this.audioContext.currentTime;
        this.totalSamples = 0;

        log('Audio buffers cleared.', 'success');
    }

    // Get the analyzer node for Live2D.
    getAnalyser() {
        return this.analyser;
    }

    // 将裸 PCM 帧（16bit 小端）转换为 Float32 样本
    async decodePcmFrames() {
        while (true) {
            let sampleCount = 0;
            for (const frame of this.pendingAudioBufferQueue) {
                const int16Data = new Int16Array(
                    frame.buffer,
                    frame.byteOffset,
                    Math.floor(frame.byteLength / 2)
                );
                for (let i = 0; i < int16Data.length; i++) {
                    // 将[-32768,32767]范围转换为[-1,1]，统一使用32768.0避免不对称失真
                    this.activeQueue.enqueue(int16Data[i] / 32768.0);
                }
                sampleCount += int16Data.length;
            }

            if (sampleCount === 0) {
                        log('没有收到有效的PCM样本', 'debug');
            }
            this.totalSamples += sampleCount;

            await this.getPendingAudioBufferQueue();
        }
    }

    // Start audio playback.
    async startPlaying() {
        this.scheduledEndTime = this.audioContext.currentTime; // Tracks the end of scheduled audio

        while (true) {
            // Initial buffering: wait for enough samples before starting playback.
            const minSamples = this.sampleRate * this.minAudioDuration * 2;
            if (!this.playing && this.queue.length < minSamples) {
                await this.getQueue(minSamples);
            }
            this.playing = true;

            // Continue playing queued audio in small chunks.
            while (this.playing && this.queue.length > 0) {
                // 每次播放120ms的音频（2帧）
                const playDuration = 0.12;
                const targetSamples = Math.floor(this.sampleRate * playDuration);
                const actualSamples = Math.min(this.queue.length, targetSamples);

                if (actualSamples === 0) break;

                const currentSamples = this.queue.splice(0, actualSamples);
                // 缓冲区按服务端采样率创建，AudioContext 会自动重采样
                const audioBuffer = this.audioContext.createBuffer(this.channels, currentSamples.length, this.sampleRate);
                audioBuffer.copyToChannel(new Float32Array(currentSamples), 0);

                // Create the audio source.
                this.source = this.audioContext.createBufferSource();
                this.source.buffer = audioBuffer;

                // Schedule the playback time precisely.
                const currentTime = this.audioContext.currentTime;
                const startTime = Math.max(this.scheduledEndTime, currentTime);

                // Connect to the analyzer and output.
                this.source.connect(this.analyser);
                this.source.connect(this.audioContext.destination);

                log(`Scheduled ${currentSamples.length} samples for playback, approximately ${(currentSamples.length / this.sampleRate).toFixed(2)} seconds.`, 'debug');
                this.source.start(startTime);

                // Update the scheduled time for the next audio chunk.
                const duration = audioBuffer.duration;
                this.scheduledEndTime = startTime + duration;
                this.lastPlayTime = startTime;

                // Wait for more data if the queue does not contain enough.
                if (this.queue.length < targetSamples) {
                    break;
                }
            }

            // Wait for new data.
            await this.getQueue(minSamples);
        }
    }
}

// 创建streamingContext实例的工厂函数
export function createStreamingContext(audioContext, sampleRate, channels, minAudioDuration) {
    return new StreamingContext(audioContext, sampleRate, channels, minAudioDuration);
}
