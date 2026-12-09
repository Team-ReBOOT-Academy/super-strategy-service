# Архитектура сервиса `super-strategy-service`

Документ фиксирует контекст работы сервиса, внутреннюю крупноузловую структуру и основные потоки данных в соответствии с [проектным описанием](project-description.md). Все схемы написаны на Mermaid и отображаются прямо на GitHub без дополнительных программ.

---

## 1. Контекстная схема (Context Diagram)

Схема показывает место `super-strategy-service` в общей экосистеме учебной платформы *Trading Replay*, пользователей и внешние системы с указанием направления и смысла каждого взаимодействия.

```mermaid
flowchart LR
    MarketData["Внешний поставщик рыночных данных (MOEX)"]
    Platform["Преподавательская платформа Trading Replay (omsu.7bits.it)"]
    Kafka["Брокер сообщений Kafka (omsu.7bits.it:9094, SASL_SSL / SCRAM-SHA-256)"]
    Service["Сервис торговой стратегии (super-strategy-service)"]
    Student["Разработчик / наблюдатель (студент)"]
    Teacher["Преподаватель / оператор стенда"]

    MarketData -->|"Закрытые минутные свечи (OHLCV, тикер, лот)"| Platform
    Platform -->|"События свечей, ответы регистрации, результаты исполнения"| Kafka
    Kafka -->|"Потребление: свечи, registration.result, recommendation.result"| Service
    Service -->|"Публикация: registration.request, heartbeat, рекомендации"| Kafka
    Kafka -->|"Передача событий сервиса в платформу"| Platform

    Student -->|"Наблюдение за графиками и портфелем (HTTPS / WebSocket)"| Platform
    Student -->|"Проверка состояния GET /health (HTTP)"| Service
    Teacher -->|"Управление запусками, ключами и портфелями (Web UI)"| Platform
    Teacher -->|"Проверка доступности сервиса GET /health (HTTP)"| Service
```

### Внешние взаимодействия

| Внешняя сущность | Направление | Протокол и аутентификация | Назначение взаимодействия |
| --- | --- | --- | --- |
| Брокер Kafka (`omsu.7bits.it:9094`) | Двустороннее | Kafka TCP, `SASL_SSL` + `SCRAM-SHA-256` (проверка TLS) | Единственный асинхронный транспорт между сервисом и *Trading Replay* |
| Платформа *Trading Replay* | Через Kafka | В JSON передаётся `secretKey` регистрации | Регистрация аккаунта/стратегии, `heartbeat`, получение свечей, отправка рекомендаций и получение результатов сделок |
| Внешний источник котировок | Одностороннее (в платформу) | Управляется платформой | Поставка рыночных свечей по бумагам Мосбиржи; сервис напрямую к бирже не ходит |
| Разработчик и преподаватель | Входящее в сервис / в платформу | `GET /health` без авторизации; Web UI платформы | Диагностика состояния сервиса (`UP` / `DEGRADED`), наблюдение за портфелем и прогонами |

---

## 2. Крупноузловая компонентная схема (Component Diagram)

Сервис построен по трёхслойной архитектуре с жёстким правилом зависимостей: **`adapter` → `app` → `core`**.  
Ядро (`core`) не зависит от Spring, Kafka и JPA — это позволяет тестировать торговый алгоритм и правила сессий чистыми модульными тестами.

```mermaid
flowchart TB
    subgraph External["Внешние системы и инфраструктура"]
        Kafka["Брокер Kafka (omsu.7bits.it:9094)"]
        PG["PostgreSQL в Docker Compose (порт 5433, миграции Flyway)"]
        Client["Клиент диагностики (разработчик / преподаватель)"]
    end

    subgraph Service["super-strategy-service (Spring Boot, Java 27)"]
        subgraph Adapter["Слой adapter (HTTP, Kafka, БД)"]
            HealthCtrl["HealthController & HealthChecks (GET /health)"]
            KafkaReg["KafkaRegistration & Heartbeat Adapter"]
            KafkaMarket["KafkaMarket & Recommendation Adapter"]
            PgRepo["PostgreSQL Repository (JPA / Flyway)"]
        end

        subgraph App["Слой app (сценарии использования)"]
            HealthSvc["HealthCheckService"]
            RegSvc["RegistrationService"]
            CandleSvc["CandleProcessingService"]
            RecoverySvc["StateRecoveryService"]
        end

        subgraph Core["Слой core (чистая доменная логика)"]
            Domain["Доменные модели (Candle, Recommendation, Position)"]
            StrategyEngine["Strategy Engine (EMA 9/21 + прогрев HOLD)"]
            SessionPolicy["SessionPhase Policy (торговые даты и FLATTEN)"]
        end
    end

    Client -->|"GET /health"| HealthCtrl
    HealthCtrl --> HealthSvc
    HealthCtrl -->|"Проверка соединения"| PgRepo
    HealthCtrl -->|"Проверка метаданных"| KafkaMarket

    Kafka -->|"account.registration.result"| KafkaReg
    KafkaReg -->|"account.registration.request, heartbeat"| Kafka
    KafkaReg --> RegSvc

    Kafka -->|"CANDLE_TOPIC, strategy.recommendation.result"| KafkaMarket
    KafkaMarket -->|"strategy.recommendation.created"| Kafka
    KafkaMarket --> CandleSvc

    CandleSvc --> Domain
    CandleSvc --> StrategyEngine
    CandleSvc --> SessionPolicy
    CandleSvc -->|"Транзакция: свеча + состояние + рекомендация"| PgRepo

    RecoverySvc -->|"Загрузка окна свечей и состояния при старте"| PgRepo
    RecoverySvc --> StrategyEngine
    PgRepo -->|"SQL / JDBC"| PG
```

### Ответственность компонентов

| Слой | Компонент | Зона ответственности |
| --- | --- | --- |
| `adapter` | `HealthController & HealthChecks` | Отдаёт `GET /health` в едином JSON-формате; проверяет доступность БД и брокера Kafka без утечки секретов |
| `adapter` | `KafkaRegistration & Heartbeat Adapter` | Отправляет `account.registration.request`, слушает `account.registration.result`, публикует `account.service.heartbeat` раз в ~5 секунд |
| `adapter` | `KafkaMarket & Recommendation Adapter` | Читает `CANDLE_TOPIC` и `strategy.recommendation.result`, валидирует общую обёртку, публикует `strategy.recommendation.created`, вручную подтверждает оффсеты |
| `adapter` | `PostgreSQL Repository (JPA / Flyway)` | Версионируемая схема БД (Flyway), уникальность `sourceEventId`, транзакционное сохранение свечей, рекомендаций и состояния |
| `app` | `HealthCheckService` | Агрегирует статусы компонентов (`UP`, `DOWN`, `UNKNOWN`) в общий статус сервиса (`UP` или `DEGRADED`) |
| `app` | `RegistrationService` | Управляет жизненным циклом регистрации (`REGISTERED` / `REJECTED`), блокирует публикацию рекомендаций при отказе |
| `app` | `CandleProcessingService` | Оркестрирует приём свечи, проверку идемпотентности, расчёт стратегии и формирование ответа в рамках одной транзакции |
| `app` | `StateRecoveryService` | Восстанавливает окно последних свечей, состояние индикаторов/позиций и последний `sequenceNumber` из БД при запуске |
| `core` | `Domain Models` | Неизменяемые модели свечи, инструмента, рекомендации, состояния регистрации и позиции с ценами в `BigDecimal` |
| `core` | `Strategy Engine (EMA 9/21)` | Хранение окна по `runId + instrument`, режим прогрева `HOLD`, расчёт `EMA(9)/EMA(21)`, `confidence` и `reason` |
| `core` | `SessionPhase Policy` | Учёт `tradingDate` и `sessionPhase`: запрет открытий в `FLATTEN` / `OUTSIDE_MAIN_SESSION` и явное закрытие позиции (`CLOSE`) |

---

## 3. Основные потоки данных

Диаграмма последовательности иллюстрирует штатный жизненный цикл работы сервиса: регистрацию на платформе, обработку закрытой свечи, публикацию рекомендации и обновление позиции по фактическому исполнению.

```mermaid
sequenceDiagram
    autonumber
    participant K as Kafka Broker
    participant Reg as Registration Adapter & Service
    participant Mkt as Market Adapter & CandleService
    participant Core as Strategy & SessionPolicy
    participant DB as PostgreSQL

    Note over Reg,K: Старт сервиса (подписка на result активна до запроса)
    Reg->>K: account.registration.request (secretKey, accountId, strategyId)
    K-->>Reg: account.registration.result (status = REGISTERED)
    loop Каждые ~5 секунд
        Reg->>K: account.service.heartbeat (status = UP, counters)
    end

    Note over K,DB: Обработка закрытой свечи
    K-->>Mkt: market.candle.closed (eventId, runId, ticker, sequenceNumber)
    Mkt->>Mkt: Проверка EventEnvelope и обязательных полей
    Mkt->>DB: Проверка уникальности sourceEventId
    Mkt->>Core: Передача свечи в окно (runId + instrument)
    Core-->>Mkt: Сигнал (BUY / SELL / HOLD), confidence, reason, metadata
    Mkt->>DB: Транзакция: сохранить свечу, состояние и рекомендацию
    Mkt->>K: strategy.recommendation.created (sourceEventId, correlationId, causationId)
    Mkt->>K: Ручной commit оффсета Kafka

    Note over K,DB: Фактический результат исполнения
    K-->>Mkt: strategy.recommendation.result (accountExecution, accountPortfolio)
    Mkt->>DB: Обновить известную позицию инструмента (если status = EXECUTED)
```
