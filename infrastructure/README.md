# Зачем отдельные Docker Compose для Keycloak, Kafka и Redis

Разделение на отдельные `docker-compose.yml` нужно для удобной разработки и тестирования:

- У каждого сервиса свои зависимости, которые могут конфликтовать.
- Инфраструктурные компоненты часто ресурсоемкие, их не всегда нужно поднимать вместе.
- Можно запускать только то, что нужно в конкретный момент.
- Проще управлять lifecycle каждого компонента отдельно.

## Структура

```text
infrastructure/
├── compose/
│   ├── docker-compose-app.yml
│   ├── docker-compose-monitoring.yml
│   └── docker-compose-full.yml
├── kafka/
│   └── docker-compose.yml
├── redis/
│   └── docker-compose.yml
└── keycloak/
	└── docker-compose.yml
```

## Отдельные инфраструктурные compose

### `infrastructure/kafka/docker-compose.yml`

- Можно поднять отдельно.
- Используется всеми сервисами, которым нужен брокер событий.

```
cd infrastructure/kafka
docker compose up -d
```
### `infrastructure/redis/docker-compose.yml`

Используется, например:

- `order-service` - кэш заказов.
- `pet-service` - read cache.

### `infrastructure/keycloak/docker-compose.yml`

- Отдельный lifecycle.
- Можно менять realm без перезапуска бизнес-сервисов.

## Агрегирующие compose-файлы

### `infrastructure/compose/docker-compose-app.yml`

Только бизнес-сервисы:

- Нет Kafka / Redis / Keycloak.
- Подходит для локальной разработки сервисной логики.

### `infrastructure/compose/docker-compose-monitoring.yml`

Поднимается по желанию для мониторинга и логирования:

- Prometheus + Grafana.
- ELK Stack (Elasticsearch, Logstash, Kibana).

### `infrastructure/compose/docker-compose-full.yml`

Запускает весь PET-проект:

- Бизнес-сервисы.
- Kafka, Redis, Keycloak.
- Monitoring stack.

Подходит:

- Для демо.
- Для быстрого старта.
- Не production.

## Quick Start

```bash
cd infrastructure/compose
docker compose -f docker-compose-full.yml up
```

# Как это используется на практике
## Локальная разработка
```
docker compose -f infrastructure/kafka/docker-compose.yml up -d
docker compose -f infrastructure/redis/docker-compose.yml up -d
./mvn spring-boot:run
```
## PET / DEMO
```
docker compose -f infrastructure/compose/docker-compose-full.yml up
```
------------------------------------
### `infrastructure/keycloak/realm\-export\.json` 
is usually used to preconfigure Keycloak.

Typical uses:
- define a realm - create clients for the Spring Boot app - add roles and groups - configure users - set redirect URIs, scopes, and auth settings

Why it is used:
- keeps Keycloak setup versioned in Git - makes local/dev environments repeatable - avoids manual setup in the Keycloak UI - helps CI/test environments start with the same security config

Commonly, Keycloak imports this file at startup to recreate the realm automatically.

This is a minimal example with:
- one realm
- one client for a Spring Boot app
- two roles
- two users
-----------------------------------------
### The `infrastructure/kafka/topics.sh` file is typically used to:
1. Create Kafka topics - Define topics with specific configurations (partitions, replication factor, retention policies)
2. Manage topic lifecycle - Create, delete, or modify topics as needed
3. Initialize the environment - Set up all required topics when the Kafka cluster starts
4. Document topic schema - Serve as a reference for what topics exist and their settings
5. Automate setup - Allow developers to quickly replicate the Kafka infrastructure setup locally or in CI/CD pipelines

In a Spring Boot project with Maven and Kafka, this script would typically contain kafka-topics.sh commands to provision topics that your application subscribes to or publishes to. For example:
`````
#!/bin/bash
kafka-topics.sh --create --topic my-topic --partitions 3 --replication-factor 1
kafka-topics.sh --create --topic another-topic --partitions 1 --replication-factor 1
`````
This ensures that when developers start the Kafka cluster, they can run this script to have all necessary topics ready for the application to function correctly.  

-----------------------------------------