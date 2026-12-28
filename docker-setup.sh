#!/bin/sh
# Script author: @VanillaNahida
# This script automatically downloads the files required by the project and creates the necessary directories.
# Currently supports only x86 Ubuntu; other systems have not been tested.

# Define the interrupt handler.
handle_interrupt() {
    echo ""
    echo "Installation was interrupted by the user (Ctrl+C or Esc)"
    echo "To install again, run this script once more"
    exit 1
}

# Set up signal handling for Ctrl+C.
trap handle_interrupt SIGINT

# Handle the Esc key.
# Save the terminal settings.
old_stty_settings=$(stty -g)
# Make the terminal respond immediately without echoing input.
stty -icanon -echo min 1 time 0

# Detect the Esc key in a background process.
(while true; do
    read -r key
    if [[ $key == $'\e' ]]; then
        # Trigger interrupt handling when the Esc key is detected.
        kill -SIGINT $$
        break
    fi
done) &

# Restore the terminal settings when the script exits.
trap 'stty "$old_stty_settings"' EXIT


# Print the colored banner.
echo -e "\e[1;32m"  # Set the color to bright green.
cat << "EOF"
Script author: @Bilibili VanillaNahida
 __      __            _  _  _            _   _         _      _      _        
 \ \    / /           (_)| || |          | \ | |       | |    (_)    | |       
  \ \  / /__ _  _ __   _ | || |  __ _    |  \| |  __ _ | |__   _   __| |  __ _ 
   \ \/ // _` || '_ \ | || || | / _` |   | . ` | / _` || '_ \ | | / _` | / _` |
    \  /| (_| || | | || || || || (_| |   | |\  || (_| || | | || || (_| || (_| |
     \/  \__,_||_| |_||_||_||_| \__,_|   |_| \_| \__,_||_| |_||_| \__,_| \__,_|                                                                                                                                                                                                                               
EOF
echo -e "\e[0m"  # Reset the color.
echo -e "\e[1;36m  Xiaozhi Server Full Deployment One-Click Installer Ver 0.2 — Updated August 20, 2025 \e[0m\n"
sleep 1



# Check for and install whiptail.
check_whiptail() {
    if ! command -v whiptail &> /dev/null; then
        echo "Installing whiptail..."
        apt update
        apt install -y whiptail
    fi
}

check_whiptail

# Create the confirmation dialog.
whiptail --title "Installation confirmation" --yesno "The Xiaozhi server is about to be installed. Continue?" \
  --yes-button "Continue" --no-button "Exit" 10 50

# Perform the action selected by the user.
case $? in
  0)
    ;;
  1)
    exit 1
    ;;
esac

# Check for root privileges.
if [ $EUID -ne 0 ]; then
    whiptail --title "Permission error" --msgbox "Run this script with root privileges" 10 50
    exit 1
fi

# Check the operating system version.
if [ -f /etc/os-release ]; then
    . /etc/os-release
    if [ "$ID" != "debian" ] && [ "$ID" != "ubuntu" ]; then
        whiptail --title "System error" --msgbox "This script supports Debian/Ubuntu systems only" 10 60
        exit 1
    fi
else
    whiptail --title "System error" --msgbox "Unable to determine the system version; this script supports Debian/Ubuntu systems only" 10 60
    exit 1
fi

# Define the configuration-file download function.
check_and_download() {
    local filepath=$1
    local url=$2
    if [ ! -f "$filepath" ]; then
        if ! curl -fL --progress-bar "$url" -o "$filepath"; then
            whiptail --title "Error" --msgbox "Failed to download ${filepath}" 10 50
            exit 1
        fi
    else
        echo "${filepath} already exists; skipping download"
    fi
}

# Check whether the application is already installed.
check_installed() {
    # Check whether the directory exists and is not empty.
    if [ -d "/opt/xiaozhi-server/" ] && [ "$(ls -A /opt/xiaozhi-server/)" ]; then
        DIR_CHECK=1
    else
        DIR_CHECK=0
    fi
    
    # Check whether the container exists.
    if docker inspect xiaozhi-esp32-server > /dev/null 2>&1; then
        CONTAINER_CHECK=1
    else
        CONTAINER_CHECK=0
    fi
    
    # Both checks passed.
    if [ $DIR_CHECK -eq 1 ] && [ $CONTAINER_CHECK -eq 1 ]; then
        return 0  # Installed.
    else
        return 1  # Not installed.
    fi
}

# Update handling.
if check_installed; then
    if whiptail --title "Existing installation detected" --yesno "An existing Xiaozhi server installation was detected. Upgrade it?" 10 60; then
        # The user chose to upgrade; perform cleanup.
        echo "Starting the upgrade..."
        
        # Stop and remove all Docker Compose services.
        docker compose -f /opt/xiaozhi-server/docker-compose_all.yml down
        
        # Stop and remove the specified containers, allowing for containers that may not exist.
        containers=(
            "xiaozhi-esp32-server"
            "xiaozhi-esp32-server-web"
            "xiaozhi-esp32-server-db"
            "xiaozhi-esp32-server-redis"
        )
        
        for container in "${containers[@]}"; do
            if docker ps -a --format '{{.Names}}' | grep -q "^${container}$"; then
                docker stop "$container" >/dev/null 2>&1 && \
                docker rm "$container" >/dev/null 2>&1 && \
                echo "Container removed successfully: $container"
            else
                echo "Container does not exist; skipping: $container"
            fi
        done
        
        # Remove the specified images, allowing for images that may not exist.
        images=(
            "ghcr.nju.edu.cn/xinnan-tech/xiaozhi-esp32-server:server_latest"
            "ghcr.nju.edu.cn/xinnan-tech/xiaozhi-esp32-server:web_latest"
        )
        
        for image in "${images[@]}"; do
            if docker images --format '{{.Repository}}:{{.Tag}}' | grep -q "^${image}$"; then
                docker rmi "$image" >/dev/null 2>&1 && \
                echo "Image removed successfully: $image"
            else
                echo "Image does not exist; skipping: $image"
            fi
        done
        
        echo "All cleanup operations completed"
        
        # Back up the existing configuration file.
        mkdir -p /opt/xiaozhi-server/backup/
        if [ -f /opt/xiaozhi-server/data/.config.yaml ]; then
            cp /opt/xiaozhi-server/data/.config.yaml /opt/xiaozhi-server/backup/.config.yaml
            echo "Backed up the existing configuration to /opt/xiaozhi-server/backup/.config.yaml"
        fi
        
        # Download the latest configuration file.
        check_and_download "/opt/xiaozhi-server/docker-compose_all.yml" "https://ghfast.top/https://raw.githubusercontent.com/xinnan-tech/xiaozhi-esp32-server/refs/heads/main/main/xiaozhi-server/docker-compose_all.yml"
        check_and_download "/opt/xiaozhi-server/data/.config.yaml" "https://ghfast.top/https://raw.githubusercontent.com/xinnan-tech/xiaozhi-esp32-server/refs/heads/main/main/xiaozhi-server/config_from_api.yaml"
        
        # Start the Docker services.
        echo "Starting the latest version of the service..."
        # Mark the upgrade as complete and skip the subsequent download steps.
        UPGRADE_COMPLETED=1
        docker compose -f /opt/xiaozhi-server/docker-compose_all.yml up -d
    else
          whiptail --title "Upgrade skipped" --msgbox "Upgrade canceled; continuing with the current version." 10 50
          # Skip the upgrade and continue with the installation.
    fi
fi


# Check whether curl is installed.
if ! command -v curl &> /dev/null; then
    echo "------------------------------------------------------------"
    echo "curl was not detected; installing..."
    apt update
    apt install -y curl
else
    echo "------------------------------------------------------------"
    echo "curl is already installed; skipping installation"
fi

# Check whether Docker is installed.
if ! command -v docker &> /dev/null; then
    echo "------------------------------------------------------------"
    echo "Docker was not detected; installing..."
    
    # Use a regional mirror instead of the official repository.
    DISTRO=$(lsb_release -cs)
    MIRROR_URL="https://mirrors.aliyun.com/docker-ce/linux/ubuntu"
    GPG_URL="https://mirrors.aliyun.com/docker-ce/linux/ubuntu/gpg"
    
    # Install the base dependencies.
    apt update
    apt install -y apt-transport-https ca-certificates curl software-properties-common gnupg
    
    # Create the key directory and add the mirror's signing key.
    mkdir -p /etc/apt/keyrings
    curl -fsSL "$GPG_URL" | gpg --dearmor -o /etc/apt/keyrings/docker.gpg
    
    # Add the mirror repository.
    echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.gpg] $MIRROR_URL $DISTRO stable" \
        > /etc/apt/sources.list.d/docker.list
    
    # Add the official repository's key as a fallback in case mirror key verification fails.
    apt-key adv --keyserver keyserver.ubuntu.com --recv-keys 7EA0A9C3F273FCD8 2>/dev/null || \
    echo "Warning: Some keys could not be added; continuing with installation..."
    
    # Install Docker.
    apt update
    apt install -y docker-ce docker-ce-cli containerd.io
    
    # Start the service.
    systemctl start docker
    systemctl enable docker
    
    # Check whether installation succeeded.
    if docker --version; then
        echo "------------------------------------------------------------"
        echo "Docker installation completed!"
    else
        whiptail --title "Error" --msgbox "Docker installation failed; check the logs." 10 50
        exit 1
    fi
else
    echo "Docker is already installed; skipping installation"
fi

# Configure a Docker image mirror.
MIRROR_OPTIONS=(
    "1" "Xuanyuan Mirror (Recommended)"
    "2" "Tencent Cloud Mirror"
    "3" "USTC Mirror"
    "4" "NetEase 163 Mirror"
    "5" "Huawei Cloud Mirror"
    "6" "Alibaba Cloud Mirror"
    "7" "Custom mirror"
    "8" "Skip configuration"
)

MIRROR_CHOICE=$(whiptail --title "Choose a Docker mirror" --menu "Select the Docker image mirror to use" 20 60 10 \
"${MIRROR_OPTIONS[@]}" 3>&1 1>&2 2>&3) || {
    echo "Selection canceled by the user; exiting the script"
    exit 1
}

case $MIRROR_CHOICE in
    1) MIRROR_URL="https://docker.xuanyuan.me" ;; 
    2) MIRROR_URL="https://mirror.ccs.tencentyun.com" ;; 
    3) MIRROR_URL="https://docker.mirrors.ustc.edu.cn" ;; 
    4) MIRROR_URL="https://hub-mirror.c.163.com" ;; 
    5) MIRROR_URL="https://05f073ad3c0010ea0f4bc00b7105ec20.mirror.swr.myhuaweicloud.com" ;; 
    6) MIRROR_URL="https://registry.aliyuncs.com" ;; 
    7) MIRROR_URL=$(whiptail --title "Custom mirror" --inputbox "Enter the complete mirror URL:" 10 60 3>&1 1>&2 2>&3) ;;
    8) MIRROR_URL="" ;; 
esac

if [ -n "$MIRROR_URL" ]; then
    mkdir -p /etc/docker
    if [ -f /etc/docker/daemon.json ]; then
        cp /etc/docker/daemon.json /etc/docker/daemon.json.bak
    fi
    cat > /etc/docker/daemon.json <<EOF
{
    "dns": ["8.8.8.8", "114.114.114.114"],
    "registry-mirrors": ["$MIRROR_URL"]
}
EOF
    whiptail --title "Configuration successful" --msgbox "Mirror added successfully: $MIRROR_URL\nPress Enter to restart Docker and continue..." 12 60
    echo "------------------------------------------------------------"
    echo "Restarting the Docker service..."
    systemctl restart docker.service
fi

# Create the installation directory.
echo "------------------------------------------------------------"
echo "Creating the installation directories..."
# Check for and create the data directory.
if [ ! -d /opt/xiaozhi-server/data ]; then
    mkdir -p /opt/xiaozhi-server/data
    echo "Created the data directory: /opt/xiaozhi-server/data"
else
    echo "The xiaozhi-server/data directory already exists; skipping creation"
fi

# Check for and create the model directory.
if [ ! -d /opt/xiaozhi-server/models/SenseVoiceSmall ]; then
    mkdir -p /opt/xiaozhi-server/models/SenseVoiceSmall
    echo "Created the model directory: /opt/xiaozhi-server/models/SenseVoiceSmall"
else
    echo "The xiaozhi-server/models/SenseVoiceSmall directory already exists; skipping creation"
fi

echo "------------------------------------------------------------"
echo "Downloading the speech recognition model"
# Download the model file.
MODEL_PATH="/opt/xiaozhi-server/models/SenseVoiceSmall/model.pt"
if [ ! -f "$MODEL_PATH" ]; then
    (
    for i in {1..20}; do
        echo $((i*5))
        sleep 0.5
    done
    ) | whiptail --title "Downloading" --gauge "Starting the speech recognition model download..." 10 60 0
    curl -fL --progress-bar https://modelscope.cn/models/iic/SenseVoiceSmall/resolve/master/model.pt -o "$MODEL_PATH" || {
        whiptail --title "Error" --msgbox "Failed to download the model.pt file" 10 50
        exit 1
    }
else
    echo "The model.pt file already exists; skipping download"
fi

# Download only if an upgrade has not already completed.
if [ -z "$UPGRADE_COMPLETED" ]; then
    check_and_download "/opt/xiaozhi-server/docker-compose_all.yml" "https://ghfast.top/https://raw.githubusercontent.com/xinnan-tech/xiaozhi-esp32-server/refs/heads/main/main/xiaozhi-server/docker-compose_all.yml"
    check_and_download "/opt/xiaozhi-server/data/.config.yaml" "https://ghfast.top/https://raw.githubusercontent.com/xinnan-tech/xiaozhi-esp32-server/refs/heads/main/main/xiaozhi-server/config_from_api.yaml"
fi

# Start the Docker services.
(
echo "------------------------------------------------------------"
echo "Pulling Docker images..."
echo "This may take several minutes; please wait"
docker compose -f /opt/xiaozhi-server/docker-compose_all.yml up -d

if [ $? -ne 0 ]; then
    whiptail --title "Error" --msgbox "Docker services failed to start; try another mirror and rerun this script" 10 60
    exit 1
fi

echo "------------------------------------------------------------"
echo "Checking the service startup status..."
TIMEOUT=300
START_TIME=$(date +%s)
while true; do
    CURRENT_TIME=$(date +%s)
    if [ $((CURRENT_TIME - START_TIME)) -gt $TIMEOUT ]; then
        whiptail --title "Error" --msgbox "Service startup timed out; the expected log message was not found within the limit" 10 60
        exit 1
    fi
    
    if docker logs xiaozhi-esp32-server-web 2>&1 | grep -q "Started AdminApplication in"; then
        break
    fi
    sleep 1
done

    echo "The server started successfully; completing configuration..."
    echo "Starting the service..."
    docker compose -f /opt/xiaozhi-server/docker-compose_all.yml up -d
    echo "The service started successfully!"
)

# Configure the secret key.

# Get the server's public IP address.
PUBLIC_IP=$(hostname -I | awk '{print $1}')
whiptail --title "Configure the server secret" --msgbox "Open the control panel in a browser at one of the links below and register an account:\n\nLAN address: http://127.0.0.1:8002/\nPublic address: http://$PUBLIC_IP:8002/ (For a cloud server, allow ports 8000, 8001, and 8002 in its security group.)\n\nThe first registered user is the super administrator; subsequent users are regular users. Regular users can bind devices and configure agents. Super administrators can manage models, users, and parameters.\n\nAfter registration, press Enter to continue." 18 70
SECRET_KEY=$(whiptail --title "Configure the server secret" --inputbox "Sign in to the control panel with the super administrator account.\nLAN address: http://127.0.0.1:8002/\nPublic address: http://$PUBLIC_IP:8002/\nIn the top menu, open Parameter Dictionary → Parameter Management and find parameter code server.secret (Server Secret).\nCopy the parameter value and enter it below.\n\nEnter the secret (leave blank to skip configuration):" 15 60 3>&1 1>&2 2>&3)

if [ -n "$SECRET_KEY" ]; then
    python3 -c "
import sys, yaml; 
config_path = '/opt/xiaozhi-server/data/.config.yaml'; 
with open(config_path, 'r') as f: 
    config = yaml.safe_load(f) or {}; 
config['manager-api'] = {'url': 'http://xiaozhi-esp32-server-web:8002/xiaozhi', 'secret': '$SECRET_KEY'}; 
with open(config_path, 'w') as f: 
    yaml.dump(config, f); 
"
    docker restart xiaozhi-esp32-server
fi

# Get and display the address information.
LOCAL_IP=$(hostname -I | awk '{print $1}')

# Work around the WebSocket address not being available in the logs by hard-coding it.
whiptail --title "Installation complete!" --msgbox "\
Server addresses:\n\
Management console: http://$LOCAL_IP:8002\n\
OTA address: http://$LOCAL_IP:8002/xiaozhi/ota/\n\
Vision analysis endpoint: http://$LOCAL_IP:8003/mcp/vision/explain\n\
WebSocket address: ws://$LOCAL_IP:8000/xiaozhi/v1/\n\
\nInstallation complete! Thank you for using it.\nPress Enter to exit..." 16 70
