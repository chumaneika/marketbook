# user-service

Хранит профиль покупателя, адреса доставки, избранное, предпочтения и контакты для уведомлений.

[Проект](../README.md) · [Диаграмма](diagram.puml) · [Контроллеры](src/main/java/org/magasbook/user/controller/) · [Миграции](src/main/resources/db/migration/) · [OpenAPI](http://localhost:8080/openapi/user)

## Профиль

После события `auth.account.registered` сервис создаёт запись с UUID аккаунта. Заполните её через `POST /api/v1/users/create`. Используйте токен владельца в заголовке `Authorization: Bearer <token>`.

```json
{
  "fullname": {"name": "Иван", "surname": "Петров"},
  "nickname": "ivan_reader",
  "age": 25,
  "preferences": ["FICTION", "HOBBY"],
  "email": "reader@example.com"
}
```

## API

Все пути ниже указаны относительно `/api/v1/users`. Для маршрутов `/me` сервис берёт UUID из токена.

| Запрос | Назначение |
|---|---|
| `GET /me`, `GET /{id}` | Просмотреть собственный профиль |
| `PUT /update-user` | Обновить профиль и контакты |
| `PUT /me/preferences` | Заменить предпочтения. Тело `{"preferences":[]}` очищает список |
| `GET /me/favorites` | Получить UUID избранных книг |
| `PUT /me/favorites/{productId}`, `DELETE /me/favorites/{productId}` | Добавить книгу в избранное или убрать её |
| `GET /me/addresses`, `POST /me/addresses` | Получить адреса или добавить адрес |
| `DELETE /me/addresses/{addressId}` | Удалить свой адрес |
| `DELETE /me` | Удалить профиль, адреса, избранное и предпочтения. Аккаунт остаётся в auth-service |

Для адреса передайте строки `city`, `street`, `house`. Поля `apartment` и `postalCode` необязательны.

## Контакты и Kafka

Поле `email` содержит почту, `telegramChatId` — числовой идентификатор чата. При обновлении пропущенное поле сохраняет прежнее значение, а явный `null` удаляет контакт.

Триггер PostgreSQL записывает полный набор контактов в `contact_outbox`. Публикатор отправляет `user.contacts.updated` в [notification-service](../notification-service/README.md). Версия снимка защищает от устаревших изменений. При удалении профиля сервис отправляет пустой набор.

## Запуск и проверка

После [подготовки окружения](../README.md#быстрый-старт) выполните из корня проекта команду сборки или посмотрите логи уже запущенного сервиса.

```sh
mvn -pl user-service -am verify
docker compose logs --tail=100 user-service
```

Внутренний порт **8081**, база `user_db`. Для запуска JAR настройте `DB_URL`, `DB_USER`, `DB_PASSWORD`, `KAFKA_BOOTSTRAP_SERVERS`, `AUTH_INTROSPECTION_SECRET`. Адрес проверки токенов задаёт `AUTH_INTROSPECTION_URI`. [Конфигурация](src/main/resources/application.yml).

В Docker проверяйте готовность командой `docker compose exec user-service curl -fsS http://localhost:8081/actuator/health/readiness`.
