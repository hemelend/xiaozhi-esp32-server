# IndexTTS Streaming Integration Guide

## Prerequisites
### 1. Clone the project
```bash 
git clone https://github.com/Ksuriuri/index-tts-vllm.git
```
Change to the cloned repository:
```bash
cd index-tts-vllm
```
Check out the version used with vLLM 0.10.2:
```bash
git checkout 224e8d5e5c8f66801845c66b30fa765328fd0be3
```

### 2. Create and activate a Conda environment
```bash 
conda create -n index-tts-vllm python=3.12
conda activate index-tts-vllm
```

### 3. Install PyTorch 2.8.0
#### Check the maximum CUDA version supported by your GPU and the installed CUDA version
```bash
nvidia-smi
nvcc --version
``` 
#### Maximum CUDA version supported by the driver
```bash
CUDA Version: 12.8
```
#### Installed CUDA compiler version
```bash
Cuda compilation tools, release 12.8, V12.8.89
```
#### Install PyTorch for the supported CUDA version
```bash
pip install torch torchvision
```
This guide uses PyTorch 2.8.0 with vLLM 0.10.2. For installation options, see the [official PyTorch instructions](https://pytorch.org/get-started/locally/).

### 4. Install dependencies
```bash 
pip install -r requirements.txt
```

### 5. Download model weights
#### Option 1: Download and convert the official weights
Download the official weights to any local directory. This guide supports IndexTTS-1.5.
| HuggingFace                                                   | ModelScope                                                          |
|---------------------------------------------------------------|---------------------------------------------------------------------|
| [IndexTTS](https://huggingface.co/IndexTeam/Index-TTS)        | [IndexTTS](https://modelscope.cn/models/IndexTeam/Index-TTS)        |
| [IndexTTS-1.5](https://huggingface.co/IndexTeam/IndexTTS-1.5) | [IndexTTS-1.5](https://modelscope.cn/models/IndexTeam/IndexTTS-1.5) |

The following example downloads the model from ModelScope.
#### Install and initialize Git LFS if needed
```bash
sudo apt-get install git-lfs
git lfs install
```
Create a model directory and download the model:
```bash 
mkdir model_dir
cd model_dir
git clone https://www.modelscope.cn/IndexTeam/IndexTTS-1.5.git
```

#### Convert the model weights
```bash 
bash convert_hf_format.sh /path/to/your/model_dir
```
For example, if the IndexTTS-1.5 model is in `model_dir`, run:
```bash
bash convert_hf_format.sh model_dir/IndexTTS-1.5
```
This converts the official weights to a version compatible with the Transformers library and saves them in the `vllm` subdirectory of the model directory. vLLM can then load the converted weights.

### 6. Adapt the API response for this project
The API response format is not compatible with this project. Update the endpoint to return raw audio data:
```bash
vi api_server.py
```
```bash 
@app.post("/tts", responses={
    200: {"content": {"application/octet-stream": {}}},
    500: {"content": {"application/json": {}}}
})
async def tts_api(request: Request):
    try:
        data = await request.json()
        text = data["text"]
        character = data["character"]

        global tts
        sr, wav = await tts.infer_with_ref_audio_embed(character, text)

        return Response(content=wav.tobytes(), media_type="application/octet-stream")
        
    except Exception as ex:
        tb_str = ''.join(traceback.format_exception(type(ex), ex, ex.__traceback__))
        print(tb_str)
        return JSONResponse(
            status_code=500,
            content={
                "status": "error",
                "error": str(tb_str)
            }
        )
```

### 7. Create a startup script
Run the script from the appropriate Conda environment.
```bash 
vi start_api.sh
```
Paste the following into the file and save it. Replace `/home/system/index-tts-vllm/model_dir/IndexTTS-1.5` with the actual model path.
```bash
# Activate the Conda environment.
conda activate index-tts-vllm 
echo "Activated the project Conda environment."
sleep 2
# Find the process using port 11996.
PID_VLLM=$(sudo netstat -tulnp | grep 11996 | awk '{print $7}' | cut -d'/' -f1)

# Check whether a process was found.
if [ -z "$PID_VLLM" ]; then
  echo "No process is using port 11996."
else
  echo "Found process $PID_VLLM using port 11996."
  # Try a regular termination first, then wait two seconds.
  kill $PID_VLLM
  sleep 2
  # Check whether the process is still running.
  if ps -p $PID_VLLM > /dev/null; then
    echo "The process is still running; forcefully terminating it..."
    kill -9 $PID_VLLM
  fi
  echo "Terminated process $PID_VLLM."
fi

# Find VLLM EngineCore processes.
GPU_PIDS=$(ps aux | grep -E "VLLM|EngineCore" | grep -v grep | awk '{print $2}')

# Check whether any process IDs were found.
if [ -z "$GPU_PIDS" ]; then
  echo "No VLLM-related processes found."
else
  echo "Found VLLM-related process(es): $GPU_PIDS."
  # Try a regular termination first, then wait two seconds.
  kill $GPU_PIDS
  sleep 2
  # Check whether the processes are still running.
  if ps -p $GPU_PIDS > /dev/null; then
    echo "The processes are still running; forcefully terminating them..."
    kill -9 $GPU_PIDS
  fi
  echo "Terminated process(es) $GPU_PIDS."
fi

# Create the temporary directory if it does not exist.
mkdir -p tmp

# Run api_server.py in the background and write logs to tmp/server.log.
nohup python api_server.py --model_dir /home/system/index-tts-vllm/model_dir/IndexTTS-1.5 --port 11996 > tmp/server.log 2>&1 &
echo "api_server.py is running in the background. See tmp/server.log for logs."
```
Make the script executable and run it:
```bash 
chmod +x start_api.sh
./start_api.sh
```
The script writes logs to `tmp/server.log`. View them with:
```bash
tail -f tmp/server.log
```
If your GPU has sufficient memory, add the `----gpu_memory_utilization` startup parameter to adjust the amount of GPU memory used. The default is `0.25`.

## Voice configuration
IndexTTS-vLLM supports registering custom voices through a configuration file, including single-speaker and mixed-speaker voices.

Configure custom voices in `assets/speaker.json` in the project root.
### Configuration format
```bash
{
    "Speaker 1": [
        "path/to/audio1.wav",
        "path/to/audio2.wav"
    ],
    "Speaker 2": [
        "path/to/audio3.wav"
    ]
}
```
### Note
Restart the service after configuring a voice so it is registered. Add the corresponding speaker in the control panel. For a single-module deployment, select the corresponding voice instead.