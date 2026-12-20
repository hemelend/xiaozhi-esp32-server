# Technical Documentation: `xiaozhi-esp32-server`

**Contents:**

1. [Introduction](#1-introduction)
2. [System Architecture](#2-system-architecture)
3. [Core Components in Depth](#3-core-components-in-depth)
   * [3.1. `xiaozhi-server` (Core AI Engine - Python)](#31-xiaozhi-server-core-ai-engine---python)
   * [3.2. `manager-api` (Management Backend - Java Spring Boot)](#32-manager-api-management-backend---java-spring-boot)
   * [3.3. `manager-web` (Web Management Frontend - Vue.js)](#33-manager-web-web-management-frontend---vuejs)
   * [3.4. `manager-mobile` (Mobile Management Console - uni-app + Vue 3)](#34-manager-mobile-mobile-management-console---uni-app--vue-3)
   * [3.5. `digital-human` (Digital Human Test Module - Python + Web)](#35-digital-human-digital-human-test-module---python--web)
4. [Data Flows and Interaction Mechanisms](#4-data-flows-and-interaction-mechanisms)
5. [Core Features](#5-core-features)
6. [Deployment and Configuration Overview](#6-deployment-and-configuration-overview)

---

## 1. Introduction

`xiaozhi-esp32-server` is a comprehensive backend system for smart hardware based on ESP32. Its primary goal is to help developers quickly build a robust server infrastructure that understands natural-language commands, efficiently uses AI services for speech recognition, natural-language understanding, and speech synthesis, manages networked (IoT) devices, and provides a web-based interface for system configuration and management.

By integrating several technologies into a modular, scalable platform, the project simplifies and accelerates the development of customized voice assistants and smart-control systems. It is more than a simple server: it bridges hardware, AI capabilities, and user administration.

---

## 2. System Architecture

`xiaozhi-esp32-server` uses a distributed, multi-component architecture to ensure modularity, maintainability, and scalability. The core components cooperate according to well-defined responsibilities:

1. **ESP32 hardware (client device):**
   * Captures user voice commands.
   * Sends the captured raw audio to `xiaozhi-server` for processing.
   * Receives synthesized speech from `xiaozhi-server` and plays it through a speaker.
   * Controls connected peripherals or IoT devices, such as smart lights and sensors, according to commands received from `xiaozhi-server`.

2. **`xiaozhi-server` (Core AI Engine - Python):**
   * Establishes stable, low-latency, full-duplex communication with ESP32 devices through WebSocket.
   * Receives audio streams and uses voice activity detection (VAD) to identify valid speech segments.
   * Integrates configurable local or cloud automatic speech recognition (ASR) services and converts speech into text.
   * Uses large language models (LLMs) to understand intent, generate replies, and perform natural-language understanding.
   * Maintains context and memory across multiple conversation turns.
   * Calls text-to-speech (TTS) services to synthesize natural speech from generated text.
   * Executes custom commands through a plugin system, including IoT control logic.
   * Retrieves detailed runtime configuration from `manager-api`.

3. **`manager-api` (Management Backend - Java):**
   * Provides secure RESTful APIs for the management system.
   * Supports user authentication, authorization, and account management.
   * Registers ESP32 devices and maintains their settings.
   * Persists system configuration, including AI provider choices, API keys, device parameters, and plugin settings, in MySQL.
   * Provides endpoints from which `xiaozhi-server` retrieves current configuration.
   * Manages TTS voices and OTA firmware-update workflows and metadata.
   * Uses Redis as a cache for frequently accessed data such as sessions and configuration, improving API and system performance.

4. **`manager-web` (Web Control Panel - Vue.js):**
   * Provides an administrator-facing graphical interface for the system.
   * Configures AI providers and parameters for ASR, LLM, TTS, and other services.
   * Manages users, roles, and permissions.
   * Registers and manages ESP32 devices.
   * Customizes TTS voices and manages OTA firmware updates and system dictionaries.
   * Interacts with the complete set of management functions exposed by `manager-api`.

5. **`manager-mobile` (Mobile Management Console - uni-app):**
   * Provides a mobile management interface based on uni-app v3, Vue 3, and Vite.
   * Supports Android, iOS, H5, and WeChat Mini Programs.
   * Supports user login, device management, and AI-service configuration.
   * Uses alova with `@alova/adapter-uniapp` for API communication and Pinia for state management.

6. **`digital-human` (Digital Human Test Module - Python + Web):**
   * Provides a local browser test page and supporting front-end resources.
   * Includes a local wake-word runtime and event bridge.
   * Uses Sherpa-ONNX for local wake-word detection.
   * Helps validate page interaction, audio behavior, and wake-word event handling independently of the main services.

**High-level interaction flows:**

* **Primary voice interaction:** The ESP32 captures the user's voice and sends audio in real time over WebSocket to `xiaozhi-server`. The server performs VAD, ASR, LLM/NLU, and TTS processing, then sends the synthesized speech back to the ESP32 over WebSocket.
* **Management configuration:** An administrator uses `manager-web`, which calls the RESTful HTTP APIs exposed by `manager-api`. JSON is used for request and response bodies.
* **Configuration synchronization:** When it starts or receives a configured update trigger, `xiaozhi-server` requests the latest runtime configuration from `manager-api`. This allows changes made in the web console to reach the core AI engine promptly.

This backend/service and core/management separation lets `xiaozhi-server` focus on real-time AI processing while `manager-api` and `manager-web` provide a powerful administration platform. Clear component responsibilities support independent development, testing, deployment, and scaling.

```text
xiaozhi-esp32-server
  ├─ xiaozhi-server       Port 8000, Python: ESP32 communication
  ├─ manager-web          Port 8001, Node.js + Vue: web console
  ├─ manager-api          Port 8002, Java: console API
  ├─ manager-mobile       Cross-platform mobile management app
  └─ digital-human        Python + Web: local testing, wake-word runtime, event bridge
```

---

## 3. Core Components in Depth

### 3.1. `xiaozhi-server` (Core AI Engine - Python)

`xiaozhi-server` is the intelligent core of the system. It handles voice interaction, AI-provider integration, and communication with ESP32 devices. Its design emphasizes efficient, flexible, and scalable voice-AI processing.

* **Core objectives:**
  * Provide real-time voice-command processing for ESP32 devices.
  * Integrate ASR, LLM/NLU, TTS, VAD, intent recognition, and conversation memory.
  * Manage conversation flow and context between users and devices.
  * Execute custom functions and control IoT devices through plugins.
  * Load and update configuration dynamically through `manager-api`.

* **Core technology stack:**
  * **Python 3:** The primary language, chosen for the broad AI/ML ecosystem and rapid development capabilities.
  * **Asyncio:** Provides asynchronous concurrency for many ESP32 WebSocket connections and non-blocking calls to external AI APIs.
  * **`websockets` library:** Implements the WebSocket server and full-duplex communication with ESP32 clients.
  * **HTTP clients (`aiohttp`, `httpx`):** Retrieve configuration from `manager-api` and call cloud AI APIs asynchronously.
  * **YAML (PyYAML):** Parses the local `config.yaml` file.
  * **FFmpeg:** An external dependency checked by `app.py` through `check_ffmpeg_installed()`. It is used for audio processing and format conversion when needed.

* **Key implementation details:**

  1. **AI-provider pattern (`core/providers/`):**
     * Each AI service type - ASR, TTS, LLM, VAD, intent recognition, memory, or VLLM - has an abstract base class (ABC) under its provider subdirectory. For example, `core/providers/asr/base.py` defines the interfaces that implementations must provide.
     * Concrete providers are independent Python classes. Examples include `core/providers/asr/fun_local.py` for local FunASR and `core/providers/llm/openai.py` for OpenAI GPT integration.
     * Concrete providers inherit their base class and implement the required interface. Some providers use DTOs stored in local `dto/` directories to structure service data.
     * `core/utils/modules_initialize.py` acts as a factory. At startup or after a configuration update, it reads `selected_module` and provider settings, imports the provider classes, and creates instances.

  2. **WebSocket communication and connection handling (`app.py`, `core/websocket_server.py`, `core/connection.py`):**
     * `app.py` initializes FFmpeg checks, configuration, and logging.
     * It creates or loads `auth_key`, a JWT key that protects HTTP interfaces such as `/mcp/vision/explain`. If `manager-api.secret` is empty, it generates a UUID as `auth_key`.
     * `asyncio.create_task()` starts the WebSocket server, listening at endpoints such as `ws://0.0.0.0:8000/xiaozhi/v1/`, and `SimpleHttpServer`, listening at endpoints such as `http://0.0.0.0:8003/xiaozhi/ota/`.
     * `monitor_stdin()` keeps the application alive or processes terminal input in supported environments.
     * `core/websocket_server.py` listens for ESP32 connections. Each successful connection receives an independent `ConnectionHandler` instance, typically defined in `core/connection.py`, isolating device conversation state and concurrency.
     * `_http_response` provides a simple HTTP response for non-WebSocket GET requests on the same port, such as a "Server is running" health response.
     * `update_config()` uses `config_lock` (`asyncio.Lock`) for atomic updates, calls `get_config_from_api()` to retrieve configuration, and uses `check_vad_update()` and `check_asr_update()` to avoid unnecessary module reinitialization. It then calls `initialize_modules()` to switch providers dynamically.

  3. **Message handling and conversation flow (`core/handle/` and `ConnectionHandler`):**
     * `ConnectionHandler` receives ESP32 messages and dispatches them to handlers in `core/handle/` according to message type and conversation state.
     * `helloHandle.py` handles initial handshake, authentication, and initialization.
     * `receiveAudioHandle.py` receives audio, invokes the VAD provider, and passes valid speech to the ASR provider.
     * `textHandle.py` / `intentHandler.py` process recognized text with the intent and LLM providers.
     * `functionHandler.py` looks up and executes plugin functions when an LLM response requests a function call.
     * `sendAudioHandle.py` sends the generated text to the TTS provider and returns synthesized audio over WebSocket.
     * `abortHandle.py` handles TTS interruption commands.
     * `iotHandle.py` and `mcpHandle.py` handle IoT-control instructions and MCP communication.

  4. **Plugin-based extensions (`plugins_func/`):**
     * Functions are stored as independent Python scripts in `plugins_func/functions/`, such as `get_weather.py` and `hass_set_state.py` for Home Assistant integration.
     * `loadplugins.py` scans and loads plugins at startup.
     * `register.py` or decorators in plugin modules define function metadata:
       * **Function name:** The identifier used in LLM function calls.
       * **Description:** Explains the function's purpose to the LLM.
       * **Parameter schema:** Usually JSON Schema, defining argument types, required fields, and descriptions.
     * When the LLM decides to use a tool, it creates a structured function-call request. `functionHandler.py` finds and executes the corresponding Python function and returns the result to the LLM, which uses it to generate the final reply.

  5. **Configuration management (`config/`):**
     * `config_loader.py`, invoked through `settings.py`, loads base settings from `config.yaml` in the project root.
     * `manage_api_client.py` uses an HTTP library such as `aiohttp` to retrieve remote configuration from `manager-api`. Remote values usually override matching local values.
     * `logger.py` initializes logging and may use Loguru or the standard `logging` package. Tags such as `logger.bind(tag=TAG)` aid filtering and tracing.
     * `config/assets/` contains static audio resources such as `bind_code.wav` and error alerts.

  6. **Auxiliary HTTP service (`core/http_server.py`):**
     * Runs alongside the WebSocket server and handles HTTP requests.
     * Serves OTA firmware downloads through `/xiaozhi/ota/` and may also expose interfaces such as `/mcp/vision/explain` for vision analysis.

The provider and plugin patterns make `xiaozhi-server` a modular, asynchronous, configuration-driven Python application that can adapt to different AI providers and grow with additional features.

---

### 3.2. `manager-api` (Management Backend - Java Spring Boot)

`manager-api` is the central management and administration hub of the `xiaozhi-esp32-server` ecosystem, built with Java and Spring Boot.

* **Core objectives:**
  * Provide secure, stable, RESTful APIs for `manager-web`.
  * Supply centralized runtime configuration to `xiaozhi-server` instances.
  * Persist users, devices, AI-provider settings, API keys, TTS voice parameters, and OTA firmware metadata.

* **Core technology stack:**
  * **Java 21:** JDK version used by the project.
  * **Spring Boot 3:** Core framework for standalone, production-grade Spring applications, including auto-configuration and embedded Tomcat.
  * **Spring MVC:** Builds web applications and RESTful APIs.
  * **MyBatis-Plus:** Enhances MyBatis with ORM features, CRUD operations, condition builders, and code-generation support.
  * **MySQL:** Primary relational database for persistent management data and configuration.
  * **Druid:** JDBC connection pool with monitoring and performance features.
  * **Redis / Spring Data Redis:** In-memory data storage for caching and sessions.
  * **Apache Shiro:** Authentication and authorization framework.
  * **Liquibase:** Version-controlled, database-independent schema changes.
  * **Knife4j:** Swagger-based API documentation UI, available at `/xiaozhi/doc.html`.
  * **Maven:** Build automation and dependency management.
  * **Lombok:** Generates constructors, getters, setters, `equals`, `hashCode`, and `toString` from annotations.
  * **HuTool / Google Guava:** Utility libraries for common programming tasks.
  * **Aliyun Dysmsapi:** SMS SDK used for verification codes and notifications.

* **Key implementation details:**

  1. **Modular structure (`modules/`):** Business logic under `src/main/java/xiaozhi/modules/` is divided into domains such as `sys`, `agent`, `device`, `config`, `security`, `timbre`, and `ota`.
  2. **Layered architecture:**
     * **Controller:** Classes under `xiaozhi.modules.[module].controller` use Spring MVC annotations such as `@GetMapping` and `@PostMapping` to define endpoints.
     * **Service:** Classes under `xiaozhi.modules.[module].service` implement business rules and coordinate transactions and data access.
     * **DAO/Mapper:** Interfaces under `xiaozhi.modules.[module].dao` use MyBatis-Plus `BaseMapper<Entity>` and optional `@Select` / `@Update` annotations or XML mappings.
     * **Entity:** Classes under `xiaozhi.modules.[module].entity` map to database tables through annotations such as `@TableName` and `@TableId`.
     * **DTO:** Classes under `xiaozhi.modules.[module].dto` transfer data between API, controllers, and services without exposing entity structure directly.
  3. **Shared components (`common/`):** Includes `BaseDao`, `BaseEntity`, `BaseService`, `CrudService`, framework configuration, custom annotations, AOP aspects, global exception handling, utilities, validation helpers, XSS protection, and MyBatis-Plus field population.
  4. **Security:** Apache Shiro realms load users and permissions from the database. Filter chains protect endpoints and, for REST APIs, can combine with OAuth2 or JWT-style token mechanisms.
  5. **Database versioning:** Liquibase XML changelogs define and apply table, index, and initial-data changes consistently across environments.
  6. **API documentation:** Full REST API documentation is available at https://2662r3426b.vicp.fun/xiaozhi/doc.html, including endpoint descriptions, examples, and interactive testing.

These technologies provide a modular, maintainable, secure, and extensible Java backend.

---

### 3.3. `manager-web` (Web Management Frontend - Vue.js)

`manager-web` is a Vue.js 2 single-page application (SPA) that provides an interactive graphical interface for administrators.

* **Core objectives:**
  * Provide a centralized web control panel.
  * Manage AI providers, API keys, licenses, and parameters.
  * Manage users, roles, and permissions.
  * Register and configure ESP32 devices.
  * Customize TTS voices and manage OTA updates, system parameters, and dictionaries.

* **Core technology stack:**
  * **Vue.js 2:** Progressive JavaScript framework for component-based user interfaces.
  * **Vue CLI:** Project scaffolding, development server with hot module replacement, and production builds through Webpack.
  * **Vue Router:** SPA navigation without full-page reloads.
  * **Vuex:** Centralized state for users, devices, and system configuration.
  * **Element UI:** Vue 2 desktop components for forms, tables, dialogs, navigation, and messages.
  * **JavaScript ES6+:** Primary front-end implementation language.
  * **SCSS:** Variables, nesting, mixins, and inheritance for maintainable styles.
  * **Flyio or Axios:** HTTP/AJAX communication with `manager-api`.
  * **Webpack:** Bundles JavaScript, CSS, images, and fonts for production.
  * **Workbox:** Generates and manages Service Workers for caching and PWA capabilities.
  * **Opus libraries (`opus-decoder`, `opus-recorder`):** Support browser-side microphone testing, audio recording, and Opus playback.

* **Key implementation details:**

  1. **SPA structure:** `public/index.html` loads the application; Vue Router updates views without reloading HTML.
  2. **Component architecture:** Reusable `.vue` components are organized under `src/views/`, `src/components/`, and `src/App.vue`.
  3. **Routing:** `src/router/index.js` maps URLs to views and may use navigation guards such as `beforeEach` to enforce authentication.
  4. **State management:** `src/store/index.js` defines state, getters, synchronous mutations, and asynchronous actions. Login actions call the API and commit mutations such as `SET_USER_INFO` after receiving user data and a token.
  5. **API communication:** Modules under `src/apis/` export functions for backend endpoints. Interceptors add tokens and process authentication or server errors globally.
  6. **Styles and resources:** `src/styles/global.scss`, scoped component styles, and `src/assets/` contain shared styles and static resources.
  7. **PWA features:** Workbox configuration can cache resources and provide limited offline access.
  8. **Environment configuration:** `.env`, `.env.development`, and `.env.production` define variables such as `VUE_APP_API_BASE_URL` for each build environment.

Together, these technologies support a powerful, maintainable management interface for `xiaozhi-esp32-server`.

---

### 3.4. `manager-mobile` (Mobile Management Console - uni-app + Vue 3)

`manager-mobile` is a cross-platform management application built with uni-app v3, Vue 3, and Vite. It provides system administrators with a mobile interface for management tasks.

* **Core objectives:**
  * Provide convenient mobile management, optimized for smaller screens.
  * Support login, device management, and AI-service configuration.
  * Run on iOS, Android, H5, and WeChat Mini Programs from a shared codebase.
  * Deliver a smooth and efficient management experience.

* **Platform compatibility:**

| H5 | iOS | Android | WeChat Mini Program |
| -- | --- | ------- | ------------------- |
| Yes | Yes | Yes | Yes |

* **Core technology stack:**
  * **uni-app v3:** Builds applications for iOS, Android, H5, and mini programs.
  * **Vue 3:** Provides improved performance and modern framework features.
  * **Vite:** Fast development and build tooling.
  * **pnpm:** Fast package manager with efficient disk usage.
  * **alova:** Lightweight request library; `@alova/adapter-uniapp` adapts it to uni-app.
  * **Pinia:** State management with concise APIs and TypeScript support.
  * **UnoCSS:** Flexible on-demand atomic CSS engine.
  * **TypeScript:** Adds type safety to application code.

* **Key implementation details:**

  1. **Cross-platform architecture:** A single codebase targets multiple platforms, with conditional compilation handling platform-specific limitations and behavior.
  2. **Project structure:**
     * `src/App.vue`: Root component and global configuration.
     * `src/main.ts`: Entry file that initializes Vue and plugins and registers routing interceptors.
     * `src/pages/`: Login, device management, and other pages.
     * `src/layouts/`: Default and tabbed layouts.
     * `src/api/`: Backend API communication.
     * `src/store/`: Pinia state management.
     * `src/components/`: Reusable components.
     * `src/utils/`: Shared utility functions.
  3. **Network requests:** alova and `@alova/adapter-uniapp` manage headers, authentication, and errors. `.env` files control API addresses and environment switching.
  4. **Routing and authorization:** uni-app routing and navigation guards perform login checks and permission control. Unauthenticated access to protected pages redirects to the login page.
  5. **State management:** Pinia manages shared state such as user information and device lists. `pinia-plugin-persistedstate` persists selected state.
  6. **Build and release:** Build commands support WeChat Mini Programs, Android, and iOS. HBuilderX cloud packaging simplifies App builds.

Using these technologies, `manager-mobile` provides a complete, fluid mobile management tool that allows administrators to configure and manage the system from anywhere.

---

### 3.5. `digital-human` (Digital Human Test Module - Python + Web)

`digital-human` is an independent module for testing digital-human interactions locally. It provides test pages, page resources, a wake-word runtime, and an event bridge to help developers validate interaction, audio, and wake-word behavior.

* **Core objectives:**
  * Provide an independent local test page for digital-human interactions.
  * Provide a local wake-word runtime with keyword detection and event reporting.
  * Bridge the front-end page and local runtime through events.
  * Support independent development, debugging, and deployment.

* **Core technology stack:**
  * **Python 3:** Starts local services and manages the wake-word runtime and event bridge.
  * **Native HTML/CSS/JavaScript:** Builds the test page and interaction logic.
  * **Sherpa-ONNX:** Performs local wake-word detection.
  * **ThreadingHTTPServer / WebSocket bridge:** Hosts test pages, health checks, and local event communication.

* **Key implementation details:**

  1. **Entry points and page resources:**
     * `start.py` initializes the test runtime.
     * `index.html` is the test-page entry point.
     * `js/`, `css/`, `images/`, and `resources/` contain scripts, styles, and assets.
  2. **Local test runtime:**
     * `wakeword_runtime/` contains the runtime implementation.
     * The runtime loads configuration, initializes logging, captures audio, detects keywords, and manages service lifecycle.
     * The module exposes the test page, event bridge, and health-check interfaces through a local HTTP service.
  3. **Wake-word detection flow:**
     * Sherpa-ONNX keyword models support local wake-word triggering.
     * Model files and keyword configuration are under `wakeword_runtime/models/` and corresponding configuration files.
     * The page observes runtime status and trigger results through the event bridge.
  4. **Debugging and integration:**
     * Open the local page in a browser after startup to test audio playback, receiving, and interaction logic.
     * The event bridge synchronizes wake-word status to the page and helps diagnose the local pipeline.
     * Model download, runtime configuration, and usage details are in `docs/digital-human-wakeword.md`.

The independent module allows developers to validate the digital-human interface and wake-word pipeline without depending on the complexity of the main service environment.

---

## 4. Data Flows and Interaction Mechanisms

The system components communicate through defined data flows and protocols. Real-time communication primarily uses WebSocket, while management and configuration use RESTful APIs.

### 4.1. Core Voice Interaction (ESP32 Device <-> `xiaozhi-server`)

This process is real-time and uses WebSocket for low-latency, bidirectional data exchange.

* **Communication protocol documentation:**
  * The detailed communication protocol is available at https://ccnphfhqs21z.feishu.cn/wiki/M0XiwldO9iJwHikpXD5cEx71nKh.
  * It describes the WebSocket protocol between ESP32 and `xiaozhi-server`, including connection establishment and handshakes, audio formats, control commands, status reports, and error handling.

* **Connection and handshake:**
  * The ESP32 acts as a client and connects to an endpoint such as `ws://<server-ip>:<websocket-port>/xiaozhi/v1/`.
  * `xiaozhi-server` (`core/websocket_server.py`) accepts the connection and creates an independent `ConnectionHandler` for each ESP32 session.
  * After connection, `core/handle/helloHandle.py` may perform an initial handshake that exchanges device identity, authentication, protocol version, or basic status.

* **Audio upload (ESP32 -> `xiaozhi-server`):**
  * The ESP32 microphone captures raw audio, commonly PCM or compressed Opus data.
  * It sends audio chunks as WebSocket binary messages to the corresponding `ConnectionHandler`.
  * `core/handle/receiveAudioHandle.py` receives, buffers, and processes the audio.

* **AI processing inside `xiaozhi-server`:**
  * **VAD (Voice Activity Detection):** `receiveAudioHandle.py` uses the configured VAD provider, such as SileroVAD, to identify speech boundaries and filter silence or noise.
  * **ASR (Automatic Speech Recognition):** Valid speech is sent to a configured local provider such as FunASR or a cloud ASR service, which converts it to text.
  * **NLU/LLM:** ASR text, conversation context from the memory provider, and function descriptions from `plugins_func/` are passed to the configured LLM provider.
  * **Function execution:** If the LLM decides to call an external function, it generates a structured function-call request. `core/handle/functionHandler.py` finds and executes the corresponding Python plugin and returns the result to the LLM.
  * **Reply generation:** The LLM combines the user input, context, and function results to generate a final text reply.
  * **Memory update:** The turn, including the question, reply, and possible function call, is processed by the memory provider and retained for later turns.
  * **TTS (Text-to-Speech):** The final text is sent to the configured TTS provider and synthesized as an audio stream such as MP3 or WAV.

* **Audio response (`xiaozhi-server` -> ESP32):**
  * `core/handle/sendAudioHandle.py` sends synthesized audio back as WebSocket binary messages.
  * The ESP32 receives the chunks and plays them through its speaker.

* **Control and status messages:**
  * ESP32 and `xiaozhi-server` exchange JSON-encoded text messages in addition to audio streams.
  * **ESP32 -> server:** The device sends status, network or microphone state, error codes, or control commands such as stopping TTS playback.
  * **Server -> ESP32:** The server sends listening, stopping, sensitivity, or configuration commands.
  * `abortHandle.py`, `reportHandle.py`, and similar modules parse and respond to these messages.

### 4.2. Management and Configuration (`manager-web` <-> `manager-api` <-> `xiaozhi-server`)

This flow relies mainly on HTTP/HTTPS RESTful API request-response interactions.

* **Administrator UI to backend (`manager-web` -> `manager-api`):**
  * The Vue.js application in `manager-web` uses modules under `src/apis/module/` to call REST API endpoints, commonly with GET, POST, PUT, or DELETE.
  * Request and response bodies normally use JSON.
  * `@RestController` classes in `manager-api` receive the request. Apache Shiro performs authentication and authorization checks.
  * After validation, a controller dispatches the request to the service layer, which may query MySQL through MyBatis-Plus or use Redis caching.
  * `manager-api` returns a JSON HTTP response, and `manager-web` updates Vuex state and the interface.

* **Configuration synchronization (`manager-api` -> `xiaozhi-server`):**
  * `xiaozhi-server` depends on dynamic configuration from `manager-api`, including provider choices and API keys.
  * `config/manage_api_client.py` requests configuration at startup or when `WebSocketServer.update_config()` is triggered.
  * `manager-api` returns the required JSON configuration.
  * `xiaozhi-server` updates its state and may reinitialize AI modules so that the new settings take effect.

* **OTA firmware update (conceptual flow):**
  * An administrator uploads an ESP32 firmware package from `manager-web` to a `manager-api` endpoint.
  * `manager-api` stores the firmware and metadata such as version and supported device model.
  * When an OTA update is triggered, `manager-api` may notify `xiaozhi-server` through polling, an update-notification API, or a message queue.
  * `xiaozhi-server` may send the firmware download URL to the target ESP32 over WebSocket.
  * The ESP32 downloads the firmware through HTTP GET. The URL may point to `SimpleHttpServer` under `/xiaozhi/ota/`, `manager-api`, or a dedicated file server.

### 4.3. Main Protocol Summary

* **WebSocket:** Used for ESP32 and `xiaozhi-server` communication because it supports real-time, low-latency, bidirectional audio streaming and control-message delivery.
* **RESTful APIs (HTTP/HTTPS with JSON):** Used for browser-to-management-service and server-to-management-service request-response interactions. Its stateless model, broad library support, and clear semantics suit these administrative operations.

The combined communication strategy addresses both real-time voice interaction and standardized management requests while keeping the two concerns appropriately separated.

---

## 5. Core Features

`xiaozhi-esp32-server` provides a broad feature set for building advanced voice-control applications:

1. **Complete voice-interaction backend:** End-to-end handling from voice capture to reply generation and action execution.
2. **Modular, replaceable AI services:**
   * Supports ASR, LLM, TTS, VAD, intent recognition, and memory providers.
   * Dynamically selects and configures cloud APIs or local models to balance cost, performance, privacy, and language support.
3. **Advanced dialogue management:**
   * Supports wake-word activation, press-to-talk, and real-time interruption.
   * Retains context for coherent multi-turn conversations.
   * Automatically enters sleep mode after inactivity.
4. **Multilingual support:** Recognizes and synthesizes languages including Mandarin, Cantonese, English, Japanese, and Korean, depending on the selected providers.
5. **Plugin-based extensions:**
   * Developers can add custom skills or functions, such as weather lookup, smart-home control, or news retrieval.
   * LLM function calls trigger plugins according to provided JSON schemas.
   * Includes support for Home Assistant integration.
6. **IoT device control:** Manages smart-home devices and other IoT hardware through voice commands and plugins.
7. **Web management console (`manager-web` and `manager-api`):**
   * Configures AI providers, API keys, and operation parameters.
   * Provides role-based user management.
   * Registers and manages ESP32 devices.
   * Customizes TTS voices.
   * Manages OTA firmware updates.
   * Manages system parameters and dictionaries.
8. **Flexible deployment:** Supports Docker containers, simplified server-only or full-stack setups, and direct source deployment.
9. **Dynamic remote configuration:** `xiaozhi-server` retrieves configuration from `manager-api` and can apply provider and settings changes without a full restart.
10. **Open-source and community-driven:** Licensed under the MIT License to encourage transparency, collaboration, and contributions.
11. **Cost-effective setup:** A beginner-friendly, all-free setup can use free AI-service tiers or local models.
12. **Progressive Web App:** `manager-web` integrates a Service Worker for caching and potential offline access.
13. **Detailed API documentation:** Knife4j exposes interactive OpenAPI/Swagger documentation for `manager-api` REST endpoints.

Together, these features provide a strong, adaptable, and user-friendly platform for complex voice-interaction applications.

---

## 6. Deployment and Configuration Overview

The system provides several deployment methods and configuration options to support different environments and requirements.

**Deployment options:**

1. **Docker deployment:**
   * **Simplified installation (`xiaozhi-server` only):** Deploys the Python core for voice-AI processing and IoT control. It does not include the web management console or database-backed OTA features. Configuration is normally managed through local `config.yaml`, but it may point to an existing `manager-api` instance.
   * **Full-module installation:** Deploys `xiaozhi-server`, Java `manager-api`, Vue.js `manager-web`, MySQL, and Redis. This provides the complete system and web configuration console.
   * Dockerfiles are provided for each service. `docker-compose.yml` and `docker-compose_all.yml` orchestrate the basic and full deployments, respectively. `docker-setup.sh` can automate part of the Docker environment setup.

2. **Source deployment:**
   * Requires Python for `xiaozhi-server`, Java/Maven for `manager-api`, and Node.js/Vue CLI for `manager-web`.
   * A full-module installation also requires manually configured MySQL and Redis services.
   * This approach is suited to development, deep customization, debugging, or production environments with specialized requirements.

**Configuration management:**

1. **`xiaozhi-server` configuration:**
   * **Local `config.yaml`:** The primary YAML file in the `xiaozhi-server` root defines the server port, AI providers, API keys or model paths, plugins, and logging level.
   * **Remote configuration:** `xiaozhi-server` retrieves runtime settings from `manager-api`. Remote values normally override matching values in local `config.yaml`.
     * **Centralized management:** Administrators configure all settings through `manager-web`.
     * **Dynamic updates:** `xiaozhi-server` refreshes configuration and reinitializes AI modules without a full service restart.
   * `config/config_loader.py` and `config/manage_api_client.py` load, merge, and retrieve configuration.

2. **`manager-api` configuration:**
   * Spring Boot settings are primarily in `src/main/resources/application.properties` or `application.yml`.
   * Key settings include MySQL connection details, Redis address and port, service port (default 8002), Apache Shiro settings, and third-party integrations such as Aliyun SMS.

3. **`manager-web` configuration:**
   * Environment settings are in `.env`, `.env.development`, and `.env.production`.
   * The most important setting is commonly `VUE_APP_API_BASE_URL`, the base URL for API requests to `manager-api`.

4. **Predefined configurations:**
   * **Beginner all-free setup:** Uses free AI-service tiers or completely local models to minimize initial and operating cost.
   * **All-streaming setup:** Prioritizes response speed and interaction fluidity, generally using streaming AI services that may be paid.
   * These presets guide provider configuration through `manager-web` or direct edits to `config.yaml`.

For a full-module deployment, `manager-web` is the recommended interface for most configuration tasks because it provides a user-friendly workflow from persistent settings in `manager-api` to runtime settings used by `xiaozhi-server`.

---
