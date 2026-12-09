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

Сервис спроектирован по принципам **DDD**, **гексагональной (ядерной) архитектуры** (`core` ← `port` ← `application` ← `adapter` ← `config`) и **SOLID**:
- **Слой `core`** (`trading`, `registration`, `health`, `shared`) содержит чистые доменные модели, объекты-значения и доменные политики (`EmaCrossoverEngine`, `SessionPhase`, `AlternatingTestTradingStrategy`, `RegistrationStateMachine`) и **не имеет ни одного импорта** из Spring, Kafka, Jackson, JPA и внешних слоёв.
- **Слой `port`** (`port/in`, `port/out`) содержит только интерфейсы сценариев (`*UseCase`) и внешних контрактов (хранение, брокер, транзакции, проверка здоровья) и зависит исключительно от `core`.
- **Слой `application`** (`trading`, `registration`, `health`) реализует входящие порты (`port/in`), оркестрирует `core` и обращается к внешнему миру только через `port/out`, также не содержа фреймворковых и адаптерных импортов.
- **Слой `adapter`** разделён на входящие драйвящие адаптеры (`adapter/in/{web,kafka,lifecycle}`), исходящие адаптеры (`adapter/out/{kafka,persistence/{entity,repository}}`) и общий транспорт Kafka (`adapter/common/kafka` с `EventEnvelope`, `RegistrationListenerReadiness`, свойствами и условиями подключения). Входящие адаптеры `adapter/in` не зависят напрямую от `adapter/out`. Порты хранения в продакшене реализованы через **PostgreSQL + Flyway + Spring Data JPA**, а тестовые `InMemory`-заглушки вынесены строго в `src/test/java/.../support/`.
- **Слой `config`** выступает единственным **Composition Root** (`SharedRuntimeConfig`, `HealthConfig`, `RegistrationConfig`, `TradingConfig`, `TradingKafkaConfig`, `PersistenceConfig`, `KafkaClientConfig`, `DotEnvEnvironmentPostProcessor`, `PlatformIdentityProperties`, `StrategyProperties`), где Spring собирает бины поверх портов и слоёв.
- Инварианты слоёв и изоляция от фреймворков автоматически проверяются на каждом запуске тестов и в CI тестом `HexagonalArchitectureTest` (`src/test/java/ru/ssp55/superstrategyservice/architecture/HexagonalArchitectureTest.java`).

```mermaid
flowchart TB
    subgraph External["Внешние системы и инфраструктура"]
        Kafka["Брокер Kafka (omsu.7bits.it:9094)"]
        PG["PostgreSQL в Docker Compose (порт 5433, миграции Flyway)"]
        Client["Клиент диагностики и управления (HTTP)"]
    end

    subgraph Service["super-strategy-service (Spring Boot, Java 27)"]
        subgraph Config["Слой config (Composition Root)"]
            Wiring["Spring @Configuration и @ConfigurationProperties"]
        end

        subgraph AdapterIn["Слой adapter/in (входящие адаптеры)"]
            WebIn["Web (HealthController GET /health, StrategyController GET/PUT /api/strategy)"]
            KafkaIn["Kafka Consumers (CandleKafkaListener, RegistrationResult, RecommendationResult)"]
            LifecycleIn["Lifecycle (RegistrationAndHeartbeatScheduler, StateRecoveryStartupRunner)"]
        end

        subgraph PortIn["Слой port/in (входящие порты)"]
            InPorts["UseCase интерфейсы (CheckHealth, ManageActiveStrategy, ManageRegistration, SendHeartbeat, Receive/ProcessMarketCandle, HandleExecutionResult, RestoreStrategyState)"]
        end

        subgraph Application["Слой application (сценарии использования)"]
            HealthApp["CheckComponentHealthService"]
            RegApp["ManageRegistrationService и SendHeartbeatService"]
            TradingApp["ReceiveMarketCandleService, ProcessCandleRecommendationService, HandleExecutionResultService, RestoreStrategyStateService, SwitchableTradingStrategy, EmaCrossoverTradingStrategy"]
        end

        subgraph Core["Слой core (чистое доменное ядро)"]
            DomainCore["Доменные модели и политики (trading, registration, health, shared)"]
        end

        subgraph PortOut["Слой port/out (исходящие порты)"]
            OutPorts["Порты (HealthIndicatorPort, PublishEligibilityPort, *EventPublisher, StrategyStateStore, PositionStore, RecommendationPersistencePort, ProcessedExecutionResultStore, TransactionRunner)"]
        end

        subgraph AdapterOut["Слой adapter/out + adapter/common/kafka"]
            KafkaCommon["adapter/common/kafka (EventEnvelope, RegistrationListenerReadiness, Kafka properties)"]
            KafkaOut["Kafka Producers & Health (KafkaRegistrationPublisher, KafkaHeartbeatPublisher, KafkaRecommendationPublisher, KafkaHealthComponent)"]
            PgOut["PostgreSQL + Flyway + JPA (entity, repository, Jpa*Store, SpringTransactionRunner, DatabaseHealthComponent)"]
        end
    end

    Client -->|"GET /health, GET/PUT /api/strategy"| WebIn
    Kafka -->|"account.registration.result, market.candle.*, strategy.recommendation.result"| KafkaIn

    WebIn --> InPorts
    KafkaIn --> InPorts
    LifecycleIn --> InPorts
    KafkaIn --> KafkaCommon

    InPorts -.->|"Реализуются"| Application
    Application --> Core
    Application --> OutPorts

    KafkaOut -.->|"Реализует"| OutPorts
    PgOut -.->|"Реализует"| OutPorts
    KafkaOut --> KafkaCommon
    KafkaOut -->|"account.registration.request, account.service.heartbeat, strategy.recommendation.created"| Kafka
    PgOut -->|"SQL / JDBC"| PG

    Wiring -.->|"Связывает бины всех слоёв"| AdapterIn
    Wiring -.->|"Связывает бины всех слоёв"| Application
    Wiring -.->|"Связывает бины всех слоёв"| AdapterOut
```

### Ответственность компонентов

| Слой | Компонент | Зона ответственности |
| --- | --- | --- |
| `adapter/in` | `web`, `kafka`, `lifecycle` | Приём HTTP (`HealthController`, `StrategyController`), чтение топиков Kafka (`*KafkaListener`, `MarketCandleMapper`), планировщик регистрации/heartbeat и стартовое восстановление состояния (`StateRecoveryStartupRunner`); ручное подтверждение оффсетов |
| `adapter/common` | `adapter/common/kafka` | Общая транспортная обёртка `EventEnvelope`, синхронизатор готовности `RegistrationListenerReadiness`, условное включение Kafka и типизированные настройки топиков/подключения |
| `adapter/out` | `Kafka*Publisher`, `KafkaHealthComponent`, `persistence` | Публикация событий в Kafka (`KafkaRegistrationPublisher`, `KafkaHeartbeatPublisher`, `KafkaRecommendationPublisher`), `entity`/`repository`/`Jpa*Store`/`SpringTransactionRunner` на PostgreSQL + Flyway, а также `DatabaseHealthComponent` |
| `port/in` | `*UseCase` интерфейсы | Контракты всех пользовательских, событийных и lifecycle-сценариев (`CheckHealthUseCase`, `ManageActiveStrategyUseCase`, `ManageRegistrationUseCase`, `SendHeartbeatUseCase`, `ReceiveMarketCandleUseCase`, `ProcessMarketCandleUseCase`, `HandleExecutionResultUseCase`, `RestoreStrategyStateUseCase`) |
| `port/out` | Порты хранения, брокера и диагностики | Узкие интерфейсы `StrategyStateStore`, `PositionStore`, `RecommendationPersistencePort`, `ProcessedExecutionResultStore`, `TransactionRunner`, `*EventPublisher`, `PublishEligibilityPort`, `HealthIndicatorPort` |
| `application` | `*Service`, `SwitchableTradingStrategy`, `EmaCrossoverTradingStrategy` | Оркестрация сценариев без зависимостей от Spring/Kafka/JPA/Jackson; переключение активной стратегии в runtime и координация расчёта, сохранения и публикации |
| `core` | `trading`, `registration`, `health`, `shared` | Чистые доменные модели с ценами в `BigDecimal`, `EmaCrossoverEngine` (EMA 9/21 и прогрев), `AlternatingTestTradingStrategy`, политика `SessionPhase` (`FLATTEN` → `CLOSE`), `RegistrationStateMachine`, `RuntimeActivityCounters` |
| `config` | Composition Root (`*Config`, `*Properties`, `DotEnvEnvironmentPostProcessor`) | Чтение `.env` и `application.yaml`, конфигурирование бинов Spring и связывание реализаций портов без бизнес-логики |

---

## 3. Основные потоки данных

В системе выделяются три сквозных потока данных:
1. **Регистрация и подтверждение активности:** отправка `account.registration.request`, приём `account.registration.result`, периодический `account.service.heartbeat` и проверка доступности по `GET /health`.
2. **Обработка свечи и публикация рекомендации:** чтение `market.candle.closed`, проверка структуры и уникальности `sourceEventId`, расчёт сигнала стратегией с учётом фазы сессии, сохранение состояния, публикация `strategy.recommendation.created` и ручное подтверждение оффсета Kafka.
3. **Учёт фактического исполнения и восстановление:** чтение `strategy.recommendation.result` для обновления известной позиции инструмента и восстановление контекста при перезапуске сервиса.

Детальное пошаговое взаимодействие всех участников со всеми альтернативными ветками и обработкой ошибок показано на **единой диаграмме последовательностей** в документе [Сценарии использования, требования и риски](use-cases-and-requirements.md#единая-диаграмма-последовательностей-с-альтернативами).
