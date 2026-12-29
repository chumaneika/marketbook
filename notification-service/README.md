# notification-service

Создаёт личную историю уведомлений, отслеживает подписки на книги и отправляет сообщения по email и в Telegram.

[Проект](../README.md) · [Диаграмма](diagram.puml) · [Контроллеры](src/main/java/org/magasbook/notification/controller/) · [Миграции](src/main/resources/db/migration/) · [OpenAPI](http://localhost:8080/openapi/notification)

## История и подписки

Запросы выполняются с `Authorization: Bearer <token>`. Все пути относятся к текущему пользователю.

| Запрос | Результат |
|---|---|
| `GET /api/v1/notifications?page=0&size=20` | Последние уведомления. Размер страницы от 1 до 100 |
| `GET /api/v1/notifications/subscriptions` | Список UUID книг |
| `PUT /api/v1/notifications/subscriptions/{productId}` | Подписка на следующее поступление. Повтор не создаёт дубликат |
| `DELETE /api/v1/notifications/subscriptions/{productId}` | Отмена подписки |

Подписка одноразовая. Возьмите UUID книги из каталога, поскольку сервис не проверяет наличие книги при подписке. Когда книга поступит, создание уведомления и удаление подписки пройдут в одной транзакции. Для следующего поступления подпишитесь заново.

## Входящие события Kafka

| Отправитель | Топики | Действие |
|---|---|---|
| auth-service | `auth.account.registered` | Приветственное сообщение |
| user-service | `user.contacts.updated` | Обновление контактов по версии снимка |
| order-service | `order.created`, `order.confirmed`, `order.ready-for-pickup`, `order.cancelled`, `order.completed` | Уведомление владельца заказа |
| product-service | `product.back-in-stock` | Уведомление подписчиков |

## Доставка

`NotificationEntity` хранит содержание сообщения. Для каждого доступного контакта создаётся своя `NotificationDeliveryEntity`. Например, у одного уведомления email может иметь статус `SENT`, а Telegram — `PENDING`.

Контакты поступают из [user-service](../user-service/README.md). Если контакты появятся позже, сервис создаст доставки для ожидающих уведомлений за последние сутки. Удаление канала отменяет ожидающие доставки по нему.

`NotificationDeliveryWorker` выбирает готовые доставки, а `NotificationFactory` подбирает стратегию по каналу. После ошибки возможны три повторные попытки. История доступна и при отключённых каналах.

| Канал | Настройки |
|---|---|
| Email | `EMAIL_ENABLED=true`, `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_FROM` |
| Telegram | `TELEGRAM_ENABLED=true`, `TELEGRAM_BOT_TOKEN`. Пользователь должен начать чат с ботом и указать `telegramChatId` в профиле |

Оба канала по умолчанию выключены. При включении начнётся отправка накопленных доставок. См. [настройку почты и Telegram](../README.md#уведомления-по-email-и-в-telegram).

## Запуск и проверка

После [подготовки окружения](../README.md#быстрый-старт) выполните из корня проекта команду сборки или посмотрите логи уже запущенного сервиса.

```sh
mvn -pl notification-service -am verify
docker compose logs --tail=100 notification-service
```

Внутренний порт **8086**, база `notification_db`. Для запуска JAR настройте `DB_URL`, `DB_USER`, `DB_PASSWORD`, `KAFKA_BOOTSTRAP_SERVERS`, `AUTH_INTROSPECTION_SECRET`. Адрес проверки токенов задаёт `AUTH_INTROSPECTION_URI`. [Конфигурация](src/main/resources/application.yml).

В Docker проверяйте готовность командой `docker compose exec notification-service curl -fsS http://localhost:8086/actuator/health/readiness`.
