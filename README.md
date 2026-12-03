# ecommerce-kafka
система обработки заказов интернет-магазина на микросервисной архитектуре с Apache Kafka в качестве транспорта событий.

## Архитектура

```
                         ┌─────────────────┐
   POST /create ────────▶│  order-service  │──── new_orders ─────────┐
   GET  /{id}  ◀────────│   (REST API)    │                          │
                         └────────┬────────┘                          ▼
                                  │          ┌─────────────────────┐
                                  │          │  payment-service    │
                                  │          │  (обработка оплаты) │
                                  │          └──────────┬──────────┘
                       payed_orders│ ◀──────────────────┘
                                  ▼            │
                         ┌─────────────────┐   │
                         │ shipping-service│◀──┘
                         │  (упаковка и    │
                         │   отправка)     │
                         └────────┬────────┘
                                  │ sent_orders
                                  ▼
                         ┌─────────────────────┐
                         │ notification-service│
                         │  (уведомления)      │
                         └─────────────────────┘
```

Поток событий: заказ создаётся через REST API и публикуется в `new_orders` → payment обрабатывает оплату и публикует в `payed_orders` → shipping отгружает и публикует в `sent_orders` → notification отправляет уведомление. Параллельно order-service слушает `payed_orders` и `sent_orders` и актуализирует статусы заказов.

## Состав

| Модуль                 | Назначение                                                                             |
|------------------------|----------------------------------------------------------------------------------------|
| `common`               | Общие события (`OrderEvent`, `OrderStatus`)                                            |
| `order-service`        | REST API, хранение заказов, state machine статусов, публикация `new_orders`            |
| `payment-service`      | Валидация суммы, обработка оплаты, публикация `payed_orders`                           |
| `shipping-service`     | Отгрузка оплаченных заказов, публикация `sent_orders`                                  |
| `notification-service` | Потребление `sent_orders`, уведомления                                                 |

## Топики

| Топик          | Кто пишет                   | Кто читает          |
|----------------|-----------------------------|---------------------|
| `new_orders`   | order                       | payment             |
| `payed_orders` | payment                     | shipping, order     |
| `sent_orders`  | shipping                    | notification, order |
| `*.DLT`        | recoverer'ы эррор-хендлеров | разбор вручную      |

Топики объявляет тот сервис, который в них **пишет** (`NewTopic`-бины через `KafkaAdmin`, идемпотентно). Автосоздание выключено: и на брокере (`KAFKA_AUTO_CREATE_TOPICS_ENABLE: false`), и на стороне consumer'ов (`allow-auto-create-topics: false`).

## Технологии

- Java 21, Spring Boot 3.x, Spring Kafka
- Apache Kafka в режиме KRaft: кластер из 3 брокеров (docker-compose)
- kafka-ui для наглядности
- Lombok, `@ConfigurationProperties` records

## Запуск

```bash
docker compose up -d        # поднять Kafka (kafka-1..3) и kafka-ui
mvn spring-boot:run -pl order-service
mvn spring-boot:run -pl payment-service
mvn spring-boot:run -pl shipping-service
mvn spring-boot:run -pl notification-service
```

kafka-ui: `http://localhost:8082` (см. docker-compose).

## API order-service

```bash
# создать заказ
curl -X POST http://localhost:8081/api/v1/orders/create \
  -H "Content-Type: application/json" \
  -d '{"customerId": 42, "amount": 199.90}'

# получить заказ по id (статус виден по мере прохождения цепочки)
curl http://localhost:8081/api/v1/orders/{orderId}
```

## Конфигурация

Через переменные окружения (значения по умолчанию — в `application.yml` каждого сервиса):

| Переменная                  | Назначение                                                 |
|-----------------------------|------------------------------------------------------------|
| `KAFKA_PARTITIONS`          | число партиций топиков (параметризация из задания)         |
| `KAFKA_REPLICAS`            | replication factor                                         |
| `KAFKA_CONCURRENCY`         | число потоков listener'а (параллельная обработка партиций) |
| `KAFKA_MIN_INSYNC_REPLICAS` | минимальный ISR для записи                                 |

## Гарантии надёжности

**Producer:** `acks=all` + `min.insync.replicas=2` (кластер 3 брокера), idempotent producer (`enable.idempotence=true`) — дедупликация на уровне брокера при ретраях продюсера, `linger.ms=10` + батч 32К + lz4 для throughput.

**Consumer:** `enable-auto-commit: false` + `ack-mode: record` — offset коммитится только после успешной обработки. Listener'ы payment и shipping возвращают `CompletableFuture` (spring-kafka 3.2+): контейнер дождётся подтверждения брокера о публикации *до* коммита offset — fire-and-forget исключён.

**Обработка ошибок:** `DefaultErrorHandler` с `FixedBackOff(1s, 3)` и `DeadLetterPublishingRecoverer` — после исчерпания ретраев сообщение уходит в `<topic>.DLT` с сохранением партиции и оригинальных заголовков. Невосстановимые ошибки (некорректная сумма, мусорные данные) идут в DLT сразу, без ретраев.

**createOrder:** блокирующий `send().get(timeout)` — `201 CREATED` возвращается только после подтверждения брокера (`acks=all`). При сбое публикации — `503 SERVICE_UNAVAILABLE`, заказ в хранилище не попадает.

**Идемпотентность консюмеров:** дубликаты событий (ределивери после рестарта/ребаланса) безопасны: order-service держит явную таблицу допустимых переходов статусов (`ALLOWED_TRANSITIONS`), устаревшие и повторные статусы отбрасываются. Полная идемпотентность payment (dedup по `orderId`) требует durable-состояния — сознательно не реализована в рамках задачи (см. Ограничения).

**State machine статусов:** `CREATED → PAID → SHIPPED → COMPLETED`, отмена возможна из `CREATED` и `PAID`. Терминальные состояния (`COMPLETED`, `CANCELLED`) событий не принимают.

## Параллельность

- Топики делятся на `KAFKA_PARTITIONS` партиций.
- Ключ сообщения — `orderId`: равномерное распределение по партициям (murmur2) и гарантия порядка внутри одного заказа.
- `listener.concurrency` поднимает N consumer-потоков; Kafka раздаёт партиции между ними. Полезный параллелизм ограничен числом партиций, поэтому конфигурация рассчитана на `concurrency == partitions`.

## Ограничения (осознанные trade-off)

- **Хранилище заказов in-memory** (`ConcurrentHashMap`): данные теряются при рестарте. Прод-решение — БД + outbox pattern (Kafka не может участвовать в транзакции с БД, событие пишется в outbox-таблицу атомарно с заказом и публикуется релеем).
- **Ambiguous timeout:** при истечении `get(timeout)` в createOrder запись может всё же доставиться позже (у продюсера остаётся `delivery.timeout.ms` = 35с). Повторный запрос клиента создаст дубль, т.к. `orderId` генерируется сервером. Решение — генерация `orderId` на клиенте или заголовок `Idempotency-Key`.
- **notification-service:** после исчерпания ретраев уведомление теряется (логируется как error) — уведомления считаются некритичными событиями; блокировать партицию из-за них нецелесообразно.
- **Логи** пишутся в stdout каждого сервиса, агрегация не настроена (Loki/ELK — вне scope задачи).
- Дедупликация платежей через processed_events в БД
