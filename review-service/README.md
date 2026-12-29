# review-service

Хранит отзывы, рассчитывает рейтинг книг и принимает жалобы. Оставить отзыв может покупатель после завершения заказа.

[Проект](../README.md) · [Диаграмма](diagram.puml) · [Контроллеры](src/main/java/org/magasbook/review/controller/) · [Миграции](src/main/resources/db/migration/) · [OpenAPI](http://localhost:8080/openapi/review)

## Проверка покупки

[order-service](../order-service/README.md) публикует `order.completed`. Обработчик сохраняет данные покупки в локальной базе и через `EventInbox` пропускает повторы. Между завершением заказа и обработкой события возможна задержка.

Перед созданием отзыва проверьте `GET /api/v1/review/products/{productId}/purchased`. Если результат равен `false`, создание вернёт `403`. Для проверки самой книги сервис обращается к каталогу через HTTP. Адрес задаёт `SERVICES_PRODUCT`.

## API

Передавайте `Authorization: Bearer <token>`. UUID автора определяется по токену. Пример тела для `POST /api/v1/review/create`.

```json
{
  "productId": "bc7e706b-f73b-4d3e-83d6-e1a08f28caf9",
  "title": "Хорошее издание",
  "description": "Удобный шрифт и подробные комментарии.",
  "rating": 5
}
```

Оценка должна быть от 1 до 5. Повторный отзыв того же автора на книгу возвращает `409`.

| Путь относительно `/api/v1/review` | Назначение |
|---|---|
| `GET /me` | Мои отзывы |
| `GET /products/{productId}?page=0&size=20` | Отзывы о книге |
| `GET /products/{productId}/rating` | Средняя оценка и количество отзывов |
| `GET /{id}` | Отзыв по UUID |
| `PUT /update-review` | Автор передаёт `id`, `title`, `description` и `rating` |
| `DELETE /{id}` | Автор удаляет отзыв |
| `PUT /{id}/report` | Другой пользователь отправляет `{"reason":"Спам"}`. Повтор обновляет причину |

Для книги без отзывов рейтинг возвращает `{"averageRating":null,"reviewCount":0}`.

## Запуск и проверка

После [подготовки окружения](../README.md#быстрый-старт) выполните из корня проекта команду сборки или посмотрите логи уже запущенного сервиса.

```sh
mvn -pl review-service -am verify
docker compose logs --tail=100 review-service
```

Внутренний порт **8085**, база `review_db`. Для запуска JAR настройте `DB_URL`, `DB_USER`, `DB_PASSWORD`, `KAFKA_BOOTSTRAP_SERVERS`, `AUTH_INTROSPECTION_SECRET`. Адрес проверки токенов задаёт `AUTH_INTROSPECTION_URI`. [Конфигурация](src/main/resources/application.yml).

В Docker проверяйте готовность командой `docker compose exec review-service curl -fsS http://localhost:8085/actuator/health/readiness`.
