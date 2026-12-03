# super-strategy-service

Сервис торговой стратегии для учебной платформы *Trading Replay* (`omsu.7bits.it`). В целевом варианте сервис читает минутные свечи из Kafka и публикует торговые рекомендации (`BUY`, `SELL`, `HOLD`). Сейчас реализован запускаемый каркас на Spring Boot, встроенная БД H2, корректное завершение работы и эндпоинт проверки состояния `GET /health`.

- **Автор:** Плоцкий Роман, группа МПБ-401
- **Проектный документ:** [docs/project-description.md](docs/project-description.md)

## Предварительно выбранная стратегия

Планируется сделать переключение стратегий и возможность комбинировать несколько алгоритмов. В качестве базовых выбраны пересечение скользящих средних **EMA(9)/EMA(21)** и пробой **полос Боллинджера (20, 2σ)**; на прогреве и при сбоях данных сервис отвечает `HOLD`. Подробнее — в [проектном документе](docs/project-description.md).

## Требования к окружению

- **Локально:** JDK 27 (Gradle устанавливать не нужно — используется `./gradlew`).
- **В контейнере:** Docker.

Переменные окружения с дефолтными значениями вынесены в [`.env.example`](.env.example). Секреты в репозитории не хранятся (`.env` добавлен в `.gitignore`).

## Сборка и запуск без IDE

### Через Gradle Wrapper

Запуск тестов:
```bash
./gradlew test
```

Запуск приложения:
```bash
./gradlew bootRun
```

Сборка JAR и запуск:
```bash
./gradlew bootJar
java -jar build/libs/super-strategy-service-0.0.1-SNAPSHOT.jar
```

Переопределить порт можно через переменную окружения:
```bash
SERVER_PORT=8081 java -jar build/libs/super-strategy-service-0.0.1-SNAPSHOT.jar
```

### Через Docker

```bash
docker build -t super-strategy-service:local .
docker run --rm -p 8080:8080 --name super-strategy-service super-strategy-service:local
```

Корректная остановка (`SIGTERM`):
```bash
docker stop super-strategy-service
```

## Проверка состояния

Эндпоинт `GET /health` работает без авторизации:

```bash
curl -i http://localhost:8080/health
```

Пример ответа (`HTTP 200`, `Content-Type: application/json`):
```json
{
  "status": "UP",
  "service": "super-strategy-service",
  "version": "1.0.0",
  "components": {
    "database": {
      "status": "UP"
    }
  }
}
```
