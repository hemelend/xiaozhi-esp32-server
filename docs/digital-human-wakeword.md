# Start the Digital Human Wake-Word Service

## Overview

The test page uses **Sherpa-ONNX** for wake-word detection. It supports custom wake words and real-time testing with a lightweight keyword model.

## Awakening Word Model

### Download the model (required)

> **Important:** Model files are not included in the repository. Download and configure them before starting the service.

### Official model downloads

- **Available models:** <https://csukuangfj.github.io/sherpa/onnx/kws/pretrained_models/index.html>
- **Recommended model:** `sherpa-onnx-kws-zipformer-wenetspeech-3.3M-2024-01-01`

### Download and Configure Steps

#### 1. Download Model Package

```bash
# Option 1: Download directly (recommended).
cd main/digital-human/wakeword_runtime/
wget https://github.com/k2-fsa/sherpa-onnx/releases/download/kws-models/sherpa-onnx-kws-zipformer-wenetspeech-3.3M-2024-01-01.tar.bz2

# Extract the archive.
tar xvf sherpa-onnx-kws-zipformer-wenetspeech-3.3M-2024-01-01.tar.bz2

# Option 2: Download with ModelScope.
pip install modelscope
python -c "
from modelscope import snapshot_download
snapshot_download('pkufool/sherpa-onnx-kws-zipformer-wenetspeech-3.3M-2024-01-01', cache_dir='./models')
"
```

#### 2. Configure Model File

The downloaded model package contains the following files:

```
sherpa-onnx-kws-zipformer-wenetspeech-3.3M-2024-01-01/
├── encoder-epoch-12-avg-2-chunk-16-left-64.int8.onnx    # Faster inference
├── encoder-epoch-12-avg-2-chunk-16-left-64.onnx
├── encoder-epoch-99-avg-1-chunk-16-left-64.int8.onnx    # Faster inference
├── encoder-epoch-99-avg-1-chunk-16-left-64.onnx         # Higher accuracy
├── decoder-epoch-12-avg-2-chunk-16-left-64.onnx
├── decoder-epoch-99-avg-1-chunk-16-left-64.onnx         # Higher accuracy
├── joiner-epoch-12-avg-2-chunk-16-left-64.int8.onnx     # Faster inference
├── joiner-epoch-12-avg-2-chunk-16-left-64.onnx
├── joiner-epoch-99-avg-1-chunk-16-left-64.int8.onnx     # Faster inference
├── joiner-epoch-99-avg-1-chunk-16-left-64.onnx          # Higher accuracy
├── tokens.txt                    # Token map (required)
├── keywords_raw.txt              # May be included; optional and not used by the runtime
├── keywords.txt                  # Keyword list
├── test_wavs/                    # Optional test audio
├── configuration.json            # Optional model metadata
└── README.md                     # Optional documentation
```

#### 3. Select Profile

**Option 1: Prioritize accuracy (recommended)**

```bash
cd sherpa-onnx-kws-zipformer-wenetspeech-3.3M-2024-01-01

# Create the model directory.
mkdir -p ../models

# Copy the higher-accuracy epoch-99 FP32 model files.
cp encoder-epoch-99-avg-1-chunk-16-left-64.onnx ../models/encoder.onnx
cp decoder-epoch-99-avg-1-chunk-16-left-64.onnx ../models/decoder.onnx
cp joiner-epoch-99-avg-1-chunk-16-left-64.onnx ../models/joiner.onnx

# Copy the required supporting file.
cp tokens.txt ../models/tokens.txt
# Keep keywords_raw.txt if it is included; the runtime does not use it.
```

**Option 2: Prioritize speed**

```bash
cd sherpa-onnx-kws-zipformer-wenetspeech-3.3M-2024-01-01

# Create the model directory.
mkdir -p ../models

# Copy the faster epoch-99 INT8 model files.
cp encoder-epoch-99-avg-1-chunk-16-left-64.int8.onnx ../models/encoder.onnx
cp decoder-epoch-99-avg-1-chunk-16-left-64.onnx ../models/decoder.onnx
cp joiner-epoch-99-avg-1-chunk-16-left-64.int8.onnx ../models/joiner.onnx

# Copy the required supporting file.
cp tokens.txt ../models/tokens.txt
```

**Important:**

- Do not mix FP32 and INT8 files; use a consistent precision for all three model files.
- Prefer epoch-99 models. They have been trained longer than epoch-12 models and are generally more accurate.
- Required files: `encoder.onnx`, `decoder.onnx`, `joiner.onnx`, `tokens.txt`, and `keywords.txt`.

### Final model file structure

Place the configured model files in `wakeword_runtime/models/`. The full path is `main/digital-human/wakeword_runtime/models/`:

```
wakeword_runtime/models/
├── encoder.onnx      # Renamed encoder model
├── decoder.onnx      # Renamed decoder model
├── joiner.onnx       # Renamed joiner model
├── tokens.txt        # Pinyin token map (228-line version)
├── keywords.txt      # Keyword file (generated on first startup)
└── keywords_raw.txt  # Optional; not used by the runtime
```

## Start Mode

Run the following commands from `main/digital-human`:

```bash
pip install -r wakeword_runtime/requirements.txt
python start.py
```

After startup, the service is available at:

- Web page: `http://127.0.0.1:8006/index.html`
- WebSocket endpoint: `ws://127.0.0.1:8006/wakeword-ws`
- Health check: `http://127.0.0.1:8006/health`

To stop the service:

- Press `Ctrl+C` in the terminal.
- This stops the static page server, WebSocket bridge, and wake-word test process.

## Profile Description

The configuration file is [main/digital-human/wakeword_runtime/config.json](../main/digital-human/wakeword_runtime/config.json).

Key settings:

```json
{
  "wakeword": {
    "enabled": true
  },
  "model_dir": "models",
  "audio": {
    "input_device": null,
    "sample_rate": 16000,
    "channels": 1
  },
  "detector": {
    "num_threads": 4,
    "provider": "cpu",
    "max_active_paths": 2,
    "keywords_score": 1.8,
    "keywords_threshold": 0.1,
    "num_trailing_blanks": 1,
    "cooldown_seconds": 1.5
  },
  "logging": {
    "level": "INFO",
    "dir": "logs",
    "file": "wakeword-runtime.log"
  }
}
```

Configuration fields:

| Field | Description |
| --- | --- |
| `wakeword.enabled` | Enable local wake-word detection |
| `model_dir` | Directory containing the models and keyword files |
| `audio.input_device` | Microphone input device; defaults to the system device |
| `audio.sample_rate` | Sample rate; defaults to `16000` |
| `audio.channels` | Number of audio channels; defaults to `1` |
| `detector.num_threads` | Number of detector threads |
| `detector.provider` | Inference provider; usually `cpu` |
| `detector.max_active_paths` | Maximum number of active search paths |
| `detector.keywords_score` | Keyword boost score |
| `detector.keywords_threshold` | Detection threshold |
| `detector.num_trailing_blanks` | Number of trailing blank tokens |
| `detector.cooldown_seconds` | Cooldown between consecutive triggers |
| `logging.level` | Log level |
| `logging.dir` | Log directory |
| `logging.file` | Log file name |

## Recommended use process

### First run

1. Make sure the required model files, including `tokens.txt`, are in `models/`.
2. Confirm that `models/keywords.txt` exists.
3. Run `python start.py` from the `digital-human` directory.
4. Open `http://127.0.0.1:8006/index.html` in a browser.
5. Enter Settings Page Check“Wake up.”Configure

### Modify Wakeup

1. Open Digital Page Settings
2. Cut“Wake up.”Pages
3. Change the list of enabled states or awakening words
4. Click“Apply a wake-up call”
5. Whether to restart immediately based on the hint

### Disable waking words

1. Will“Enable local awakening”Change to Disable
2. Click“Apply a wake-up call”
3. It is recommended to restart immediately.

Disabled：

- Page and event bridge still available
- The awakening word detection will not continue
