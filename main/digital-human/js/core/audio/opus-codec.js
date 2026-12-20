import { log } from '../../utils/logger.js?v=0205';


// InspectionOpusIs the library loaded?
export function checkOpusLoaded() {
    try {
        // InspectionModuleExistence (global variables from local libraries)）
        if (typeof Module === 'undefined') {
            throw new Error('Opus library is not loaded; the Module object is missing.');
        }

        // Try firstModule.instance（libopus.jsLast Row Export Method）
        if (typeof Module.instance !== 'undefined' && typeof Module.instance._opus_decoder_get_size === 'function') {
            // UseModule.instanceGlobal Replace ObjectModuleObject
            window.ModuleInstance = Module.instance;
            log('Opus library loaded successfully (using Module.instance).', 'success');

            // 3Hide status after seconds
            const statusElement = document.getElementById('scriptStatus');
            if (statusElement) statusElement.style.display = 'none';
            return;
        }

        // If notModule.instance，Inspection globalModuleFunction
        if (typeof Module._opus_decoder_get_size === 'function') {
            window.ModuleInstance = Module;
            log('Opus library loaded successfully (using the global Module).', 'success');

            // 3Hide status after seconds
            const statusElement = document.getElementById('scriptStatus');
            if (statusElement) statusElement.style.display = 'none';
            return;
        }

        throw new Error('Opus decoding function not found; the Module structure may be incorrect.');
    } catch (err) {
        log(`Opus library failed to load; check that libopus.js exists and is valid: ${err.message}`, 'error');
    }
}


// CreateOpusEncoder
let opusEncoder = null;
export function initOpusEncoder() {
    try {
        if (opusEncoder) {
            return opusEncoder; // Already initialized.
        }

        if (!window.ModuleInstance) {
            log('Unable to create Opus encoder: ModuleInstance is unavailable.', 'error');
            return;
        }

        // Initialize oneOpusEncoder
        const mod = window.ModuleInstance;
        const sampleRate = 16000; // 16kHzSample Rate
        const channels = 1;       // Mono
        const application = 2048; // OPUS_APPLICATION_VOIP = 2048

        // Create Encoder
        opusEncoder = {
            channels: channels,
            sampleRate: sampleRate,
            frameSize: 960, // 60ms @ 16kHz = 60 * 16 = 960 samples
            maxPacketSize: 4000, // Maximum package size
            module: mod,

            // Initialise Encoder
            init: function () {
                try {
                    // Fetch Encoder Size
                    const encoderSize = mod._opus_encoder_get_size(this.channels);
                    log(`Opus encoder size: ${encoderSize} bytes`, 'info');

                    // Distribution Memory
                    this.encoderPtr = mod._malloc(encoderSize);
                    if (!this.encoderPtr) {
                        throw new Error("Unable to allocate encoder memory.");
                    }

                    // Initialise Encoder
                    const err = mod._opus_encoder_init(
                        this.encoderPtr,
                        this.sampleRate,
                        this.channels,
                        application
                    );

                    if (err < 0) {
                        throw new Error(`Opus encoder initialization failed: ${err}`);
                    }

                    // Set Bitrate (16kbps)
                    mod._opus_encoder_ctl(this.encoderPtr, 4002, 16000); // OPUS_SET_BITRATE

                    // Set Complexity (0-10, The better, the better.CPUMore use)
                    mod._opus_encoder_ctl(this.encoderPtr, 4010, 5);     // OPUS_SET_COMPLEXITY

                    // Settings for useDTX (Do not transmit silent frames)
                    mod._opus_encoder_ctl(this.encoderPtr, 4016, 1);     // OPUS_SET_DTX

                    log("Opus encoder initialization succeeded.", 'success');
                    return true;
                } catch (error) {
                    if (this.encoderPtr) {
                        mod._free(this.encoderPtr);
                        this.encoderPtr = null;
                    }
                    log(`Opus encoder initialization failed: ${error.message}`, 'error');
                    return false;
                }
            },

            // EncodePCMData asOpus
            encode: function (pcmData) {
                if (!this.encoderPtr) {
                    if (!this.init()) {
                        return null;
                    }
                }

                try {
                    const mod = this.module;

                    // Allocate memory for the PCM data.
                    const pcmPtr = mod._malloc(pcmData.length * 2); // 2Bytes/int16

                    // Copy the PCM data into the HEAP.
                    for (let i = 0; i < pcmData.length; i++) {
                        mod.HEAP16[(pcmPtr >> 1) + i] = pcmData[i];
                    }

                    // Distribute memory for output
                    const outPtr = mod._malloc(this.maxPacketSize);

                    // Encode
                    const encodedLen = mod._opus_encode(
                        this.encoderPtr,
                        pcmPtr,
                        this.frameSize,
                        outPtr,
                        this.maxPacketSize
                    );

                    if (encodedLen < 0) {
                        throw new Error(`Opus encoding failed: ${encodedLen}`);
                    }

                    // Copy Encoded Data
                    const opusData = new Uint8Array(encodedLen);
                    for (let i = 0; i < encodedLen; i++) {
                        opusData[i] = mod.HEAPU8[outPtr + i];
                    }

                    // Release Memory
                    mod._free(pcmPtr);
                    mod._free(outPtr);

                    return opusData;
                } catch (error) {
                    log(`Opus encoding error: ${error.message}`, 'error');
                    return null;
                }
            },

            // Destroy Encoder
            destroy: function () {
                if (this.encoderPtr) {
                    this.module._free(this.encoderPtr);
                    this.encoderPtr = null;
                }
            }
        };

        opusEncoder.init();
        return opusEncoder;
    } catch (error) {
        log(`Failed to create Opus encoder: ${error.message}`, 'error');
        return false;
    }
}