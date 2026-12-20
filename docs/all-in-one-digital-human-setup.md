# All-in-One Digital Human Setup Guide

This guide describes how to deploy a complete digital human system on x86 hardware, such as a mini PC or desktop computer. The setup provides:
- Automatic login and a full-screen kiosk browser that opens a specified web page
- A background wake-word detection service for voice interaction

> **Note:** The examples use an Intel N100 mini PC (Rainbow QN10-100B4) running Ubuntu 24.04 LTS. Adjust the instructions for other x86 systems, especially network and audio-device settings.

## Applicable environment

| Item | Details |
|------|------|
| Example hardware | Rainbow QN10-100B4 (Intel N100) |
| Operating systems | Ubuntu 24.04 LTS (Noble Numbat) |
| Example user | `xz` (replace with your username) |
| Network | Wi-Fi with a static IP (you can use Ethernet instead) |

## Deployment process

1. Initialize the system (configure package sources and networking)
2. Install graphical components and Kiosk Browser
3. Configure automatic login and the graphical session
4. Deploy the wake-word service (Python environment and microphone)
5. Optimise startup speed and hide startup information

---


### Initialize the system

```
sudo cp /etc/apt/sources.list /etc/apt/sources.list.bak

sudo tee /etc/apt/sources.list > /dev/null <<EOF
deb http://mirrors.aliyun.com/ubuntu/ noble main restricted universe multiverse
# deb-src http://mirrors.aliyun.com/ubuntu/ noble main restricted universe multiverse

deb http://mirrors.aliyun.com/ubuntu/ noble-security main restricted universe multiverse
# deb-src http://mirrors.aliyun.com/ubuntu/ noble-security main restricted universe multiverse

deb http://mirrors.aliyun.com/ubuntu/ noble-updates main restricted universe multiverse
# deb-src http://mirrors.aliyun.com/ubuntu/ noble-updates main restricted universe multiverse

deb http://mirrors.aliyun.com/ubuntu/ noble-proposed main restricted universe multiverse
# deb-src http://mirrors.aliyun.com/ubuntu/ noble-proposed main restricted universe multiverse

deb http://mirrors.aliyun.com/ubuntu/ noble-backports main restricted universe multiverse
# deb-src http://mirrors.aliyun.com/ubuntu/ noble-backports main restricted universe multiverse
EOF

echo 'Acquire::ForceIPv4 "true";' | sudo tee /etc/apt/apt.conf.d/99force-ipv4
```


Install NetworkManager if it is not already installed:

Bash

```
sudo apt update
sudo apt install network-manager -y
sudo systemctl start NetworkManager
sudo systemctl enable NetworkManager
```


Configure Wi-Fi credentials and a static IP address:

> **Note:** Replace the example Wi-Fi name, password, and IP addresses below with your own values.

Bash

```
sudo nmcli device wifi connect "MERCURY_1812" password "12345678"

sudo nmcli connection modify "MERCURY_1812" ipv4.addresses "192.168.0.86/24" ipv4.gateway "192.168.0.1" ipv4.dns "8.8.8.8,114.114.114.114" ipv4.method "manual"

sudo nmcli connection up "MERCURY_1812"
```


### Step 1: Install the graphical components and browser

This setup intentionally avoids a full desktop environment such as GNOME or KDE. It installs only the display drivers, the lightweight Openbox window manager, a mouse-hiding utility, and a Chromium-based browser.

Bash

```
sudo timedatectl set-timezone Asia/Shanghai


sudo apt install net-tools vim fonts-wqy-microhei fonts-wqy-zenhei alsa-utils pulseaudio -y
sudo apt install --no-install-recommends xserver-xorg x11-xserver-utils xinit openbox unclutter -y

wget https://dl.google.com/linux/direct/google-chrome-stable_current_amd64.deb
sudo apt install ./google-chrome-stable_current_amd64.deb -y
rm google-chrome-stable_current_amd64.deb

sudo apt purge snapd -y

```

### Step 2: Configure automatic login on TTY1

Configure a systemd service override so the system automatically logs in as `xz` at startup. Replace `xz` with your username. The commands below write the configuration directly, avoiding manual editor changes.

**1. Create the override directory:**

Bash

```
sudo mkdir -p /etc/systemd/system/getty@tty1.service.d/
```

**2. Add the automatic-login rule:**

Bash

```
echo -e "[Service]\nExecStart=\nExecStart=-/sbin/agetty --autologin xz --noclear %I \$TERM" | sudo tee /etc/systemd/system/getty@tty1.service.d/override.conf
```

**3. Reload systemd and set the default target:**

Bash

```
sudo systemctl daemon-reload
sudo systemctl set-default multi-user.target
```

### Step 3: Start the graphical session automatically

After automatic login, the system is at a text console. Configure it to start the X11 graphical session automatically.

**1. Start X automatically from the login profile:**

Append this block to your profile:

Bash

```
cat << 'EOF' >> ~/.bash_profile
if [ -z "$DISPLAY" ] && [ "$(fgconsole)" -eq 1 ]; then
    exec startx
fi
EOF
```

**2. Configure `startx` to launch Openbox:**

Bash

```
echo "exec openbox-session" > ~/.xinitrc
```

### Step 4: Configure Openbox and the browser

This step disables screen blanking, hides the mouse, and launches the browser in kiosk mode. The browser runs in a loop so it restarts if it exits unexpectedly.

**1. Create the Openbox configuration directory:**

Bash

```
mkdir -p ~/.config/openbox
```

**2. Create the autostart script:**

Write the following script to the autostart file:

Bash

```
cat << 'EOF' > ~/.config/openbox/autostart
# Disable screen blanking and power management
xset -dpms
xset s noblank
xset s off

# Hide the mouse cursor
unclutter -idle 0.1 -root &

# Restart Chromium if it exits
while true; do
    google-chrome \
        --kiosk \
        --no-first-run \
        --no-default-browser-check \
        --disable-infobars \
        --disable-session-crashed-bubble \
        --disable-translate \
        --disable-external-intent-requests \
        --autoplay-policy=no-user-gesture-required \
        --use-fake-ui-for-media-stream \
        "https://www.douyin.com"
    sleep 2
done &
EOF
```

**3. Disable the `Alt+F4` exit shortcut:**

To prevent the kiosk browser from being closed with the keyboard, remove Openbox's default `Alt+F4` binding.

Bash

```
cp /etc/xdg/openbox/rc.xml ~/.config/openbox/
sed -i '/<keybind key="A-F4">/,/<\/keybind>/d' ~/.config/openbox/rc.xml
```

### Step 5: Optimize startup and restart

Mask the network-online wait services to avoid delays while waiting for network connectivity:

Bash

```
sudo systemctl mask systemd-networkd-wait-online.service
sudo systemctl mask NetworkManager-wait-online.service
```

Hide startup messages in GRUB:

Bash

```
sudo sed -i 's/GRUB_CMDLINE_LINUX_DEFAULT=.*/GRUB_CMDLINE_LINUX_DEFAULT="quiet loglevel=3 systemd.show_status=false vt.global_cursor_default=0"/g' /etc/default/grub

echo 'GRUB_TIMEOUT_STYLE="hidden"' | sudo tee -a /etc/default/grub
echo 'GRUB_RECORDFAIL_TIMEOUT=0' | sudo tee -a /etc/default/grub

sudo update-grub
```

Set the system volume to 100%, then restart:

Bash

```
amixer -q sset Master 100% unmute
sudo reboot
```

### Deploy the wake-word service

Deploying the wake-word service on the kiosk requires a Python environment, the project files, a configured microphone, and a systemd service.

#### 1. Install Miniconda

```bash
wget https://repo.anaconda.com/miniconda/Miniconda3-latest-Linux-x86_64.sh
bash Miniconda3-latest-Linux-x86_64.sh -b -p $HOME/miniconda3
~/miniconda3/bin/conda init bash
source ~/.bashrc
rm Miniconda3-latest-Linux-x86_64.sh
```


To make Conda available after login, add the following to `~/.bash_profile` if it does not already source `~/.bashrc`:

```bash
if ! grep -q '.bashrc' ~/.bash_profile; then
    cat << 'EOF' >> ~/.bash_profile

if [ -f ~/.bashrc ]; then
    . ~/.bashrc
fi
EOF
fi
```


#### 2. Create a Python environment

```bash
conda create -n test python=3.10 -y
conda activate test
```

If Conda reports that its Terms of Service have not been accepted, run:

```bash
conda tos accept --override-channels --channel https://repo.anaconda.com/pkgs/main
conda tos accept --override-channels --channel https://repo.anaconda.com/pkgs/r
```

#### 3. Upload the project files

Copy the `main/digital-human/` directory from your development computer to `~/digital-human/` on the kiosk:

```bash
# Run this on your development computer. Replace <DEVICE_IP> with the kiosk's IP address.
scp -r main/digital-human/ xz@<DEVICE_IP>:~/digital-human/
```

#### 4. Install system dependencies

The wake-word service needs audio capture support and the ALSA PulseAudio plugin:

```bash
sudo apt install libportaudio2 portaudio19-dev libasound2-plugins -y
```

#### 5. Install Python dependencies

```bash
cd ~/digital-human/wakeword_runtime
pip install numpy
pip install -r requirements.txt
```

#### 6. Download the wake-word model

The model file is not included in the project and must be downloaded separately. See the **Model Download** section in [digital-human-wakeword.md](digital-human-wakeword.md).

#### 7. Update the Openbox autostart script

Add PulseAudio and microphone configuration to the autostart script, and change the browser URL to the local test page.

List the PulseAudio source names to identify the camera microphone:

```bash
pulseaudio --start
pactl list sources short
```

Find the entry containing `USB_Camera` and note its full name. For example:

```
alsa_input.usb-SN0002_2K_USB_Camera_46435000_P030D00_SN0002-02.mono-fallback
```

Replace the autostart script with the following content, setting `TARGET_MIC` to the actual microphone source name:

```bash
cat << 'EOF' > ~/.config/openbox/autostart
# Start the audio service and wait briefly
pulseaudio --start
sleep 1

# Select the camera microphone (replace this with your device name)
TARGET_MIC="alsa_input.usb-SN0002_2K_USB_Camera_46435000_P030D00_SN0002-02.mono-fallback"

# Set it as the default microphone
pactl set-default-source "$TARGET_MIC"

# Unmute the microphone
pactl set-source-mute "$TARGET_MIC" 0

# Set the microphone volume to 100%
pactl set-source-volume "$TARGET_MIC" 100%

# --- Minimal desktop and browser setup ---

# Disable screen blanking and power management
xset -dpms
xset s noblank
xset s off

# Hide the mouse cursor
unclutter -idle 0.1 -root &

# Restart the browser if it exits
while true; do
    google-chrome \
        --kiosk \
        --no-first-run \
        --no-default-browser-check \
        --disable-infobars \
        --disable-session-crashed-bubble \
        --disable-translate \
        --disable-external-intent-requests \
        --autoplay-policy=no-user-gesture-required \
        --use-fake-ui-for-media-stream \
        "http://127.0.0.1:8006/index.html"
    sleep 2
done &
EOF
```

#### 8. Start the wake-word service automatically

Create a systemd service file to launch the wake-word service at startup.

Check the current user's UID:

```bash
id -u $(whoami)
```

Replace `1000` in the service file below with this user's UID (the first user is usually `1000`):

```bash
sudo tee /etc/systemd/system/digital-human.service << 'EOF'
[Unit]
Description=Digital Human Runtime
After=network.target sound.target

[Service]
Type=simple
User=xz
Environment=XDG_RUNTIME_DIR=/run/user/1000
Environment=PULSE_SERVER=unix:/run/user/1000/pulse/native
WorkingDirectory=/home/xz/digital-human
ExecStartPre=/bin/sleep 10
ExecStart=/home/xz/miniconda3/envs/test/bin/python start.py
Restart=on-failure
RestartSec=10

[Install]
WantedBy=multi-user.target
EOF
```

> **Important:**
> - Replace `User=xz` with your username.
> - Replace `/run/user/1000` with the runtime directory for your UID.
> - Update `WorkingDirectory` and `ExecStart` if you deployed the project elsewhere.
> - Keep the PulseAudio environment variables so the wake-word service and browser can share the camera microphone.

Enable and start the service:

```bash
sudo systemctl daemon-reload
sudo systemctl enable digital-human
sudo systemctl start digital-human
```

#### 9. Manage the service

```bash
sudo systemctl start digital-human     # Start
sudo systemctl stop digital-human      # Stop
sudo systemctl restart digital-human   # Restart
sudo systemctl status digital-human    # Check status
journalctl -u digital-human -f         # Follow the logs
```

