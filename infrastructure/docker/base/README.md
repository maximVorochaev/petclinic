# Base Java Docker Image

`infrastructure/docker/base/java.Dockerfile` сам по себе **не используется автоматически**.

Идея файла простая: это общий базовый образ для всех JVM-сервисов.

## Зачем нужен `base/java.Dockerfile`

- Один раз собираешь базовый образ.
- Dockerfile каждого сервиса наследуется от него через `FROM`.
- В итоге все сервисы используют единые Java-настройки и окружение.

## Шаг 1: собрать base image (один раз)

```bash
docker build -t pet-platform/java-base:21 -f infrastructure/docker/base/java.Dockerfile .
```

После сборки в Docker registry (локальном или удаленном) появляется образ:

`pet-platform/java-base:21`

## Шаг 2: использовать base image в сервисах

Пример: `services/pet-service/Dockerfile`

```dockerfile
FROM pet-platform/java-base:21

ARG JAR_FILE=target/pet-service.jar
COPY ${JAR_FILE} app.jar

EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
```
✅ Этот образ используют ВСЕ сервисы
✅ Меняется редко
✅ Общая JVM, безопасность, user

docker compose -f infrastructure/compose/docker-compose-app.yml build
docker compose -f infrastructure/compose/docker-compose-app.yml up -d