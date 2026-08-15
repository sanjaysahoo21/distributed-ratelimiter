# Distributed Rate Limiter

A standalone Spring Boot service that protects a REST API using a Redis-backed sliding window log rate limiter.

## Features

- `POST /api/data` protected endpoint with `X-RateLimit-*` headers
- `POST /api/rate-limit/configure` to store per-API-key limits in Redis
- `GET /api/rate-limit/status/{apiKey}` to inspect current usage
- `DELETE /api/rate-limit/reset/{apiKey}` to clear a key's request log
- Redis Sorted Set for request timestamps
- Redis Hash for API key configuration
- Atomic limiter check implemented with Lua

## Requirements

- Java 17
- Maven 3.9+
- Docker
- Redis on `localhost:6379`

## Start Redis

From the project root:

```bash
chmod +x setup-redis.sh
./setup-redis.sh
```

On Windows, you can also run the commands from a Git Bash or WSL shell.

## Build

```bash
mvn clean test
```

## Run

```bash
mvn spring-boot:run
```

## API

### Protected endpoint

```bash
curl -i -X POST http://localhost:8080/api/data -H "X-API-Key: key123"
```

### Configure rate limit

```bash
curl -i -X POST http://localhost:8080/api/rate-limit/configure \
  -H "Content-Type: application/json" \
  -d '{"apiKey":"key123","requestsPerMinute":20}'
```

### Check status

```bash
curl -i http://localhost:8080/api/rate-limit/status/key123
```

### Reset a key

```bash
curl -i -X DELETE http://localhost:8080/api/rate-limit/reset/key123
```

## Redis keys

- Configuration hash: `rate-limit:configs`
- Request log sorted set: `rate-limit:requests:{apiKey}`


## Notes

- The default limit is 10 requests per minute for API keys without a custom configuration.
- Redis errors are converted to HTTP 500 responses.
