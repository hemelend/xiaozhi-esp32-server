# Voiceprint Recognition Setup Guide

This guide covers three parts:

1. Deploying the voiceprint recognition service
2. Configuring voiceprint recognition for a full-module deployment
3. Configuring voiceprint recognition for a single-module deployment

# 1. Deploy the voiceprint recognition service

## Step 1: Download the voiceprint project

Open the [voiceprint recognition project](https://github.com/xinnan-tech/voiceprint-api).

1. Click the green **Code** button.
2. Select **Download ZIP**.
3. Extract the archive. It is usually named `voiceprint-api-main`.
4. Rename the extracted directory to `voiceprint-api`.

## Step 2: Confirm MySQL access

The voiceprint service requires MySQL. If the control panel is already deployed, MySQL may already be available.

Test port `3306` on the host:

```bash
telnet 127.0.0.1 3306
```

If it connects, continue to step 3.

If it does not connect, confirm how MySQL was deployed and ensure port `3306` is reachable.

For the all-in-one Docker Compose deployment, open `docker-compose_all.yml` and change the MySQL service from `expose` to `ports`:

Before:

```yaml
  xiaozhi-esp32-server-db:
    ...
    networks:
      - default
    expose:
      - 3306
```

After:

```yaml
  xiaozhi-esp32-server-db:
    ...
    networks:
      - default
    ports:
      - "3306:3306"
```

Then restart the Docker services:

```bash
cd xiaozhi-server
docker compose -f docker-compose_all.yml down
docker compose -f docker-compose_all.yml up -d
```

Test MySQL again with `telnet 127.0.0.1 3306`.

## Step 3: Create the database and table

Connect to MySQL and create the `voiceprint_db` database and `voiceprints` table:

```sql
CREATE DATABASE voiceprint_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE voiceprint_db;

CREATE TABLE voiceprints (
    id INT AUTO_INCREMENT PRIMARY KEY,
    speaker_id VARCHAR(255) NOT NULL UNIQUE,
    feature_vector LONGBLOB NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_speaker_id (speaker_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

## Step 4: Configure the database connection

Open the `voiceprint-api` directory and create a `data` directory.

Copy `voiceprint.yaml` from the project root to `data/.voiceprint.yaml`, retaining the leading dot in the destination filename:

```yaml
mysql:
  host: "127.0.0.1"
  port: 3306
  user: "root"
  password: "your_password"
  database: "voiceprint_db"
```

Because the voiceprint service runs in Docker, set `host` to the voiceprint host's LAN IP address rather than `127.0.0.1` unless MySQL is reached inside the same container network.

## Step 5: Start the service

Docker deployment is recommended. If you do not want to use Docker, follow the [source deployment instructions](https://github.com/xinnan-tech/voiceprint-api/blob/main/README.md).

From the `voiceprint-api` repository root, run:

```bash
cd voiceprint-api

docker compose -f docker-compose.yml down
docker stop voiceprint-api
docker rm voiceprint-api
docker rmi ghcr.nju.edu.cn/xinnan-tech/voiceprint-api:latest

docker compose -f docker-compose.yml up -d
docker logs -f voiceprint-api
```

The startup logs will resemble:

```text
250711 INFO-🚀 Starting production service (Uvicorn), listening on 0.0.0.0:8005
250711 INFO-============================================================
250711 INFO-Voiceprint API endpoint: http://127.0.0.1:8005/voiceprint/health?key=abcd
250711 INFO-============================================================
```

Copy the voiceprint API URL. Do not use `127.0.0.1` from a remote container or device; use the host's LAN IP address. For example:

```text
http://127.0.0.1:8005/voiceprint/health?key=abcd
```

Change it to:

```text
http://192.168.1.25:8005/voiceprint/health?key=abcd
```

Open the updated URL in a browser. A successful response resembles:

```json
{"total_voiceprints":0,"status":"healthy"}
```

Save this updated voiceprint API URL for the remaining configuration steps.

# 2. Configure voiceprint recognition in a full-module deployment

## Step 1: Configure the API endpoint

In the control panel, open **System Feature Configuration**, enable **Voiceprint Recognition**, and save. A **Voiceprint Recognition** button should appear on the agent card.

For a full-module deployment, sign in as an administrator and open **Parameter Management**. Find `server.voice_print`; its initial value should be `null`.

Click **Edit**, paste the voiceprint API URL into **Parameter Value**, and save.

The similarity threshold is configured with `server.voiceprint_similarity_threshold`. Its default is `0.4`, and the valid range is `0.0–1.0`. Higher values require closer matches.

To verify the setup, open an agent and check that it can access the voiceprint recognition service. Network firewall or routing problems may prevent access.

## Step 2: Set the agent memory mode

In the agent role configuration, set memory to **Local Short-Term Memory** and enable **Report Text + Voice**.

## Step 3: Talk to the agent

Power on the device and speak to the agent at a normal pace.

## Step 4: Register voiceprints

On the control panel's **Agent Management** page, open the agent panel and click **Voiceprint Recognition**, then click **Add**.

Enter a useful description, such as the person's occupation, character, or interests, so the agent can understand the context.

## Step 5: Verify recognition

Ask the device, “Do you know who I am?” A recognized voice should receive a voiceprint-aware response.

# 3. Configure voiceprint recognition in a single-module deployment

## Step 1: Configure the endpoint

Open or create `xiaozhi-server/data/.config.yaml`, then add or update:

```yaml
# Voiceprint recognition configuration
voiceprint:
  # Voiceprint API URL
  url: <your-voiceprint-api-url>
  # Speaker entries use: speaker_id,name,description
  speakers:
    - "test1,Alex,Alex is a software developer"
    - "test2,Sam,Sam is a product manager"
    - "test3,Jordan,Jordan is a designer"
  # Voiceprint similarity threshold (0.0–1.0; default: 0.4)
  # Higher values reduce false matches but may reject valid speakers
  similarity_threshold: 0.4
```

Paste the voiceprint API URL into `url`. Keep each `speaker_id` consistent with the IDs used during registration.

## Step 2: Register voiceprints

After starting the service, open `http://localhost:8005/voiceprint/docs` to view the API documentation and registration request.

The registration endpoint is `http://localhost:8005/voiceprint/register`, and it accepts a `POST` request.

The Bearer token is the value after `?key=` in the voiceprint API URL. For example, if the URL is `http://127.0.0.1:8005/voiceprint/health?key=abcd`, the token is `abcd`.

The request requires a speaker ID (`speaker_id`) and a WAV audio file (`file`):

```bash
curl -X POST \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -F "speaker_id=your_speaker_id_here" \
  -F "file=@/path/to/your/file" \
  http://localhost:8005/voiceprint/register
```

The `speaker_id` must match an entry in `.config.yaml`. For example, if `.config.yaml` contains `test1,Alex,Alex is a software developer`, register that speaker with `speaker_id=test1` and provide an audio file of that speaker.

## Step 3: Start the service

Start the Xiaozhi server and voiceprint service, then test voice recognition through the device.
