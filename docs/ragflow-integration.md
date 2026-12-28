# RAGFlow Integration Guide

This guide has two parts:

- Deploy RAGFlow
- Configure RAGFlow in the control panel

If RAGFlow is already deployed, skip directly to [Configure RAGFlow](#part-2-configure-ragflow).

# Part 1: Deploy RAGFlow

## Step 1: Confirm MySQL and Redis access

RAGFlow requires MySQL and Redis. If the control panel is already deployed, MySQL and Redis may already be running.

Test both ports from the host:

```bash
telnet 127.0.0.1 3306
telnet 127.0.0.1 6379
```

If both ports accept connections, skip to step 2.

If MySQL or Redis was installed as part of this project's Docker Compose deployment, expose both services by modifying `docker-compose_all.yml`.

Before:

```yaml
  xiaozhi-esp32-server-db:
    ...
    networks:
      - default
    expose:
      - "3306:3306"
  xiaozhi-esp32-server-redis:
    ...
    expose:
      - 6379
```

After:

```yaml
  xiaozhi-esp32-server-db:
    ...
    networks:
      - default
    ports:
      - "3306:3306"
  xiaozhi-esp32-server-redis:
    ...
    ports:
      - "6379:6379"
```

Replace `expose` with `ports`, then restart:

```bash
cd xiaozhi-server
docker compose -f docker-compose_all.yml down
docker compose -f docker-compose.yml up -d
```

Test both ports again.

## Step 2: Create the RAGFlow database user

Connect to MySQL and run:

```sql
CREATE DATABASE IF NOT EXISTS rag_flow
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'rag_flow'@'%'
  IDENTIFIED BY 'infini_rag_flow';

GRANT ALL PRIVILEGES ON rag_flow.* TO 'rag_flow'@'%';
FLUSH PRIVILEGES;
```

## Step 3: Download RAGFlow

Choose a directory in which to store RAGFlow. For example:

```text
/home/system/xiaozhi
```

Download and check out RAGFlow v0.22.0:

```bash
git clone https://ghfast.top/https://github.com/infiniflow/ragflow.git
cd ragflow
git checkout v0.22.0
cd docker
```

In `docker-compose.yml`, remove `depends_on` from `ragflow-cpu` and `ragflow-gpu` so RAGFlow will not manage the existing external MySQL service.

Before:

```yaml
ragflow-cpu:
  depends_on:
    mysql:
      condition: service_healthy
```

After:

```yaml
ragflow-cpu:
  profiles:
    - cpu
```

Apply the same change to `ragflow-gpu`.

In `docker-compose-base.yml`, remove the `mysql` and `redis` service definitions.

Before:

```yaml
services:
  minio:
    ...
  mysql:
    ...
  redis:
    ...
```

After:

```yaml
services:
  minio:
    ...
```

## Step 4: Configure RAGFlow environment variables

Edit `ragflow/docker/.env` and set:

```dotenv
SVR_WEB_HTTP_PORT=8008
SVR_WEB_HTTPS_PORT=8009

MYSQL_HOST=host.docker.internal
MYSQL_PORT=3306
MYSQL_USER=rag_flow
MYSQL_PASSWORD=infini_rag_flow
MYSQL_DBNAME=rag_flow

REDIS_HOST=host.docker.internal
REDIS_PORT=6379
REDIS_PASSWORD=
```

If Redis has no password, update `ragflow/docker/service_conf.yaml.template`:

Before:

```yaml
redis:
  db: 1
  password: '${REDIS_PASSWORD:-infini_rag_flow}'
  host: '${REDIS_HOST:-redis}:6379'
```

After:

```yaml
redis:
  db: 1
  password: '${REDIS_PASSWORD:-}'
  host: '${REDIS_HOST:-redis}:6379'
```

Make sure `MYSQL_USER=rag_flow` is present in `.env`; a missing value prevents RAGFlow from starting.

## Step 5: Start RAGFlow

```bash
docker compose -f docker-compose.yml up -d
docker logs -n 20 -f docker-ragflow-cpu-1
```

If the logs contain no errors, RAGFlow started successfully.

## Step 6: Create an account

Open `http://127.0.0.1:8008`, select **Sign Up**, and create an account.

After registration, sign in.

To disable public registration, set `REGISTER_ENABLED=0` in `ragflow/docker/.env`, then restart:

```dotenv
REGISTER_ENABLED=0
```

```bash
docker compose -f docker-compose.yml down
docker compose -f docker-compose.yml up -d
```

## Step 7: Configure RAGFlow models

Open `http://127.0.0.1:8008` and sign in.

1. Open **Settings** from the top-right menu.
2. Select **Model providers**.
3. For `LLM`, select a provider, click **Add**, and enter the API key.
4. For `TEXT EMBEDDING`, select a provider, click **Add**, and enter the API key.
5. Refresh the page.
6. Open **Set Default Model**, select the LLM and embedding models, and save.

Verify that your provider requires a paid subscription or quota for the selected models.

# Part 2: Configure RAGFlow

## Step 1: Obtain the RAGFlow API key

Open `http://127.0.0.1:8008` and sign in.

Open **Settings** → **API**, then click **Create new Key**. Copy the generated API key.

## Step 2: Configure the control panel

Confirm that the Xiaozhi server version is `0.8.7` or later, then sign in as a super administrator.

1. Open **System Feature Configuration**.
2. Enable **Knowledge Base** and save.
3. Open **Model Configuration** → **Knowledge Base**.
4. Edit `RAG_RAGFlow`.
5. Enter `http://<RAGFLOW_LAN_IP>:8008`. For example:

```text
http://192.168.1.100:8008
```

6. Paste the RAGFlow API key into **API Key**.
7. Save the configuration.

## Step 3: Create a knowledge base

Sign in as a super administrator.

1. Open **Knowledge Base** in the top navigation.
2. Click **Add**.
3. Enter a meaningful name and description, then save.

For example, for a company introduction knowledge base:

- Name: `Introduction`
- Description: `Basic company information, services, contact details, address, and other relevant company information`

Open the knowledge base and click **View** to access its details.

## Step 4: Upload and parse documents

On the knowledge base detail page:

1. Click **Add**.
2. Upload documents.
3. Click **Parse** for each uploaded document.
4. Review the generated chunks.
5. Click **Retrieval Test** to test the knowledge-base search and retrieval behavior.

## Step 5: Let the agent use RAGFlow

Sign in to the control panel. Open **Agent Management**, select an agent, and click **Configure Roles**.

Open **Edit Functions**, select the RAGFlow knowledge base, and save.
