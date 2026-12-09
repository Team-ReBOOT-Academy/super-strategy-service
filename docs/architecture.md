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

Сервис проектируется по принципам **DDD**, **Clean Architecture** (слои **`adapter` → `app` → `core`**) и **SOLID**:
- Ограниченные контексты (Bounded Contexts): уже реализованы `health`, `registration`, `market`, `shared`; на этапах 3–4 добавляется `recommendation` / `strategy`.
- Ядро (`core`) не зависит от Spring, Kafka, Jackson и PostgreSQL.
- Слой сценариев (`app`) работает с внешним миром и хранилищем **только через узкие интерфейсы портов (`Storage Ports` и порты брокера)**. Благодаря этому на этапах 1–4 используются `InMemory`-адаптеры, а на этапе 5 подключается адаптер **PostgreSQL + Flyway** без изменения бизнес-логики.

```mermaid
flowchart TB
    subgraph External["Внешние системы и инфраструктура"]
        Kafka["Брокер Kafka (omsu.7bits.it:9094)"]
        PG["PostgreSQL в Docker Compose (порт 5433, миграции Flyway)"]
        Client["Клиент диагностики (разработчик / преподаватель)"]
    end

    subgraph Service["super-strategy-service (Spring Boot, Java 27)"]
        subgraph Adapter["Слой adapter (HTTP, Kafka, сменяемые адаптеры хранения)"]
            HealthCtrl["HealthController & HealthChecks (GET /health)"]
            KafkaReg["KafkaRegistration & Heartbeat Adapter"]
            KafkaMarket["KafkaMarket & Recommendation Adapter"]
            InMemAdapter["InMemory Storage Adapter (этапы 1–4)"]
            PgAdapter["PostgreSQL + Flyway Adapter (этап 5)"]
        end

        subgraph App["Слой app (сценарии и порты хранения)"]
            HealthSvc["HealthCheckService"]
            RegSvc["RegistrationService"]
            CandleSvc["CandleProcessingService"]
            RecoverySvc["StateRecoveryService"]
            StoragePorts["Storage Ports (CandleStore, StrategyStateStore, ProcessedEventStore)"]
        end

        subgraph Core["Слой core (чистая доменная логика)"]
            Domain["Доменные модели (Candle, Recommendation, Position)"]
            StrategyEngine["Strategy Engine (EMA 9/21 + прогрев HOLD)"]
            SessionPolicy["SessionPhase Policy (торговые даты и FLATTEN)"]
        end
    end

    Client -->|"GET /health"| HealthCtrl
    HealthCtrl --> HealthSvc
    HealthCtrl -.->|"Проверка соединения (когда подключена БД)"| PgAdapter
    HealthCtrl -.->|"Проверка метаданных (когда подключена Kafka)"| KafkaMarket

    Kafka -->|"account.registration.result"| KafkaReg
    KafkaReg -->|"account.registration.request, heartbeat"| Kafka
    KafkaReg --> RegSvc

    Kafka -->|"CANDLE_TOPIC, strategy.recommendation.result"| KafkaMarket
    KafkaMarket -->|"strategy.recommendation.created"| Kafka
    KafkaMarket --> CandleSvc

    CandleSvc --> Domain
    CandleSvc --> StrategyEngine
    CandleSvc --> SessionPolicy
    CandleSvc --> StoragePorts

    RecoverySvc --> StoragePorts
    RecoverySvc --> StrategyEngine

    InMemAdapter -.->|"Реализует"| StoragePorts
    PgAdapter -.->|"Реализует (с этапа 5)"| StoragePorts
    PgAdapter -->|"SQL / JDBC"| PG
```

### Ответственность компонентов

| Слой | Компонент | Зона ответственности |
| --- | --- | --- |
| `adapter` | `HealthController & HealthChecks` | Отдаёт `GET /health` в едином JSON-формате; проверяет подключённые компоненты (БД, Kafka) без утечки секретов |
| `adapter` | `KafkaRegistration & Heartbeat Adapter` | Отправляет `account.registration.request`, слушает `account.registration.result`, публикует `account.service.heartbeat` раз в ~5 секунд |
| `adapter` | `KafkaMarket & Recommendation Adapter` | Читает `CANDLE_TOPIC` и `strategy.recommendation.result`, валидирует общую обёртку, публикует `strategy.recommendation.created`, вручную подтверждает оффсеты |
| `adapter` | `InMemory Storage Adapter` | Лёгкая реализация портов хранения в памяти для этапов до подключения PostgreSQL (Задание 1–4) |
| `adapter` | `PostgreSQL + Flyway Adapter` | Единственная реляционная БД проекта (Задание 5): миграции Flyway, уникальность `sourceEventId`, транзакционное сохранение свечей, рекомендаций и состояния |
| `app` | `HealthCheckService` | Агрегирует статусы зарегистрированных компонентов (`UP`, `DOWN`, `UNKNOWN`) в общий статус сервиса (`UP` или `DEGRADED`) |
| `app` | `RegistrationService` | Управляет жизненным циклом регистрации (`REGISTERED` / `REJECTED`), блокирует публикацию рекомендаций при отказе |
| `app` | `CandleProcessingService` | Оркестрирует приём свечи, проверку идемпотентности, расчёт стратегии и формирование ответа через порты хранения |
| `app` | `StateRecoveryService` | Восстанавливает окно последних свечей, состояние индикаторов/позиций и последний `sequenceNumber` через порты хранения при запуске |
| `app` | `Storage Ports` | Интерфейсы сохранения свечей, рекомендаций, обработанных `sourceEventId` и состояния стратегии; изолируют `app` и `core` от конкретной СУБД |
| `core` | `Domain Models` | Неизменяемые модели свечи, инструмента, рекомендации, состояния регистрации и позиции с ценами в `BigDecimal` |
| `core` | `Strategy Engine (EMA 9/21)` | Хранение окна по `runId + instrument`, режим прогрева `HOLD`, расчёт `EMA(9)/EMA(21)`, `confidence` и `reason` |
| `core` | `SessionPhase Policy` | Учёт `tradingDate` и `sessionPhase`: запрет открытий в `FLATTEN` / `OUTSIDE_MAIN_SESSION` и явное закрытие позиции (`CLOSE`) |

---

## 3. Основные потоки данных

В системе выделяются три сквозных потока данных:
1. **Регистрация и подтверждение активности:** отправка `account.registration.request`, приём `account.registration.result`, периодический `account.service.heartbeat` и проверка доступности по `GET /health`.
2. **Обработка свечи и публикация рекомендации:** чтение `market.candle.closed`, проверка структуры и уникальности `sourceEventId`, расчёт сигнала стратегией с учётом фазы сессии, сохранение состояния, публикация `strategy.recommendation.created` и ручное подтверждение оффсета Kafka.
3. **Учёт фактического исполнения и восстановление:** чтение `strategy.recommendation.result` для обновления известной позиции инструмента и восстановление контекста при перезапуске сервиса.

Детальное пошаговое взаимодействие всех участников со всеми альтернативными ветками и обработкой ошибок показано на **единой диаграмме последовательностей** в документе [Сценарии использования, требования и риски](use-cases-and-requirements.md#единая-диаграмма-последовательностей-с-альтернативами).
