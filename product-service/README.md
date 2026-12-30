# product-service

Управляет книгами, категориями, доступными остатками и резервами по заказам.

[Проект](../README.md) · [Диаграмма](diagram.puml) · [Контроллеры](src/main/java/org/magasbook/product/controller/) · [Миграции](src/main/resources/db/migration/) · [OpenAPI](http://localhost:8080/openapi/product)

## Каталог

Базовый путь — `/api/v1/products`. Все запросы требуют `Authorization: Bearer <token>`. Пример поиска по названию или автору с сортировкой по возрастанию цены.

```sh
curl -H "Authorization: Bearer $TOKEN" \
  'http://localhost:8080/api/v1/products?query=tolkien&inStock=true&sort=price,asc&page=0&size=20'
```

Доступны фильтры `query`, `categoryId`, `minPrice`, `maxPrice`, `inStock`. Для сортировки используйте `title`, `author`, `price`, `createdAt` или `quantity`. Нумерация страниц начинается с нуля.

| Запрос | Результат |
|---|---|
| `GET /{id}` | Карточка книги |
| `GET /new`, `GET /popular`, `GET /{id}/similar` | Новинки, популярные или похожие книги |
| `GET /categories`, `GET /categories/{id}` | Категории и отдельная категория |
| `POST /categories` | Создать категорию с полем `title` и необязательным `parentId` |
| `POST /create`, `PUT /update-product` | Создать или обновить книгу |
| `DELETE /delete-product?id={id}&status=DELETED` | Изменить статус книги |

Изменять каталог и управлять резервами могут `ADMIN` и `SENIOR_ADMIN`.

В `PUT /update-product` опустите `quantity` и `expectedQuantity`, если меняете только данные книги. Чтобы изменить доступный остаток, передайте в `expectedQuantity` значение из открытой карточки, а в `quantity` — новое. Если остаток в базе отличается от запрошенного и прежнее значение отсутствует или устарело, сервис вернёт `409` без сохранения изменений. Обновите карточку и проверьте остаток перед повтором.

## Резервирование

После оформления заказа передайте массив позиций в `PUT /api/v1/products/reservations/{orderId}`. Возьмите цену за единицу из поля `price` позиции заказа.

```json
[{"productId":"bc7e706b-f73b-4d3e-83d6-e1a08f28caf9","quantity":2,"unitPrice":750}]
```

Сервис проверяет статус, количество и цену каждой книги. Резерв уменьшает остаток сразу. Повтор того же запроса с теми же позициями не списывает книги второй раз. Изменённый состав для существующего резерва отклоняется.

- При выдаче отправьте `PUT /reservations/{orderId}/confirm`. Остаток сохраняется.
- При ручной или автоматической отмене сервис получает `order.cancelled` и возвращает в продажу книги из активного резерва. Повторная доставка события или ручной `PUT /reservations/{orderId}/release` не увеличит остаток дважды. Подтверждённый резерв остаётся без изменений. Если отмена пришла раньше запроса на резервирование, сервис сохраняет статус `RELEASED` и отклоняет запоздалый запрос.

Статусы заказа меняются отдельно в [order-service](../order-service/README.md).

## События

Триггер записывает изменения наличия в `stock_outbox`. При переходе к нулевому остатку `product.out-of-stock` получает order-service. При возврате в продажу `product.back-in-stock` получают order-service и [notification-service](../notification-service/README.md).

## Запуск и проверка

После [подготовки окружения](../README.md#быстрый-старт) выполните из корня проекта команду сборки или посмотрите логи уже запущенного сервиса.

```sh
mvn -pl product-service -am verify
docker compose logs --tail=100 product-service
```

Внутренний порт **8083**, база `product_db`. Для запуска JAR настройте `DB_URL`, `DB_USER`, `DB_PASSWORD`, `KAFKA_BOOTSTRAP_SERVERS`, `AUTH_INTROSPECTION_SECRET`. Адрес проверки токенов задаёт `AUTH_INTROSPECTION_URI`. [Конфигурация](src/main/resources/application.yml).

В Docker проверяйте готовность командой `docker compose exec product-service curl -fsS http://localhost:8083/actuator/health/readiness`.
