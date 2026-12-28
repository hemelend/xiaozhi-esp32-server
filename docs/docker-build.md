# Build Docker Images Locally

This project uses GitHub Actions to build Docker images automatically. If you use the published images, you do not need to build them locally.

Use the following steps if you modify the source code and want to build and deploy it with Docker.

## 1. Prepare the environment

Install Docker:
```bash
sudo apt-get install docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
```

## 2. Build the images

Choose a Docker Hub username and a new version number.
- **Username:** Your Docker Hub username, for example, `xiaozhi`. If you do not need to push the images to Docker Hub, you may use any username.
- **Version:** The version for the images you build, for example, `1.2.3`. You can use a custom version or a date such as `20260609`. Use a distinct version so you can identify what was built and avoid accidentally running an older image.

In the `xiaozhi-esp32-server` project root, build the server and web images:

```bash
cd <project-root>

# Build the server image.
docker build -f Dockerfile-server -t <your-username>/xiaozhi-esp32-server:<new-version> .

# Build the web image.
docker build -f Dockerfile-web -t <your-username>/xiaozhi-esp32-server-web:<new-version> .

```

## 3. Update the Docker Compose configuration

```bash
cd main/xiaozhi-server
```

Edit `docker-compose_all.yml` and replace the image version with the version you just built:

```yaml
services:
  xiaozhi-esp32-server:
    image: <your-username>/xiaozhi-esp32-server:<new-version>   # Replace with your image name.
    ...

  xiaozhi-esp32-server-web:
    image: <your-username>/xiaozhi-esp32-server-web:<new-version>   # Replace with your image name.
    ...
```

## 4. Restart the services

```bash
# Stop the old containers.
docker compose -f docker-compose_all.yml down

# Start the new containers.
docker compose -f docker-compose_all.yml up -d
```

## 5. Verify the deployment

Check the logs to confirm that both services started successfully:

```bash
# View the server logs.
docker logs -f -n 50 xiaozhi-esp32-server

# View the web logs.
docker logs -f -n 50 xiaozhi-esp32-server-web
```
