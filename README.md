# super-strategy-service

Сервис торговой стратегии для интеграции с учебной платформой алгоритмической торговли **Trading Replay** (`omsu.7bits.it`). Приложение принимает поток 1-минутных свечей по ценным бумагам Мосбиржи и формирует торговые рекомендации (`BUY`, `SELL`, `HOLD`), а на текущем этапе реализует запускаемый серверный каркас, подключение к локальной базе данных H2, корректное завершение работы (Graceful Shutdown) и единый эндпоинт проверки состояния `GET /health`.

* **Автор:** Плоцкий Роман, группа МПБ-401
* **Проектный документ:** [docs/project-description.md](docs/project-description.md)
* **Документация платформы:** [docs/platform/](docs/platform/)

---

## Предварительно выбранная стратегия

В качестве целевой модели выбрана **мультистратегическая архитектура** (подробное описание и границы — в [docs/project-description.md](docs/project-description.md)):

* **EMA Crossover (9/21)** — основная трендовая стратегия, отслеживающая пересечения быстрой и медленной экспоненциальных скользящих средних.
* **Bollinger Bands Breakout** — альтернативная стратегия пробоя каналов волатильности ($2\sigma$).
* **Hold Stub** — безопасный режим ожидания (`HOLD`) на этапе прогрева окна свечей или при деградации входных данных.
* **Переключение и ансамбль** — конфигурация активного алгоритма через переменную окружения `ACTIVE_STRATEGY_TYPE` и возможность комбинировать сигналы по `confidence`.

---

## Требования к окружению

Для сборки и запуска **без среды разработки** требуется одно из двух окружений:

* **Локальная сборка и запуск:** JDK 27 (сборщик Gradle включен в репозиторий через `./gradlew`, отдельная установка Gradle не требуется).
* **Запуск в контейнере:** Docker.

---

## Конфигурация и переменные окружения

Все изменяемые параметры вынесены в переменные окружения и описаны в [`.env.example`](.env.example). Секреты в репозитории не хранятся; файл `.env` добавлен в `.gitignore`.

| Переменная окружения | Значение по умолчанию | Назначение |
| --- | --- | --- |
| `SERVER_PORT` | `8080` | HTTP-порт сервиса |
| `APP_SERVICE_NAME` | `super-strategy-service` | Имя сервиса в ответе `/health` |
| `APP_VERSION` | `1.0.0` | Версия приложения (SemVer) в ответе `/health` |
| `SHUTDOWN_TIMEOUT` | `20s` | Таймаут фазы корректного завершения работы |
| `DB_URL` | `jdbc:h2:mem:superstrategy;DB_CLOSE_DELAY=-1` | JDBC URL базы данных |
| `DB_DRIVER` | `org.h2.Driver` | Класс JDBC-драйвера |
| `DB_USERNAME` | `sa` | Имя пользователя БД |
| `DB_PASSWORD` | *(пусто)* | Пароль пользователя БД |
| `JPA_DDL_AUTO` | `update` | Политика генерации схемы Hibernate |
| `ACTIVE_STRATEGY_TYPE` | `EMA_CROSSOVER` | Предварительно выбранная стратегия по умолчанию |
| `HEALTH_DB_TIMEOUT_SECONDS` | `2` | Таймаут валидации соединения с БД для `/health` |

---

## Сборка и запуск без среды разработки

### 1. Локально через Gradle Wrapper и JDK 27

Запуск тестов:
```bash
./gradlew test
```

Прямой запуск приложения:
```bash
./gradlew bootRun
```

Сборка исполняемого JAR и запуск через `java -jar`:
```bash
./gradlew bootJar
java -jar build/libs/super-strategy-service-0.0.1-SNAPSHOT.jar
```

Переопределение порта или других параметров при запуске:
```bash
SERVER_PORT=8081 java -jar build/libs/super-strategy-service-0.0.1-SNAPSHOT.jar
```

### 2. Через Docker

Сборка образа:
```bash
docker build -t super-strategy-service:local .
```

Запуск контейнера:
```bash
docker run --rm -p 8080:8080 --name super-strategy-service super-strategy-service:local
```

Остановка контейнера с корректным завершением процесса (`SIGTERM`):
```bash
docker stop super-strategy-service
```

---

## Проверка состояния (`GET /health`)

Эндпоинт доступен без авторизации:

```bash
curl -i http://localhost:8080/health
```

Ожидаемый ответ при работающей БД H2 (`HTTP 200`, `Content-Type: application/json`):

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
