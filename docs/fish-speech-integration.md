LoginAutoDL，Rental mirror
Select mirror:
```
PyTorch / 2.1.0 / 3.10(ubuntu22.04) / cuda 12.1
```

When the machine goes on,，Set Academic Acceleration
```
source /etc/network_turbo
```

Enter Task Directory
```
cd autodl-tmp/
```

Pull Item
```
git clone https://gitclone.com/github.com/fishaudio/fish-speech.git ; cd fish-speech
```

Installation Dependence
```
pip install -e.
```

If I'm wrong,，Installportaudio
```
apt-get install portaudio19-dev -y
```

Implementation after installation
```
pip install torch==2.3.1 torchvision==0.18.1 torchaudio==2.3.1 --index-url https://download.pytorch.org/whl/cu121
```

Download Model
```
cd tools
python download_models.py 
```

Run interface after downloading the model
```
python -m tools.api_server --listen 0.0.0.0:6006 
```

Then use the browser to get there.autodlExample Page
```
https://autodl.com/console/instance/list
```

Here's a picture of you clicking on the machine.`Custom services`button，Open port forwarding service
![Custom services](images/fishspeech/autodl-01.png)

Port forwarding service after completion，Your local computer opened the site.`http://localhost:6006/`，You can access it.fish-speechThe interface.
![Service Preview](images/fishspeech/autodl-02.png)


If you're a single-module deployment,，The core configuration is as follows:
```
selected_module:
  TTS: FishSpeech
TTS:
  FishSpeech:
    reference_audio: ["config/assets/wakeup_words.wav",]
    reference_text: ["哈啰啊，我是小智啦，声音好听的台湾女孩一枚，超开心认识你耶，最近在忙啥，别忘了给我来点有趣的料哦，我超爱听八卦的啦",]
    api_key: "123"
    api_url: "http://127.0.0.1:6006/v1/tts"
```

Then we restart the service.