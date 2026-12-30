# auth-service

Регистрирует аккаунты, выдаёт пару токенов, проверяет активность сессий и управляет правами доступа.

[Проект](../README.md) · [Диаграмма](diagram.puml) · [Контроллеры](src/main/java/org/magasbook/auth/controller/) · [Миграции](src/main/resources/db/migration/) · [OpenAPI](http://localhost:8080/openapi/auth)

## Вход и сессии

Запросы отправляйте через Gateway. Для регистрации и входа используйте одинаковое JSON-тело.

```json
{"numberPhone":"+79991234567","password":"demo-password-123"}
```

| Запрос | Что передать и чего ожидать |
|---|---|
| `POST /auth/register` | Номер и пароль. Возвращает `201` |
| `POST /auth/login` | Номер и пароль. Возвращает `token` и `refreshToken` |
| `POST /auth/refresh` | Поле `refreshToken`. Сохраните оба новых токена |
| `GET /auth/sessions` | Активные сессии. Поле `current` отмечает текущую |
| `POST /auth/logout`, `POST /auth/logout-all` | Завершить текущую сессию или все сессии |
| `PUT /auth/change-password` | Передайте `currentPassword` и `newPassword`, затем войдите заново |

Первые три запроса открыты. Для управления сессиями передавайте `Authorization: Bearer <token>`. Access-токен действует до 15 минут, сессия живёт 7 дней с момента входа. Выход сразу отзывает оба токена соответствующей сессии.

Gateway и сервисы вызывают внутренний `POST /internal/tokens/introspect`. Проверка учитывает подпись JWT, срок действия, роль, блокировку и активную сессию по `sid`. [Настройки JWT](../README.md#проверка-входящих-jwt).

## Роли

Новый аккаунт получает роль `AUTHENTICATED`. Первого `SENIOR_ADMIN` назначает администратор базы в поле `auth_accounts.role`. После смены роли обновите токены или войдите заново.

- `PUT /api/v1/users/assign-role/{adminId}/{userId}?role=ADMIN` выдаёт права администратора, а `?role=AUTHENTICATED` снимает их. Повторный запрос сохраняет указанную роль. Без параметра `role` или при недопустимом значении сервис возвращает `400`. Вызывает только `SENIOR_ADMIN`, указывая собственный UUID в `adminId`.
- `PUT /auth/accounts/{accountId}/block` завершает сессии и запрещает вход. `PUT /auth/accounts/{accountId}/unblock` разрешает новый вход. Администратор управляет обычными пользователями, старший администратор также может блокировать администраторов.

## Восстановление пароля

Включите `RECOVERY_EMAIL_ENABLED` и настройте [SMTP](../README.md#email). По умолчанию флаг наследует `EMAIL_ENABLED`. Изменение email профиля в user-service не меняет подтверждённый адрес восстановления.

1. Войдите и отправьте `email` и `currentPassword` в `POST /auth/recovery-email`.
2. Подтвердите адрес через `POST /auth/recovery-email/verify` с полем `token` из письма.
3. При утере пароля запросите новый код через `POST /auth/request-password-reset` с полем `numberPhone`.
4. Передайте `token` и `newPassword` в `POST /auth/reset-password`. Войдите заново.

Последние два запроса доступны без авторизации. Одноразовый код действует 15 минут. Письмо отправляется после фиксации транзакции напрямую через SMTP. При ошибке отправки запросите новый код через минуту.

## События

При регистрации аккаунт и запись в `account_outbox` сохраняются вместе. Событие `auth.account.registered` получают [user-service](../user-service/README.md) и [notification-service](../notification-service/README.md).

## Запуск и проверка

После [подготовки окружения](../README.md#быстрый-старт) выполните из корня проекта команду сборки или посмотрите логи уже запущенного сервиса.

```sh
mvn -pl auth-service -am verify
docker compose logs --tail=100 auth-service
```

Внутренний порт **8084**, база `auth_db`. Для запуска JAR настройте `DB_URL`, `DB_USER`, `DB_PASSWORD`, `KAFKA_BOOTSTRAP_SERVERS`, `AUTH_INTROSPECTION_SECRET` и пути к ключам JWT. [Конфигурация](src/main/resources/application.yml).

В Docker проверяйте готовность командой `docker compose exec auth-service curl -fsS http://localhost:8084/actuator/health/readiness`.
