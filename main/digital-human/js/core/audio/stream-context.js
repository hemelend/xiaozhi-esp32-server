import BlockingQueue from '../../utils/blocking-queue.js?v=0205';
import { log } from '../../utils/logger.js?v=0205';

// Audio stream playback context class.
export class StreamingContext {
    constructor(opusDecoder, audioContext, sampleRate, channels, minAudioDuration) {
        this.opusDecoder = opusDecoder;
        this.audioContext = audioContext;

        // Audio parameters.
        this.sampleRate = sampleRate;
        this.channels = channels;
        this.minAudioDuration = minAudioDuration;

        // Initialize queues and state.
        this.queue = [];          // decodedPCMQueue. Playing
        this.activeQueue = new BlockingQueue(); // decodedPCMQueue. Ready to play.
        this.pendingAudioBufferQueue = [];  // Cache queue to process
        this.audioBufferQueue = new BlockingQueue();  // Cache queue
        this.playing = false;     // Whether to play
        this.endOfStream = false; // Have you received an end signal?
        this.source = null;       // Current Audio Source
        this.totalSamples = 0;    // Total number of samples accumulated
        this.lastPlayTime = 0;    // Last time stamp played
        this.scheduledEndTime = 0; // End time of scheduled audio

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

    // Get the decoded PCM queue for playback. This is single-threaded, so continuous
    // updates to activeQueue do not cause a race.
    async getQueue(minSamples) {
        const num = minSamples - this.queue.length > 0 ? minSamples - this.queue.length : 1;

        // Wait for data and retrieve it.
        const tempArray = await this.activeQueue.dequeue(num);
        this.queue.push(...tempArray);
    }

    // Convert Int16 audio data to Float32 audio data.
    convertInt16ToFloat32(int16Data) {
        const float32Data = new Float32Array(int16Data.length);
        for (let i = 0; i < int16Data.length; i++) {
            // Map the range [-32768, 32767] to [-1, 1]. Always divide by 32768.0 to
            // avoid asymmetric distortion.
            float32Data[i] = int16Data[i] / 32768.0;
        }
        return float32Data;
    }

    // Get the number of packets awaiting decoding.
    getPendingDecodeCount() {
        return this.audioBufferQueue.length + this.pendingAudioBufferQueue.length;
    }

    // Get the number of samples awaiting playback (converted to packets at 960 samples per packet).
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
        return Math.ceil(totalSamples / 960);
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

    // Decode Opus data to PCM.
    async decodeOpusFrames() {
        if (!this.opusDecoder) {
            log('Opus decoder is not initialized; unable to decode.', 'error');
            return;
        } else {
            log('Starting Opus decoder.', 'info');
        }

        while (true) {
            let decodedSamples = [];
            for (const frame of this.pendingAudioBufferQueue) {
                try {
                    // Decode using the Opus decoder.
                    const frameData = this.opusDecoder.decode(frame);
                    if (frameData && frameData.length > 0) {
                        // Convert to Float32.
                        const floatData = this.convertInt16ToFloat32(frameData);
                        // Use a loop instead of the spread operator.
                        for (let i = 0; i < floatData.length; i++) {
                            decodedSamples.push(floatData[i]);
                        }
                    }
                } catch (error) {
                    log("Opus decoding failed: " + error.message, 'error');
                }
            }

            if (decodedSamples.length > 0) {
                // Use a loop instead of the spread operator.
                for (let i = 0; i < decodedSamples.length; i++) {
                    this.activeQueue.enqueue(decodedSamples[i]);
                }
                this.totalSamples += decodedSamples.length;
            } else {
                log('No samples were decoded successfully.', 'warning');
            }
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
                // Play 120 ms of audio at a time (two Opus packets).
                const playDuration = 0.12;
                const targetSamples = Math.floor(this.sampleRate * playDuration);
                const actualSamples = Math.min(this.queue.length, targetSamples);

                if (actualSamples === 0) break;

                const currentSamples = this.queue.splice(0, actualSamples);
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

// Factory function for creating a streamingContext instance.
export function createStreamingContext(opusDecoder, audioContext, sampleRate, channels, minAudioDuration) {
    return new StreamingContext(opusDecoder, audioContext, sampleRate, channels, minAudioDuration);
}