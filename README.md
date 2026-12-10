# super-strategy-service

Сервис торговой стратегии для учебной платформы *Trading Replay* (`omsu.7bits.it`). В целевом варианте сервис читает закрытые минутные свечи из Kafka, рассчитывает торговые сигналы и публикует рекомендации (`BUY`, `SELL`, `HOLD`), сохраняя состояние в PostgreSQL. Код организован по **DDD** (ограниченные контексты `registration`, `trading`, `health` и `shared` с гексагональными слоями `domain` → `port` → `application` → `adapter` → `config` внутри каждого контекста). Выполнены все Задания 1–5: `GET /health` с проверкой `database` и `messageBroker`, автозагрузка `.env` в UTF-8, подключение к защищённой Kafka (`SASL_SSL` / `SCRAM-SHA-256`), регистрация, `heartbeat`, приём и валидация `market.candle.closed`, стратегия `EMA Crossover (9/21)` с прогревом `HOLD` (и тестовая `ALTERNATING` с горячим переключением), учёт фаз торговой сессии (`MAIN_SESSION`, `FLATTEN` → `CLOSE`), приём `strategy.recommendation.result`, неблокирующая конвейерной публикация в Kafka, изолированная PostgreSQL (Docker Compose, порт `5433`), миграции Flyway, транзакционная идемпотентность по `sourceEventId`, восстановление состояния при старте и автоматическая проверка границ в `DddArchitectureTest`.

- **Автор:** Плоцкий Роман, группа МПБ-401
- **Доска задач (GitHub Project):** [Team ReBOOT Academy / super-strategy-service](https://github.com/orgs/Team-ReBOOT-Academy/projects/3)
- **Проектный документ:** [docs/project-description.md](docs/project-description.md)

## Документация

| Документ | Содержание |
| --- | --- |
| [docs/project-description.md](docs/project-description.md) | Проектное описание: цели, границы, внешние системы, компоненты, роли, инструменты |
| [docs/architecture.md](docs/architecture.md) | Контекстная и крупноузловая компонентная схемы (Mermaid), основные потоки данных |
| [docs/use-cases-and-requirements.md](docs/use-cases-and-requirements.md) | Единая диаграмма последовательностей с альтернативами, единый сценарий использования (`UC-1` с альтернативами `А1`–`А10`), требования (`FR`/`NFR`), риски |
| [docs/strategy.md](docs/strategy.md) | Спецификация стратегии **EMA Crossover (9/21)**, прогрев, фазы сессии и закрытие дня |
| [docs/local-dev-guide.md](docs/local-dev-guide.md) | Шпаргалка по локальному запуску, Git-потоку, Docker, Docker Compose и PostgreSQL |
| [docs/platform/](docs/platform/) | Исходная документация преподавательской платформы *Trading Replay* |

## Выбранная стратегия

В архитектуру заложен единый интерфейс `TradingStrategy`, позволяющий переключать алгоритмы через конфигурацию (`ACTIVE_STRATEGY_TYPE`). В качестве основной стратегии выбрано пересечение скользящих средних **EMA(9) / EMA(21)** с режимом прогрева `HOLD` и обязательным внутридневным закрытием позиций в фазе `FLATTEN` (при сбоях данных сервис также безопасно отвечает `HOLD`). В дальнейшем через тот же интерфейс планируется добавить пробой полос Боллинджера (`20`, `2σ`). Подробнее — в [спецификации стратегии](docs/strategy.md).

## Требования к окружению

- **Локально:** JDK 27 (Gradle устанавливать не нужно — используется `./gradlew`).
- **В контейнере:** Docker и Docker Compose (для изолированной PostgreSQL на порту `5433` и сборки контейнера приложения).

Переменные окружения с несекретными значениями по умолчанию вынесены в [`.env.example`](.env.example). Секреты в репозитории не хранятся (`.env` добавлен в `.gitignore`).

## Сборка и запуск без IDE

### Через Gradle Wrapper

Запуск тестов:
```bash
./gradlew test
```

Запуск приложения (локальный `.env` загружается автоматически в UTF-8 через `DotEnvEnvironmentPostProcessor`, переменные ОС и Docker имеют приоритет):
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

Пример ответа (`HTTP 200`, `Content-Type: application/json`) при подключённых PostgreSQL и Kafka (без настроенной Kafka компонент `messageBroker` не выводится):
```json
{
  "status": "UP",
  "service": "super-strategy-service",
  "version": "1.0.0",
  "components": {
    "database": {
      "status": "UP"
    },
    "messageBroker": {
      "status": "UP"
    }
  }
}
```

### Быстрый запуск PostgreSQL для работы (порт `5433`)

```bash
docker compose up -d
./gradlew bootRun
```
