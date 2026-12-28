This document is a development document,If you need to deploy a small mind service,[Click here to see deployment tutorials](../../README.md#%E9%83%A8%E7%BD%B2%E6%96%87%E6%A1%A3)

# Project Introduction

manager-api Project based onSpringBootFramework development.

Develop a code-use editor,When importing items,Selection`manager-api`Folder as Item Directory

# Development environment
JDK 21
Maven 3.8+
MySQL 8.0+
Redis 5.0+
Vue 3.x

# Interface Document
Open after startup:http://localhost:8002/xiaozhi/doc.html

# Run tests.
Two tests.:Pure Unit Test,It's a real deal. MySQL,Redis Integrated Test(`DeviceTest`,`loginControllerTest`,`ModelConfigPersistenceTest`).

Integration tests need to start first. MySQL 8 and Redis 8.When they're not up, the whole class skips.,It won't make it red.,It's written in the journal which depends on what is missing..CI It's different.:Dependency doesn't connect directly to failure.,Don't skip.,In case the door is empty..

Local Docker Start with these two.:

```bash
docker run -d --name xiaozhi-mysql -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=123456 -e MYSQL_DATABASE=xiaozhi_esp32_server mysql:8.0
docker run -d --name xiaozhi-redis -p 6379:6379 redis:8.0
```

Run all tests:

```bash
mvn -B test -DskipTests=false
```

Just trying to compile.,No running tests.:

```bash
mvn -B package -DskipTests=true
```

