# Архитектура сервиса `super-strategy-service`

Документ фиксирует контекст работы сервиса, внутреннюю крупноузловую структуру и разделение зон ответственности в соответствии с [проектным описанием](project-description.md). Все схемы написаны на Mermaid и отображаются прямо на GitHub без дополнительных программ.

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

Сервис организован по **Domain-Driven Design (DDD)** — на верхнем уровне выделены **ограниченные контексты (Bounded Contexts)** и общий минимальный **Shared Kernel**, а внутри каждого контекста соблюдается **гексагональная (ядерная) архитектура** (`domain` ← `port` ← `application` ← `adapter` ← `config`):

- **`shared` (Shared Kernel и общая инфраструктура):**
  - `domain` (`ServiceIdentity`, `RuntimeActivityCounters`), `port/out` (`TransactionRunner`), общие компоненты Kafka (`EventEnvelope`, свойства подключения и топиков, `@ConditionalOnKafkaEnabled`), `SpringTransactionRunner` и базовая Spring-конфигурация (`DotEnvEnvironmentPostProcessor`, `KafkaClientConfig`, `SharedPersistenceConfig`, `SharedRuntimeConfig`).
  - Не зависит ни от одного из бизнес-контекстов (`registration`, `trading`, `health`).
- **`registration` (Контекст регистрации и `heartbeat`):**
  - `domain/model` — агрегат `RegistrationSession` и объекты-значения (`RegistrationStatus`, `RegistrationOutcome`, `RegistrationRequestCommand`, `HeartbeatSnapshot`).
  - `port/in` & `port/out` — контракты регистрации и публикации `heartbeat`.
  - `application` — `ManageRegistrationService` и `SendHeartbeatService`.
  - `adapter` & `config` — `RegistrationResultKafkaListener`, `RegistrationAndHeartbeatScheduler`, `KafkaRegistrationPublisher`, `KafkaHeartbeatPublisher`, `RegistrationListenerReadiness`, `RegistrationConfig`.
  - Не зависит от `trading` и `health`.
- **`trading` (Контекст рыночных свечей, стратегий, рекомендаций и позиций):**
  - `domain/model` — сущности и объекты-значения (`MarketCandle`, `Instrument`, `CandleStreamKey`, `TradingSessionPhase`, `TradeRecommendation` с фабрикой `forCandle`, `StreamIndicatorState`, `PositionSnapshot`, `ExecutionResultOutcome`, `StrategyType`, `ActiveStrategyStatus`), `domain/policy` (`TradingStrategy`, `EmaCrossoverEngine`, `EmaCalculator`, `EmaStrategyParameters`, `HoldTradingStrategy`, `AlternatingTestTradingStrategy`), `domain/exception` (`DuplicateCandleEventException`).
  - `port/in` & `port/out` — сценарии приёма/обработки свечей, восстановления состояния, управления стратегией, обработки `execution.result` и порты хранения (`StrategyStateStore`, `PositionStore`, `RecommendationPersistencePort`, `ProcessedExecutionResultStore`, `PublishEligibilityPort`, `RecommendationEventPublisher`).
  - `application` — `ReceiveMarketCandleService`, `ProcessCandleRecommendationService`, `HandleExecutionResultService`, `RestoreStrategyStateService`, `EmaCrossoverTradingStrategy`, `SwitchableTradingStrategy`.
  - `adapter` & `config` — `CandleKafkaListener`, `RecommendationResultKafkaListener`, `StrategyController` (`GET/PUT /api/strategy`), `StateRecoveryStartupRunner`, `KafkaRecommendationPublisher`, `PostgreSQL + Flyway + JPA` (`entity`, `repository`, `Jpa*Store`) и Spring-конфигурация (`TradingConfig`, `TradingKafkaConfig`, `TradingPersistenceConfig`, `StrategyProperties`).
  - Единственная точка связи с `registration` — адаптерный мост `PublishEligibilityPort` внутри `TradingKafkaConfig` (Context Map / ACL). Домен, порты, сценарии и адаптеры `trading` напрямую `registration` не импортируют.
- **`health` (Контекст диагностики доступности):**
  - `domain/model` (`ServiceHealth`, `ServiceComponentHealth`, статусы), `port` (`CheckHealthUseCase`, `HealthIndicatorPort`), `application` (`CheckComponentHealthService`), `adapter` (`HealthController`, `HealthResponseDto`, `KafkaHealthComponent`, `DatabaseHealthComponent`) и `HealthConfig`.
  - Полностью изолирован от `registration` и `trading`.
- **Автоматическая проверка архитектуры:** тест [`DddArchitectureTest`](../src/test/java/ru/ssp55/superstrategyservice/architecture/DddArchitectureTest.java) проверяет как границы ограниченных контекстов, так и гексагональные слои и отсутствие фреймворков в `domain`, `port` и `application`, а тестовые `InMemory`-заглушки вынесены в `src/test/java/.../support/`.

```mermaid
flowchart TB
    subgraph External["Внешние системы и инфраструктура"]
        Kafka["Брокер Kafka (omsu.7bits.it:9094)"]
        PG["PostgreSQL в Docker Compose (порт 5433, миграции Flyway)"]
        Client["HTTP-клиент (мониторинг и управление)"]
    end

    subgraph Service["super-strategy-service (DDD Bounded Contexts, Java 27)"]
        subgraph Shared["shared (Shared Kernel & Common Infra)"]
            SharedCore["domain: ServiceIdentity, RuntimeActivityCounters; port/out: TransactionRunner"]
            SharedInfra["adapter/config: EventEnvelope, Kafka properties, SpringTransactionRunner, DotEnv"]
        end

        subgraph HealthBC["Bounded Context: health"]
            HealthIn["adapter/in/web: HealthController (GET /health)"]
            HealthApp["port -> application -> domain: CheckComponentHealthService"]
            HealthOut["adapter/out: DatabaseHealthComponent, KafkaHealthComponent"]
        end

        subgraph RegBC["Bounded Context: registration"]
            RegIn["adapter/in: RegistrationResultKafkaListener, RegistrationAndHeartbeatScheduler"]
            RegApp["port -> application -> domain: ManageRegistrationService, SendHeartbeatService, RegistrationSession"]
            RegOut["adapter/out: KafkaRegistrationPublisher, KafkaHeartbeatPublisher"]
        end

        subgraph TradingBC["Bounded Context: trading"]
            TradingIn["adapter/in: CandleKafkaListener, RecommendationResultKafkaListener, StrategyController, StateRecoveryStartupRunner"]
            TradingApp["port -> application: ProcessCandleRecommendationService, HandleExecutionResultService, RestoreStrategyStateService, SwitchableTradingStrategy"]
            TradingDomain["domain (model, policy, exception): MarketCandle, TradeRecommendation, PositionSnapshot, EmaCrossoverEngine, AlternatingStrategy"]
            TradingOut["adapter/out: KafkaRecommendationPublisher, JPA + PostgreSQL Stores"]
            TradingBridge["config (Context Map Bridge): PublishEligibilityPort"]
        end
    end

    Client -->|"GET /health"| HealthIn
    Client -->|"GET/PUT /api/strategy"| TradingIn

    Kafka -->|"account.registration.result"| RegIn
    RegOut -->|"account.registration.request, account.service.heartbeat"| Kafka

    Kafka -->|"market.candle.*, strategy.recommendation.result"| TradingIn
    TradingOut -->|"strategy.recommendation.created"| Kafka
    TradingOut -->|"SQL / JDBC"| PG
    HealthOut -->|"SQL / Metadata check"| PG
    HealthOut -->|"Metadata check"| Kafka

    HealthIn --> HealthApp
    HealthOut -.->|"Реализует HealthIndicatorPort"| HealthApp

    RegIn --> RegApp
    RegOut -.->|"Реализует Registration/Heartbeat порты"| RegApp
    RegApp --> SharedCore

    TradingIn --> TradingApp
    TradingApp --> TradingDomain
    TradingApp --> SharedCore
    TradingOut -.->|"Реализует Store/Publisher порты"| TradingApp
    TradingBridge -.->|"Адаптирует ManageRegistrationUseCase"| RegApp
    TradingApp --> TradingBridge
```

### Ответственность контекстов и слоёв

| Контекст | Ключевые пакеты | Зона ответственности |
| --- | --- | --- |
| `shared` | `domain`, `port/out`, `adapter`, `config` | Минимальный Shared Kernel (`ServiceIdentity`, `RuntimeActivityCounters`, `TransactionRunner`), общая обёртка `EventEnvelope`, настройки Kafka, `.env` и транзакционный раннер |
| `health` | `domain/model`, `port`, `application`, `adapter`, `config` | Независимая диагностика `GET /health` (`database`, `messageBroker`) и агрегация общего статуса (`UP` / `DEGRADED`) без утечки секретов |
| `registration` | `domain/model`, `port`, `application`, `adapter`, `config` | Агрегат `RegistrationSession` (`PENDING -> REGISTERED / REJECTED`), периодические попытки регистрации, `heartbeat` и синхронизация листенера (`RegistrationListenerReadiness`) |
| `trading` | `domain/{model,policy,exception}`, `port`, `application`, `adapter`, `config` | Приём и валидация свечей, идемпотентность по `sourceEventId`, стратегии (`EMA Crossover 9/21`, `HOLD`, `ALTERNATING`), фазы сессии (`FLATTEN` → `CLOSE`), учёт `EXECUTED` позиций, сохранение и восстановление из PostgreSQL |

---

## 3. Основные потоки данных

В системе выделяются три сквозных потока данных:
1. **Регистрация и подтверждение активности:** отправка `account.registration.request`, приём `account.registration.result`, периодический `account.service.heartbeat` и проверка доступности по `GET /health`.
2. **Обработка свечи и публикация рекомендации:** чтение `market.candle.closed`, проверка структуры и уникальности `sourceEventId`, расчёт сигнала стратегией с учётом фазы сессии, сохранение состояния, публикация `strategy.recommendation.created` и ручное подтверждение оффсета Kafka.
3. **Учёт фактического исполнения и восстановление:** чтение `strategy.recommendation.result` для обновления известной позиции инструмента и восстановление контекста при перезапуске сервиса.

Детальное пошаговое взаимодействие всех участников со всеми альтернативными ветками и обработкой ошибок показано на **единой диаграмме последовательностей** в документе [Сценарии использования, требования и риски](use-cases-and-requirements.md#единая-диаграмма-последовательностей-с-альтернативами).
