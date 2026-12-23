# AI chat with Ollama model using Spring AI

[![Java CI with Gradle](https://github.com/andrei-punko/spring-ai-ollama/actions/workflows/gradle.yml/badge.svg)](https://github.com/andrei-punko/spring-ai-ollama/actions/workflows/gradle.yml)

## Prerequisites
- JDK 21
- Gradle isn't required because of embedded Gradle in the project
- Docker (used by integration tests and as preferred way to start Ollama)
- Ollama (install it from [official site](https://ollama.com/download) or use it inside Docker container)
- NVIDIA GPU (recommended) (checked on GeForce RTX 3060 12Gb)
  - On Linux to use GPU you need to install `nvidia-container-toolkit` according
    to [article](https://stackoverflow.com/questions/25185405/using-gpu-from-a-docker-container)

## How to build application

```bash
./gradlew clean build
```

Unit tests run with `./gradlew test` and do not require Docker. Integration tests are tagged separately and run
Docker Compose with Ollama:

```bash
./gradlew integrationTest
```

## How to start Docker containers with Ollama model and Spring AI application

```bash
docker compose -f docker-compose.yml -f docker-compose-prod.yml up --build
```
or use [run-all.bat](run-all.bat) script

The service image is built from the [Dockerfile](Dockerfile), so no local jar build is required beforehand.
The service container has a Docker `HEALTHCHECK` against `/actuator/health`.
The Ollama container is considered healthy once its API server is ready; the model is pulled automatically by
Spring AI on application startup if it is missing.

[docker-compose.yml](docker-compose.yml) defines the shared Ollama container. `docker-compose-prod.yml` is an
override that adds GPU access and the Spring AI service.

The model is configured by the `OLLAMA_MODEL_NAME` environment variable. The default is `tinyllama`;
`docker-compose-prod.yml` sets it to `gemma3:1b` unless overridden in the environment. The first startup waits
up to `10m` for the model download; override this with `OLLAMA_PULL_TIMEOUT` if needed.

Service health is available at `GET http://localhost:8090/actuator/health`. The health check includes Ollama
availability via `GET /api/version`; it reports `DOWN` with HTTP `503` when Ollama is unreachable.
CORS for `/api/**` allows `http://localhost:*` by default; override it with `CORS_ALLOWED_ORIGIN_PATTERNS`.

## How to ask question to AI model

Send POST request to `/api/generate` endpoint exposed by service with question inside `prompt` field of request body.
The response is JSON with the model answer in the `answer` field and the conversation identifier:
`{"conversationId": "...", "answer": "..."}`. Pass the same `conversationId` in the next request to continue the
dialog; if omitted, a new conversation is started. Conversation history is kept in memory and is not persisted across
restarts.
For example:
```shell
curl -i -H 'Content-Type: application/json' \
  -d '{ "prompt": "Tell me about Belarus" }' \
  -X POST http://localhost:8090/api/generate
```

```shell
curl -i -H 'Content-Type: application/json' \
  -d '{ "prompt": "Describe primitive types in Java" }' \
  -X POST http://localhost:8090/api/generate
```

```shell
curl -i -H 'Content-Type: application/json' \
  -d '{ "prompt": "Write code of bubble sort using Java" }' \
  -X POST http://localhost:8090/api/generate
```

For streaming responses use Server-Sent Events endpoint `/api/generate/stream`:
```shell
curl -N -H 'Content-Type: application/json' \
  -d '{ "prompt": "Write code of bubble sort using Java" }' \
  -X POST http://localhost:8090/api/generate/stream
```
The conversation identifier is returned in the `X-Conversation-Id` response header; send it in the request body as
`conversationId` to continue the same conversation. If an error occurs during streaming, the stream emits an `error`
event whose JSON data is an RFC 7807 `ProblemDetail`.

Or you could use prepared collection of Postman requests from [postman folder](postman). Just import them into your
Postman

## Video with description of the project

[//]: # ([YouTube link]&#40;https://youtu.be/SoDIjw-Ov8o&#41;)
[![YouTube link](https://markdown-videos-api.jorgenkh.no/url?url=https%3A%2F%2Fyoutu.be%2FSoDIjw-Ov8o)](https://youtu.be/SoDIjw-Ov8o)

## Appendix: communication with Ollama started inside a Docker container

According to [instruction](https://ollama.com/blog/ollama-is-now-available-as-an-official-docker-image)

### Run Ollama inside a Docker container (using NVIDIA GPU) (preferred)
```bash
docker run -d --gpus=all -v ollama:/root/.ollama -p 11434:11434 --name ollama_container ollama/ollama
```
or

### Run Ollama inside a Docker container (using CPU)
```bash
docker run -d -v ollama:/root/.ollama -p 11434:11434 --name ollama_container ollama/ollama
```

### Pull an AI model into Ollama Docker container

The application pulls the configured model automatically on startup. To pull it manually:
```bash
docker exec -it ollama_container ollama pull tinyllama
```

### List AI models inside Ollama Docker container
```bash
docker exec -it ollama_container ollama list
```

### Stop Docker container
```bash
docker stop ollama_container && docker rm ollama_container
```
