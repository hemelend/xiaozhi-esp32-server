# Automatically Update the Full-Module Source Deployment

This guide shows how to automate updates for a full-module source deployment. The scripts pull the latest source, rebuild the web and Java modules, and restart the Java and Python services.

The project has been tested on [this test platform](https://2662r3426b.vicp.fun).

Video tutorial by Bilibili creator [Bilal.labs](https://space.bilibili.com/):
[Automatically update the Xiaozhi server and configure the latest MCP endpoints](https://www.bilibili.com/video/BV15H37zHE7Q)

# Prerequisites
- A Linux computer or server
- A working full-module source deployment
- A desire to keep the deployment up to date without repeating the manual build and startup steps

The existing deployment must already be working. This process relies on the JDK, Node.js, and Conda environments configured during the initial setup.

# What the scripts do
- Update the frontend files.
- Rebuild the Java application, stop the process using port `8002`, and start the new build.
- Update the Python server code, stop the process using port `8000`, and start the server.

# Step 1: Choose a project directory

For example, use a new, empty directory:
```
/home/system/xiaozhi
```

# Step 2: Clone the repository

Clone the repository into the project directory:

```
cd /home/system/xiaozhi
git clone https://ghproxy.net/https://github.com/xinnan-tech/xiaozhi-esp32-server.git
```

This creates the project source directory `xiaozhi-esp32-server`.

# Step 3: Copy required files

If you have already completed a deployment, copy your existing FunASR model and private configuration file to the new source directory.

Copy `model.pt` and `.config.yaml` into the corresponding locations:
```
# Create the required directory.
mkdir -p /home/system/xiaozhi/xiaozhi-esp32-server/main/xiaozhi-server/data/

cp /path/to/your/.config.yaml /home/system/xiaozhi/xiaozhi-esp32-server/main/xiaozhi-server/data/.config.yaml
cp /path/to/your/model.pt /home/system/xiaozhi/xiaozhi-esp32-server/main/xiaozhi-server/models/SenseVoiceSmall/model.pt
```

# Step 4: Create three update scripts

## 4.1 Build the web module

Create `update_8001.sh` in `/home/system/xiaozhi/` with the following content:

> **Warning:** The script runs `git reset --hard`, which discards uncommitted changes in the repository. Back up any local changes before running it.
```
cd /home/system/xiaozhi/xiaozhi-esp32-server
git fetch --all
git reset --hard
git pull origin main


cd /home/system/xiaozhi/xiaozhi-esp32-server/main/manager-web
npm install
npm run build
rm -rf /home/system/xiaozhi/manager-web
mv /home/system/xiaozhi/xiaozhi-esp32-server/main/manager-web/dist /home/system/xiaozhi/manager-web
```

Make the script executable:
```
chmod 777 update_8001.sh
```
Then continue with the next script.

## 4.2 Build and restart the Java module

Create `update_8002.sh` in `/home/system/xiaozhi/`:

```
cd /home/system/xiaozhi/xiaozhi-esp32-server
git pull origin main


cd /home/system/xiaozhi/xiaozhi-esp32-server/main/manager-api
rm -rf target
mvn clean package -Dmaven.test.skip=true
cd /home/system/xiaozhi/

# Find the process ID using port 8002.
PID=$(sudo netstat -tulnp | grep 8002 | awk '{print $7}' | cut -d'/' -f1)

rm -rf /home/system/xiaozhi/xiaozhi-esp32-api.jar
mv /home/system/xiaozhi/xiaozhi-esp32-server/main/manager-api/target/xiaozhi-esp32-api.jar /home/system/xiaozhi/xiaozhi-esp32-api.jar

# Check whether a process ID was found.
if [ -z "$PID" ]; then
  echo "No process using port 8002 was found."
else
  echo "Found process $PID using port 8002."
  # Stop the process.
  kill -9 $PID
  kill -9 $PID
  echo "Stopped process $PID."
fi

nohup java -jar xiaozhi-esp32-api.jar --spring.profiles.active=dev &

tail -f nohup.out
```

Make the script executable:
```
chmod 777 update_8002.sh
```
Then continue with the next script.

## 4.3 Update and restart the Python server

Create `update_8000.sh` in `/home/system/xiaozhi/`:

```
cd /home/system/xiaozhi/xiaozhi-esp32-server
git pull origin main

# Find the process ID using port 8000.
PID=$(sudo netstat -tulnp | grep 8000 | awk '{print $7}' | cut -d'/' -f1)

# Check whether a process ID was found.
if [ -z "$PID" ]; then
  echo "No process using port 8000 was found."
else
  echo "Found process $PID using port 8000."
  # Stop the process.
  kill -9 $PID
  kill -9 $PID
  echo "Stopped process $PID."
fi
cd main/xiaozhi-server
# Initialize the Conda environment.
source ~/.bashrc
conda activate xiaozhi-esp32-server
pip install -r requirements.txt
nohup python app.py >/dev/null &
tail -f /home/system/xiaozhi/xiaozhi-esp32-server/main/xiaozhi-server/tmp/server.log
```

Make the script executable:
```
chmod 777 update_8000.sh
```
Then proceed to the daily update steps.

# Update the deployment

After creating the scripts, run the following commands in order to update and restart the services:

```
cd /home/system/xiaozhi
# Update and start the Java application.
./update_8001.sh
# Update the web application.
./update_8002.sh
# Update and start the Python server.
./update_8000.sh


# To view the Java logs later:
tail -f nohup.out
# To view the Python server logs later:
tail -f /home/system/xiaozhi/xiaozhi-esp32-server/main/xiaozhi-server/tmp/server.log
```

# Notes

The test platform at `https://2662r3426b.vicp.fun` uses Nginx as a reverse proxy. See [issue #791](https://github.com/xinnan-tech/xiaozhi-esp32-server/issues/791) for an example Nginx configuration.

## Frequently asked questions

### Why is port 8001 not available?

Port `8001` is used by the frontend development server. For production deployments, do not use `npm run serve`; build the static frontend files and use Nginx to serve them instead.

### Do I need to update the database manually after every release?

No. The project uses **Liquibase** to manage database versions and applies new SQL migrations automatically.