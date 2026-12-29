# order-service

Хранит корзину, состав заказов и историю покупателя. Публикует изменения статусов заказов.

[Проект](../README.md) · [Диаграмма](diagram.puml) · [Контроллеры](src/main/java/org/magasbook/order/controller/) · [Миграции](src/main/resources/db/migration/) · [OpenAPI](http://localhost:8080/openapi/order)

## Корзина покупателя

Запросы выполняются с `Authorization: Bearer <token>`. Базовый путь — `/api/v1/orders`. Для добавления книги отправьте `POST /api/v1/orders/cart/items`.

```json
{"productId":"bc7e706b-f73b-4d3e-83d6-e1a08f28caf9","quantity":2}
```

Сервис получает данные книги по HTTP из [product-service](../product-service/README.md). Адрес задаётся в `SERVICES_PRODUCT`. Повторное добавление увеличивает количество и обновляет цену. Поле `id` корзины используйте как `orderId`, поле `id` позиции — как `itemId`.

| Запрос | Назначение |
|---|---|
| `GET /cart`, `GET /get-cart/{userId}` | Текущая корзина или её товары |
| `PUT /cart/{orderId}/items` | Изменить количество по полям `itemId` и `quantity` |
| `DELETE /cart/{orderId}/items/{itemId}`, `PUT /clean-cart/{orderId}` | Удалить позицию или очистить корзину |
| `PUT /{orderId}/checkout` | Оформить непустую корзину |
| `GET /api/v1/orders`, `GET /{orderId}` | История и состав своего заказа |
| `PUT /{orderId}/cancel` | Отменить оформленный заказ до завершения |
| `POST /{orderId}/repeat` | Скопировать позиции завершённого заказа в текущую корзину |

## Обработка заказа

```text
WAITING → PENDING → CONFIRMED → PROCESSING → READY_FOR_PICKUP → COMPLETED
```

После оформления покупатель может отменить незавершённый заказ. В этом случае статус меняется на `CANCELLED`.

Для `ADMIN` и `SENIOR_ADMIN` доступны `GET /admin?status=PENDING` и `GET /admin/{orderId}?userId={userId}`. Дальше вызывайте `PUT /api/v1/orders/admin/{orderId}/{действие}`.

| Действие | Новый статус | Топик Kafka |
|---|---|---|
| `confirm` | `CONFIRMED` | `order.confirmed` |
| `start-processing` | `PROCESSING` | Нет публикации |
| `ready-for-pickup` | `READY_FOR_PICKUP` | `order.ready-for-pickup` |
| `complete` | `COMPLETED` | `order.completed` |

**Резерв меняется отдельным запросом.** Перед подтверждением зарезервируйте книги в каталоге. При выдаче подтвердите резерв, при отмене освободите его. См. [подробную последовательность](../README.md#обработка-заказов-и-резервирование). Старый `PUT /archive-order/{id}` завершает собственную корзину администратора за один шаг.

## События

Оформление создаёт `order.created`, отмена — `order.cancelled`. Все события заказов записываются в `outbox_events`, затем их публикует `OrderEventPublisher`. Уведомления получает [notification-service](../notification-service/README.md), а `order.completed` также получает [review-service](../review-service/README.md) для проверки покупки.

Входящие `product.out-of-stock` и `product.back-in-stock` меняют доступность позиций корзины. Сервис сверяет версии событий для каждой книги.

## Запуск и проверка

После [подготовки окружения](../README.md#быстрый-старт) выполните из корня проекта команду сборки или посмотрите логи уже запущенного сервиса.

```sh
mvn -pl order-service -am verify
docker compose logs --tail=100 order-service
```

Внутренний порт **8082**, база `order_db`. Для запуска JAR настройте `DB_URL`, `DB_USER`, `DB_PASSWORD`, `KAFKA_BOOTSTRAP_SERVERS`, `AUTH_INTROSPECTION_SECRET`. Адрес проверки токенов задаёт `AUTH_INTROSPECTION_URI`. [Конфигурация](src/main/resources/application.yml).

В Docker проверяйте готовность командой `docker compose exec order-service curl -fsS http://localhost:8082/actuator/health/readiness`.
