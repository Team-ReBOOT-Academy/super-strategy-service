# Шпаргалка по локальному запуску, Git, Docker и PostgreSQL

Это практическая памятка для повседневной работы над проектом `super-strategy-service`. Она объясняет простыми словами, как устроен рабочий процесс и какие команды нужны на каждом этапе.

---

## 1. Наш рабочий цикл (Git + GitHub Issues)

Чтобы код всегда оставался понятным, каждая задача делается в своём цикле:

1. Выбираем очередную задачу в **GitHub Project** (раздел Issues).
2. Создаём отдельную ветку от `master`:
   ```bash
   git checkout master
   git pull origin master
   git checkout -b feat/issue-3-kafka-config
   ```
3. Пишем код и тесты, проверяем сборку командой `./gradlew test`.
4. Делаем осмысленный коммит (никогда не добавляя `.env`!):
   ```bash
   git status
   git add <нужные файлы>
   git commit -m "feat: настроить подключение к Kafka (#3)"
   ```
5. Пушим ветку и закрываем Issue (или через Pull Request с текстом `Closes #3` в описании).

> **Важно про `.env`:** файл `.env` содержит реальные ключи от платформы и Kafka. Он уже прописан в `.gitignore`, поэтому Git его игнорирует. Никогда не используйте `git add -f .env` и не копируйте значения из `.env` в код или документацию.

---

## 2. Запуск сервиса без IDE

### Вариант А: напрямую через Gradle (с автозагрузкой `.env`)

Локальный `.env` загружается автоматически в кодировке `UTF-8` через `DotEnvEnvironmentPostProcessor` (дополнительный `source .env` в bash не нужен, при запуске из IntelliJ IDEA файл тоже подхватится сам; при этом переменные ОС или Docker всегда главнее `.env`):

```bash
./gradlew bootRun
```

Проверка сборки и всех тестов одной командой:
```bash
./gradlew test
```

### Вариант Б: проверка `GET /health`

В другом окне терминала:
```bash
curl -i http://localhost:8080/health
```

Ожидаемый ответ: статус `200 OK` и JSON с полями `status`, `service`, `version`, `components` (при настроенной Kafka появится `messageBroker`).

> **Частые подсказки при локальной диагностике:**
> - **VPN и брокер Kafka:** при включённом VPN подключение к `omsu.7bits.it:9094` может блокироваться, из-за чего `messageBroker` покажет `DOWN` (`status: DEGRADED`). Для работы с платформой VPN нужно выключить.
> - **Свечи не появляются в логах после `Registration confirmed`:** проверь во вкладке *Replay* платформы *Trading Replay*, запущен ли сейчас активный прогон и совпадает ли тема запуска с `CANDLE_TOPIC` в `.env`.

---

## 3. Простыми словами о Docker и Docker Compose

- **Образ (`image`)** — это «чертёж» или готовая коробка с программой и нужной ей Java (собирается из `Dockerfile`).
- **Контейнер (`container`)** — это уже запущенный экземпляр из образа. Контейнер можно остановить и удалить, не удаляя сам образ.
- **Том (`volume`)** — специальная папка на диске, в которой база данных хранит таблицы так, чтобы они **не пропали** при перезапуске контейнера.
- **Проброс портов (`5433:5432`)** — запись означает: *«внутри контейнера PostgreSQL работает на своём обычном порту 5432, но снаружи на твоём компьютере она доступна на порту 5433»*.

### Почему порт `5433`, а не `5432`?

На вашем компьютере уже запущена системная PostgreSQL для другой дисциплины — она занимает порт `5432`.  
Запуск учебной базы в Docker с пробросом `5433:5432` гарантирует **100% изоляцию**:
- данные другой дисциплины никак не затрагиваются;
- пароли и пользователи не пересекаются;
- базу проекта можно в любой момент очистить командой `docker compose down -v` без риска для других проектов.

### Основные команды Docker (для `Dockerfile` нашего сервиса)

```bash
# 1. Собрать образ сервиса (точка в конце означает текущую папку)
docker build -t super-strategy-service:local .

# 2. Запустить контейнер с переменными из .env
docker run --rm --env-file .env -p 8080:8080 --name super-strategy-service super-strategy-service:local

# 3. Корректно остановить (отправит SIGTERM, сработает graceful shutdown)
docker stop super-strategy-service
```

### Основные команды Docker Compose (появятся на Задании 5)

```bash
# Поднять PostgreSQL в фоне (-d = detached)
docker compose up -d

# Посмотреть, какие контейнеры работают и их статус (healthy / running)
docker compose ps

# Посмотреть логи PostgreSQL в реальном времени (Ctrl+C чтобы выйти из просмотра)
docker compose logs -f postgres

# Остановить контейнер (данные в volume сохранятся!)
docker compose down

# Остановить и ПОЛНОСТЬЮ удалить данные учебной БД (удобно для чистой проверки миграций)
docker compose down -v
```

> Если при запуске `docker ...` появляется ошибка доступа к `/var/run/docker.sock`, проверьте, запущен ли сервис Docker (`systemctl status docker`) и состоит ли пользователь в группе `docker`.

---

## 4. Работа с PostgreSQL через консоль (без страха)

Когда на Задании 5 в `docker-compose.yml` будет запущен контейнер `postgres`, вам даже не нужно подключаться к системной БД — заходите прямо внутрь контейнера командой:

```bash
docker compose exec postgres psql -U strategy -d super_strategy
```

Внутри интерактивной консоли `psql` достаточно знать 5 базовых команд:

| Команда | Что делает |
| --- | --- |
| `\dt` | Показать список всех таблиц в текущей базе |
| `\d <имя_таблицы>` | Показать колонки, типы и ограничения таблицы |
| `SELECT * FROM flyway_schema_history;` | Проверить, какие миграции Flyway уже применились |
| `SELECT count(*) FROM ...;` | Посчитать количество записей в таблице (в конце обязательно `;`) |
| `\q` | Выйти из `psql` обратно в обычный терминал |

---

## 5. Проверка сохранения и восстановления после перезапуска (Задание 5)

1. Поднимите изолированную учебную PostgreSQL на порту `5433`:
   ```bash
   docker compose up -d
   docker compose ps
   ```
2. Запустите сервис — Flyway автоматически создаст все таблицы из `V1__init_schema.sql`:
   ```bash
   ./gradlew bootRun
   ```
3. Проверьте `GET /health` — в ответе должны быть `"database": {"status": "UP"}` и `"messageBroker": {"status": "UP"}`.
4. Во время активного прогона проверьте содержимое таблиц в `psql`:
   ```sql
   SELECT count(*), max(sequence_number) FROM market_candles;
   SELECT signal, count(*), bool_and(published_to_broker) FROM trade_recommendations GROUP BY signal;
   SELECT run_id, ticker, trading_date, last_sequence_number, fast_ema, slow_ema FROM strategy_stream_states;
   SELECT instrument, position_quantity, last_sequence_number FROM portfolio_positions;
   ```
5. Остановите сервис (`Ctrl+C`) и запустите повторно `./gradlew bootRun`:
   - в логах при старте появится строка `"Restored strategy state from persistence"` с восстановленным числом потоков, позиций и `lastProcessedSequenceNumber`;
   - при повторной доставке уже обработанной свечи с тем же `sourceEventId` сервис запишет `"Skipped duplicate market candle event"` и не создаст повторную рекомендацию в `trade_recommendations`.
