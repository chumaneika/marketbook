# Book Market

Книжный магазин на Java 21 и Spring Boot 4. Покупатель ищет книги, собирает корзину, оформляет заказ и оставляет отзывы после покупки. Администратор управляет каталогом, резервирует книги и проводит заказ до выдачи.

Клиент обращается к Spring Cloud Gateway. Шесть сервисов хранят данные в отдельных базах PostgreSQL 17, обмениваются событиями через Kafka и используют HTTP для проверки токенов и получения данных каталога.

## Карта проекта

| Модуль | Порт | Ответственность |
|---|---|---|
| [api-gateway](api-gateway/README.md) | 8080 | Вход в API, проверка доступа, Swagger UI |
| [user-service](user-service/README.md) | 8081 | Профиль, адреса, избранное и контакты |
| [order-service](order-service/README.md) | 8082 | Корзина, оформление и обработка заказов |
| [product-service](product-service/README.md) | 8083 | Каталог, категории, остатки и резервы |
| [auth-service](auth-service/README.md) | 8084 | Аккаунты, роли, токены и восстановление доступа |
| [review-service](review-service/README.md) | 8085 | Проверка покупки, отзывы, рейтинг и жалобы |
| [notification-service](notification-service/README.md) | 8086 | История, подписки, доставка по email и в Telegram |
| [kafka-support](kafka-support/README.md) | — | Общая библиотека для публикации и обработки событий |
| [integration-tests](integration-tests/README.md) | — | Интеграционные тесты всех шести сервисов и Gateway |

## Быстрый старт

Для запуска из корня репозитория нужны Docker с Compose и OpenSSL. Maven и JDK 21 для контейнерной сборки уже есть в [Dockerfile](Dockerfile).

Полный стенд запускает 16 контейнеров. Если одновременно работают другие проекты, для Docker Desktop рекомендую выделить хотя бы 6 ГиБ памяти. При лимите 4 ГиБ совместный запуск может привести к нехватке памяти и перезапуску контейнеров.

Для нового локального окружения создайте пару ключей один раз. Если файлы уже существуют, используйте имеющуюся пару.

```sh
mkdir -p .local
if [ ! -e .local/jwt-private.pem ] && [ ! -e .local/jwt-public.pem ]; then
  (umask 077 && openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out .local/jwt-private.pem) &&
    openssl pkey -in .local/jwt-private.pem -pubout -out .local/jwt-public.pem
fi
```

Для уже настроенного публичного ключа положите соответствующий приватный ключ PKCS#8 в `.local/jwt-private.pem`. Compose монтирует его только в `auth-service` и только для чтения. Путь на хосте можно переопределить через `JWT_PRIVATE_KEY_FILE`. При запуске JAR можно задать `JWT_PRIVATE_KEY_LOCATION` в формате `file:/путь/к/jwt-private.pem`.

Задайте общий секрет проверки токенов в текущем терминале. При повторном запуске используйте тот же секрет для всех приложений. Файлы ключей храните в игнорируемой Git папке `.local/`.

```sh
export AUTH_INTROSPECTION_SECRET="$(openssl rand -hex 32)"
docker compose up -d --build --wait
docker compose ps
curl -fsS http://localhost:8080/actuator/health/readiness
```

По умолчанию Compose публикует Gateway на порту `8080` и Kafka на `localhost:9092`. Если порты заняты, перед запуском выполните `export GATEWAY_HOST_PORT=18080 KAFKA_HOST_PORT=19092`. Тогда Swagger UI будет доступен на [localhost:18080](http://localhost:18080/swagger-ui.html), а Kafka для клиентов на хосте — на `localhost:19092`. Внутри Docker-сети адрес брокера остаётся `kafka:29092`.

Для локального запуска Compose ограничивает Java-кучу каждого приложения до 160 МиБ и Kafka до 256 МиБ. Общий расход памяти контейнера выше размера кучи. Параметры JVM приложений можно заменить через `APP_JAVA_TOOL_OPTIONS`, а брокера — через `KAFKA_HEAP_OPTS` и `KAFKA_JVM_PERFORMANCE_OPTS`. Настройки рассчитаны на разработку. Для нагрузочных тестов подберите значения под доступные ресурсы.

Порты бизнес-сервисов и баз доступны внутри Docker-сети. Команда `docker compose down` остановит окружение и сохранит именованные тома с данными.

## Первый запрос

1. Откройте [Swagger UI](http://localhost:8080/swagger-ui.html), выберите `auth-service` и выполните `POST /auth/register` с тестовым номером и паролем из примера ниже.
2. Передайте те же данные в `POST /auth/login`. Скопируйте значение поля `token`.
3. Выберите `product-service`, нажмите **Authorize**, вставьте токен и выполните `GET /api/v1/products`. В новой базе список книг может быть пустым.

```json
{"numberPhone":"+79991234567","password":"demo-password-123"}
```

Для наполнения каталога нужны права администратора. См. [управление ролями](auth-service/README.md#роли) и [обработку заказов](#обработка-заказов-и-резервирование). Оформление заказа и резервирование книг пока выполняются отдельными запросами. Исторические данные из предыдущей версии приложения ещё предстоит перенести.

## Локальная разработка

Для сборки и запуска тестов выполните `mvn clean verify` с JDK 21. Для запуска отдельного приложения после сборки используйте `java -jar <имя-сервиса>/target/<имя-сервиса>-1.0-SNAPSHOT.jar` из корня проекта.

У каждого сервиса своя PostgreSQL в Compose и собственный том данных. Учётные данные для локальной разработки задаются переменными `DB_USER` и `DB_PASSWORD`. Значения по умолчанию предназначены только для локального запуска. Изменение пароля после создания томов не изменяет существующие учётные записи в PostgreSQL.

Во всех шести бизнес-сервисах схему PostgreSQL создаёт Flyway, а JPA проверяет её при запуске. При запуске сервисов вне Compose задайте `DB_URL`, `DB_USER` и `DB_PASSWORD` для доступной базы.

### Интеграционные тесты

Для запуска только интеграционных тестов нужны JDK 21, Maven и работающий Docker. Из корня проекта выполните

```sh
mvn -Pintegration-tests clean verify
```

Testcontainers запускает собранные JAR, PostgreSQL, Kafka и локальный SMTP-приёмник Mailpit. Тесты создают собственные ключи и базы. Запускать Compose и задавать секреты из раздела быстрого старта не требуется. [Проверяемые сценарии и запуск одного класса](integration-tests/README.md).

### Начальная схема базы данных

В каждом бизнес-сервисе Flyway создаёт схему из `src/main/resources/db/migration/V1__initial_schema.sql` и применяет последующие миграции по порядку. В `order-service` миграция V2 добавляет индекс для поиска просроченных заказов, в `product-service` — таблицу обработанных событий отмены.

При переходе с версии [69210d8](https://github.com/chumaneika/marketbook/commit/69210d8) выполните чистую сборку, чтобы старые SQL-файлы не остались в `target`. Для Maven используйте `mvn clean verify`, для Docker Compose — `docker compose up -d --build --wait`.

- На пустой базе Flyway выполняет `V1__initial_schema.sql`.
- На существующей базе скрипт `beforeBaseline.sql` сверяет номера и контрольные суммы всех прежних миграций в `flyway_schema_history`. Если история полная, Flyway отмечает версию 1 в новой таблице `book_market_schema_history`. Старые записи и прикладные данные сохраняются.
- Если история неполная или отличается, запуск останавливается. Для отставшей базы сначала примените недостающие миграции из прежней версии проекта. При расхождении контрольных сумм проверьте историю изменений, прежде чем продолжать.

## Проверка состояния приложений

Все шесть сервисов и Gateway принимают следующие GET-запросы без токена. Общий ответ содержит статус и названия групп проверок. Подробности о внутренних компонентах скрыты.

| Путь | Что проверяет |
|---|---|
| `/actuator/health` | Общее состояние приложения по включённым индикаторам Actuator |
| `/actuator/health/liveness` | Состояние самого приложения независимо от PostgreSQL |
| `/actuator/health/readiness` | Готовность принимать запросы. Для бизнес-сервисов включает проверку соединения с PostgreSQL |

Выполните `docker compose ps`, чтобы увидеть состояние контейнеров. Compose опрашивает readiness каждого приложения каждые 15 секунд с таймаутом 5 секунд. Первые 120 секунд отведены на запуск. После трёх последовательных сбоев контейнер получает статус `unhealthy`.

С хоста запрос `curl http://localhost:8080/actuator/health/readiness` показывает готовность самого Gateway. Внутри Docker-сети обращайтесь напрямую к нужному сервису, например `http://product-service:8083/actuator/health/readiness`. Готовый сервис возвращает HTTP 200 и `{"status":"UP"}`. При недоступной базе readiness возвращает HTTP 503. Проверка не охватывает Kafka и внешние каналы доставки.

## Мониторинг

Из корня проекта можно запустить только Grafana и Prometheus без JWT-ключей и секрета авторизации.

```sh
docker compose -f compose.monitoring.yml up -d --wait
```

Для остановки используйте `docker compose -f compose.monitoring.yml stop`. Пока приложения не запущены, их цели в Prometheus отмечены как `DOWN`, а графики метрик приложений пусты.

Compose запускает Prometheus и Grafana вместе с приложениями. Интерфейсы доступны только с локальной машины. При необходимости задайте `PROMETHEUS_HOST_PORT` и `GRAFANA_HOST_PORT` до запуска.

1. В [Prometheus → Targets](http://localhost:9090/targets) проверьте семь целей группы `book-market`. Prometheus опрашивает `/actuator/prometheus` каждые 15 секунд. Значение `up = 1` означает успешное получение метрик.
2. Откройте [Grafana → Book Market](http://localhost:3000/d/book-market/book-market). Логин — `admin`. Начальный пароль задаётся через `GRAFANA_ADMIN_PASSWORD` при первом запуске с пустым томом. По умолчанию пароль — `admin`, смените его при первом входе.
3. Проверьте доступность приложений, использование Java-кучи и активные подключения к PostgreSQL. Для графиков частоты запросов и среднего времени ответа отправьте несколько запросов к API и дождитесь двух опросов. Запросы к Actuator исключены. Если ошибок 5xx ещё не было, соответствующая панель может быть пустой.

[Конфигурация Prometheus](monitoring/prometheus.yml), источник данных и [дашборд Grafana](monitoring/grafana/dashboards/book-market.json) загружаются автоматически. В Compose метрики Gateway доступны внутри сети на `api-gateway:9091`, а публичные проверки здоровья остаются на порту 8080. При запуске JAR без настроек Compose экспорт через HTTP по умолчанию выключен. Именованные тома `prometheus-data` и `grafana-data` сохраняют историю и настройки между запусками.

## Kafka, Transactional Outbox и Polling Publisher

Каждый отправитель сохраняет событие в одной транзакции с бизнес-изменением. Например, `OrderService.archiveOrder()` меняет статус заказа на `COMPLETED` и через `OrderPersistenceService` записывает `OrderCompletedEvent` в `outbox_events`. При откате отменяются обе записи. Для контактов и остатков события создают триггеры PostgreSQL.

| Топик | Отправитель | Таблица outbox | Получатели |
|---|---|---|---|
| `auth.account.registered` | auth-service | `account_outbox` | user-service, notification-service |
| `user.contacts.updated` | user-service | `contact_outbox` | notification-service |
| `order.created`, `order.confirmed`, `order.ready-for-pickup` | order-service | `outbox_events` | notification-service |
| `order.cancelled` | order-service | `outbox_events` | notification-service, product-service |
| `order.completed` | order-service | `outbox_events` | review-service, notification-service |
| `product.out-of-stock` | product-service | `stock_outbox` | order-service |
| `product.back-in-stock` | product-service | `stock_outbox` | order-service, notification-service |

В каждом сервисе-отправителе отдельный Polling Publisher запускается через `@Scheduled`. Задержка между опросами по умолчанию составляет 1 секунду. В разделе `app.kafka` её задают параметры `account-outbox-poll-delay`, `contacts-poll-delay`, `order-outbox-poll-delay` и `stock-outbox-poll-delay` соответственно.

За один запуск `OutboxRelay` обрабатывает до 50 записей, каждую в отдельной транзакции. Отправитель блокирует строку через `FOR UPDATE SKIP LOCKED`, ждёт подтверждения Kafka и удаляет строку. Для контактов используется `FOR UPDATE` без пропуска заблокированных строк, чтобы сохранить порядок снимков в топике с компакцией. При сбое запись остаётся для следующего опроса.

Если после подтверждения Kafka транзакция откатилась, отправитель публикует событие повторно с тем же заголовком `event-id`. Он состоит из ключа и номера записи outbox. `EventInbox` записывает пару `(topic, event_id)` в локальную таблицу `processed_events` в одной транзакции с действиями обработчика. Дубликаты пропускаются. Для старых сообщений без заголовка учитываются партиция и смещение. При временной недоступности БД обработчик повторяет попытки с интервалом в секунду. Идемпотентность распространяется на изменения в БД получателя. Сбой после отправки через SMTP или Telegram всё ещё может привести к повторной доставке.

Каталог публикует события при переходе между нулевым и положительным остатком. При создании товара с нулевым остатком также формируется событие. `order-service` сравнивает версии из обоих топиков для каждого товара, чтобы запоздавшее событие не отменило более новое изменение.

Общие классы находятся в модуле `kafka-support`. Для сборки одного сервиса с зависимостями запускайте из корня проекта, например, `mvn -pl order-service -am verify`.

В IntelliJ IDEA открывайте корневой `pom.xml`, чтобы Maven связал сервисы с исходниками `kafka-support`. Если открываете сервис отдельным проектом, сначала выполните из корня `mvn -pl kafka-support -am install`, затем перезагрузите Maven-проект в IDE. Повторяйте установку после изменений в `kafka-support`.

## Уведомления по email и в Telegram

Уведомления приходят при регистрации, оформлении заказа, подтверждении, готовности к выдаче, отмене и завершении заказа. При появлении книги в продаже уведомление получают подписчики. Для каждого контакта `notification-service` создаёт отдельную доставку. Каналы включаются независимо. По умолчанию оба выключены. При включении канала сервис обработает и ранее накопленные записи со статусом `PENDING`.

История и подписки доступны через Gateway с access-токеном. Сервис определяет пользователя по токену.

| Запрос | Результат |
|---|---|
| `GET /api/v1/notifications?page=0&size=20` | Личная история, начиная с последних уведомлений. Размер страницы от 1 до 100. |
| `GET /api/v1/notifications/subscriptions` | UUID книг, на которые подписан пользователь. |
| `PUT /api/v1/notifications/subscriptions/{productId}` | Подписка на следующее поступление книги. Повторный запрос сохраняет одну подписку. |
| `DELETE /api/v1/notifications/subscriptions/{productId}` | Отмена подписки. |

Подписка одноразовая. Обработчик `product.back-in-stock` удаляет её в той же транзакции, в которой создаёт уведомление. UUID книги берите из каталога. При подписке сервис не запрашивает у каталога наличие книги.

Контакты задаются в профиле через `POST /api/v1/users/create` и `PUT /api/v1/users/update-user`. Поле `email` принимает адрес, а `telegramChatId` — числовой идентификатор чата. При обновлении профиля пропущенное поле контакта сохраняет значение, явный `null` удаляет его.

При изменении контактов `user-service` сохраняет полный набор в `contact_outbox` в той же транзакции, что и профиль. После подтверждения публикации в Kafka запись удаляется из очереди. Событие `user.contacts.updated` имеет ключ `userUuid` и содержит версию и набор пар `channel`, `destination`. Пустой набор очищает контакты. Слушатель применяет только более новые версии.

Для Docker Compose создайте файл `.local/mail.env` и добавьте в него настройки нужных каналов.

### Telegram

Создайте бота командой `/newbot` в [@BotFather](https://t.me/BotFather). Сохраните выданный токен в `.local/mail.env`.

```dotenv
TELEGRAM_ENABLED=true
TELEGRAM_BOT_TOKEN=<токен бота>
```

Для личных уведомлений пользователь должен открыть чат с ботом и нажать **Start**. Возьмите `message.chat.id` из соответствующего обновления [getUpdates](https://core.telegram.org/bots/api#getupdates) или webhook и укажите это число в поле профиля `telegramChatId`. Сервис передаёт заголовок и текст уведомления через [sendMessage](https://core.telegram.org/bots/api#sendmessage).

### Email

Укажите параметры SMTP в том же файле.

```dotenv
EMAIL_ENABLED=true
SMTP_HOST=smtp.example.com
SMTP_PORT=587
SMTP_USERNAME=notifications@example.com
SMTP_PASSWORD=<пароль SMTP>
SMTP_FROM=notifications@example.com
```

По умолчанию включены авторизация и STARTTLS. Для SMTP с TLS на порту 465 задайте `SMTP_PORT=465`, `SMTP_SSL=true` и `SMTP_STARTTLS=false`.

### Запуск и повторные попытки

После настройки JWT и `AUTH_INTROSPECTION_SECRET` запустите `docker compose --env-file .local/mail.env up -d --build`.

Перед отправкой сервис читает адрес из локальной базы. Если уведомление пришло раньше контактов, первый непустой набор создаёт доставки для ожидающих уведомлений за последние сутки. При удалении канала ожидающие доставки по нему получают статус `CANCELLED`. При ошибке сервис делает три повторные попытки с интервалами в одну, две и три минуты. Если Telegram вернул больший интервал в `retry_after`, сервис ждёт указанное время. Статус `SENT` означает, что SMTP-сервер или Telegram подтвердил приём сообщения. После исчерпания попыток доставка получает статус `FAILED`.

## Регистрация, вход и обновление токенов

Отправляйте запросы через Gateway на `localhost:8080` с `Content-Type: application/json`.

| Запрос | Тело запроса | Результат |
|---|---|---|
| `POST /auth/register` | `{"numberPhone":"+79991234567","password":"<пароль>"}` | `201`. Создаёт учётную запись с ролью `AUTHENTICATED`. |
| `POST /auth/login` | `{"numberPhone":"+79991234567","password":"<пароль>"}` | `200` с полями `token` и `refreshToken`. |
| `POST /auth/refresh` | `{"refreshToken":"<текущий refreshToken>"}` | `200` с новой парой токенов. |

Пароль при регистрации должен содержать минимум 8 символов и занимать максимум 72 байта в UTF-8. Номер принимается в международном формате с `+`. Российский номер с начальной `8` приводится к виду `+7`.

Поле `token` содержит access JWT на 15 минут. Refresh-токен даёт возможность обновлять пару в течение 7 дней с момента входа. На каждый успешный refresh клиент сохраняет оба новых токена. Предыдущий refresh-токен больше не действует. Отправляйте refresh-токен в теле запроса и опускайте заголовок `Authorization` при обновлении. Неверный пароль, просроченный или уже использованный refresh-токен дают `401`.

### Сессии и управление доступом

Для этих запросов нужен действующий access-токен.

| Запрос | Результат |
|---|---|
| `GET /auth/sessions` | Активные сессии с полями `id`, `expiresAt` и признаком текущей сессии `current`. |
| `POST /auth/logout` | Завершает текущую сессию. |
| `POST /auth/logout-all` | Завершает все сессии пользователя. |
| `PUT /auth/change-password` | Принимает `currentPassword` и `newPassword`, меняет пароль и завершает все сессии. |
| `PUT /auth/accounts/{accountId}/block` | Блокирует вход и завершает все сессии выбранного аккаунта. |
| `PUT /auth/accounts/{accountId}/unblock` | Разрешает новый вход. |

`ADMIN` может блокировать и разблокировать обычных пользователей. `SENIOR_ADMIN` также может управлять аккаунтами с ролью `ADMIN`. Управлять собственной блокировкой и блокировать `SENIOR_ADMIN` нельзя.

### Восстановление пароля

Для восстановления заранее подтвердите адрес в `auth-service`. Изменение контактов в профиле не меняет этот адрес. Настройки SMTP описаны в разделе Email. По умолчанию `RECOVERY_EMAIL_ENABLED` берётся из `EMAIL_ENABLED`. При отключённой отправке запрос кода возвращает `503`.

1. С access-токеном отправьте `POST /auth/recovery-email` с полями `email` и `currentPassword`. Затем отправьте код из письма в поле `token` через `POST /auth/recovery-email/verify` с тем же аккаунтом.
2. Если забыли пароль, отправьте `POST /auth/request-password-reset` с полем `numberPhone`. Этот запрос доступен без авторизации. Ответ `202` одинаковый для существующего и неизвестного номера.
3. Отправьте `POST /auth/reset-password` с полями `token` из нового письма и `newPassword`. Все сессии будут завершены. Войдите с новым паролем.

Каждый код действует 15 минут и подходит для одного использования. `auth-service` хранит хеш кода и отправляет письмо через SMTP после фиксации транзакции. Код не попадает в Kafka или историю уведомлений. При сбое отправки запросите новый код через минуту.

## Проверка входящих JWT

Gateway и бизнес-сервисы извлекают токен из `Authorization: Bearer <access_token>` и проверяют его через внутренний `POST /internal/tokens/introspect` в `auth-service`. Сервис проверяет подпись, поля JWT, актуальную роль, блокировку аккаунта и активность сессии. После выхода оба токена этой сессии перестают действовать. Старые access-токены без `sid` нужно обновить через `/auth/refresh` или повторный вход. После успешной проверки Spring Security использует `sub` как имя пользователя и преобразует `role` в полномочие с префиксом `ROLE_`. Например, для `ADMIN` можно проверять `hasRole("ADMIN")`. Защищённые запросы зависят от доступности `auth-service`. Без access-токена доступны проверка состояния, документация, регистрация, вход, обновление токенов, запрос сброса пароля и сам сброс.

Внутренний маршрут проверки требует Basic-аутентификацию с именем `book-market` и секретом `AUTH_INTROSPECTION_SECRET`. Задайте одинаковый секрет Gateway и всем шести сервисам и держите маршрут внутри сети сервисов. Gateway блокирует `/internal/**`. При запуске JAR вне Compose можно переопределить адрес проверки через `AUTH_INTROSPECTION_URI`.

Публичный RSA-ключ (PEM с заголовком `BEGIN PUBLIC KEY`, минимум 2048 бит) нужен только `auth-service`. В Compose можно указать другой путь на хосте через `JWT_PUBLIC_KEY_FILE`. При запуске JAR можно задать `JWT_PUBLIC_KEY_LOCATION` в формате `file:/путь/к/jwt-public.pem`.

Поля access-токена:

| Поле | Требование |
|---|---|
| `alg` | `RS256` |
| `iss` | `book-market-auth` |
| `aud` | содержит `book-market-api` |
| `sub` | UUID учётной записи в `auth-service` |
| `sid` | UUID активной сессии этой учётной записи |
| `exp` | обязательный срок действия |
| `nbf` | если указан, токен принимается только начиная с этого времени |
| `token_use` | `access` |
| `role` | обязательная строка: `GUEST`, `AUTHENTICATED`, `ADMIN` или `SENIOR_ADMIN` |

Токены предыдущей версии приложения использовали общий симметричный ключ и не содержали признака access-токена. Новые сервисы их отклоняют.

## Структура бизнес-сервисов

У каждого бизнес-сервиса свой корневой пакет `org.magasbook.<service>` и одинаковая структура: `controller`, `dto.request`, `dto.response`, `mapper`, `service`, `repository`, `model`, `config`, `security`, `exception`. `client` добавляется при необходимости вызовов другого сервиса. Сущности и базы принадлежат конкретному сервису. Сервисы взаимодействуют через HTTP и Kafka. API Gateway использует собственную структуру для маршрутизации.

Новые сущности имеют локальный первичный ключ `id` типа `Long` и стабильный уникальный `uuid` для API и будущих событий. Связи внутри одной базы используют числовые ключи. Для ссылок на данные другого сервиса храним UUID. В частности, UUID профиля совпадает с UUID аккаунта из `sub` токена. У аккаунтов и refresh-сессий в `auth-service` UUID остаётся первичным ключом для совместимости с текущей авторизацией. PostgreSQL присваивает им дополнительный уникальный `internal_id` типа `Long`, в том числе для уже существующих записей.

Позиция заказа хранит UUID товара, цену за единицу и данные для отображения в корзине. `order-service` рассчитывает стоимость по сохранённой цене и количеству. Профиль создаётся отдельным запросом с access-токеном после регистрации аккаунта.

В каждом бизнес-сервисе классы из пакета `service` отвечают за бизнес-правила и границы транзакций. Классы `*PersistenceService` в `service.persistence` объединяют операции с репозиториями, блокировки и обработку ошибок БД. Например, `ProductService` вызывает `ProductPersistenceService`, который работает с `ProductRepository` и `CategoryRepository`.

По умолчанию методы этого слоя требуют активную транзакцию (`Propagation.MANDATORY`). Сохранение нового отзыва открывает транзакцию после HTTP-проверки товара. Поиск адреса доставки может выполняться в отдельной транзакции чтения. Фоновые публикаторы обращаются к выделенным outbox-репозиториям внутри транзакций `OutboxRelay`.

## Операции магазина

Все пути ниже принимают `Authorization: Bearer <token>`. Поля `id`, `categoryId` и `productId` в HTTP API содержат UUID. Если сервис уже знает локальный числовой ключ, он может использовать унаследованный `findById(Long)`. Запросы по публичному UUID используют `findByUuid(UUID)`.

| Сценарий | Маршруты |
|---|---|
| Категории | `GET /api/v1/products/categories`, `GET /api/v1/products/categories/{id}`, `POST /api/v1/products/categories` с `title` и необязательным `parentId` |
| Каталог | `GET /api/v1/products`, `GET /api/v1/products/new`, `GET /api/v1/products/popular`, `GET /api/v1/products/{id}/similar` |
| Товары | `POST /api/v1/products/create`, `GET /api/v1/products/{id}`, `PUT /api/v1/products/update-product`, `DELETE /api/v1/products/delete-product?id=<uuid>&status=DELETED` |
| Профиль | `POST /api/v1/users/create`, `GET /api/v1/users/me`, `GET /api/v1/users/{id}`, `PUT /api/v1/users/update-user`, `DELETE /api/v1/users/me` |
| Избранное | `GET /api/v1/users/me/favorites`, `PUT` и `DELETE /api/v1/users/me/favorites/{productId}` |
| Предпочтения | `PUT /api/v1/users/me/preferences` с телом `{"preferences":["FICTION","HOBBY"]}`. Пустой список очищает предпочтения |
| Адреса доставки | `POST` и `GET /api/v1/users/me/addresses`, `DELETE /api/v1/users/me/addresses/{addressId}` |
| Роли | `PUT /api/v1/users/assign-role/{adminId}/{userId}?role=ADMIN` выдаёт права администратора. Для снятия прав передайте `role=AUTHENTICATED` |
| Отзывы | `POST /api/v1/review/create`, `GET /api/v1/review/{id}`, `PUT /api/v1/review/update-review`, `DELETE /api/v1/review/{id}` |
| Списки отзывов | `GET /api/v1/review/me`, `GET /api/v1/review/products/{productId}` с параметрами `page` и `size` |
| Рейтинг и покупка | `GET /api/v1/review/products/{productId}/rating`, `GET /api/v1/review/products/{productId}/purchased` |
| Жалоба | `PUT /api/v1/review/{id}/report` с телом `{"reason":"Спам"}`. Повторный запрос обновляет причину жалобы |
| Корзина | `POST /api/v1/orders/cart/items` с `productId` и `quantity`; `GET /api/v1/orders/cart`; `GET /api/v1/orders/get-cart/{userId}` |
| Изменение корзины | `PUT /api/v1/orders/cart/{orderId}/items` с `itemId` и новым `quantity`, `DELETE /api/v1/orders/cart/{orderId}/items/{itemId}`, `PUT /api/v1/orders/clean-cart/{orderId}` |
| Мои заказы | `GET /api/v1/orders`, `GET /api/v1/orders/{orderId}` |
| Действия с заказом | `PUT /api/v1/orders/{orderId}/checkout`, `PUT /api/v1/orders/{orderId}/cancel`, `POST /api/v1/orders/{orderId}/repeat` |

Управление каталогом доступно ролям `ADMIN` и `SENIOR_ADMIN`. При редактировании карточки книги можно опустить остаток. Для его изменения передайте прежнее значение в `expectedQuantity` и новое в `quantity`. [Подробнее об обновлении книги](product-service/README.md#каталог).

Первого `SENIOR_ADMIN` назначает администратор базы `auth-service` после регистрации аккаунта. После смены роли клиент получает её в новом access-токене при входе или обновлении. Профиль и корзина доступны владельцу. Автора отзыва определяет токен. Редактировать отзыв может автор.

Для поиска по названию или автору передайте `query`. Каталог поддерживает фильтры `categoryId`, `minPrice`, `maxPrice`, `inStock` и сортировку по `title`, `author`, `price`, `createdAt` или `quantity`. Пример запроса — `GET /api/v1/products?query=tolkien&inStock=true&sort=price,asc&page=0&size=20`. Нумерация страниц начинается с нуля. В ответе `content` содержит список, `page` — сведения о странице.

В корзине `orderId` соответствует полю `id` корзины, а `itemId` — полю `id` позиции. Повторное добавление и `repeat` увеличивают количество по текущей цене каталога. При оформлении сервис сверяет цены и наличие. Если цена изменилась, он пересчитывает корзину и возвращает `409 PRICE_CHANGED`. Покажите покупателю обновлённую корзину и повторите запрос после подтверждения суммы. Успешное оформление переводит корзину из `WAITING` в `PENDING`.

### Профиль и отзывы

Маршруты `/me` используют UUID владельца из токена. Избранное хранит и возвращает UUID книг. Для адреса укажите `city`, `street`, `house` и при необходимости `apartment` и `postalCode`. Все поля адреса строковые. При удалении профиля удаляются адреса, избранное и предпочтения, а в `contact_outbox` записывается пустой набор контактов. Аккаунт в `auth-service` сохраняется.

Создать отзыв можно после обработки события `order.completed` в `review-service`. До этого `purchased` возвращает `false`, а создание отзыва — `403`. Повторный отзыв того же автора на книгу возвращает `409`. Рейтинг содержит `averageRating` и `reviewCount`. Для книги без отзывов значения равны `null` и `0`. Удалить отзыв может автор, пожаловаться — другой пользователь.

### Обработка заказов и резервирование

Эти операции доступны ролям `ADMIN` и `SENIOR_ADMIN`. Создание и подтверждение резерва требуют отдельных HTTP-запросов. Если заказ остаётся в `PENDING` 24 часа с оформления, [планировщик](order-service/README.md#автоматическая-отмена) отменяет его с сохранением истории.

1. Получите список через `GET /api/v1/orders/admin?status=PENDING` и состав заказа через `GET /api/v1/orders/admin/{orderId}?userId={userId}`. Возьмите оба идентификатора из списка.
2. Отправьте `PUT /api/v1/products/reservations/{orderId}` с массивом позиций. Для каждой позиции передайте `productId`, `quantity` и `unitPrice` из поля `price` заказа. Резерв уменьшает доступный остаток.
3. После успешного резерва последовательно вызовите `PUT /api/v1/orders/admin/{orderId}/confirm`, затем по тому же пути `start-processing` и `ready-for-pickup` вместо `confirm`.
4. При выдаче вызовите `PUT /api/v1/orders/admin/{orderId}/complete` и `PUT /api/v1/products/reservations/{orderId}/confirm`. При ручной или автоматической отмене каталог освобождает активный резерв после получения `order.cancelled`.

Старый маршрут `PUT /api/v1/orders/archive-order/{orderId}` завершает собственную корзину администратора за один шаг без резервирования. Для покупателя используйте `checkout`.

Из Compose `order-service` и `review-service` обращаются к каталогу по адресу `http://product-service:8083`. При запуске JAR можно переопределить адрес через `SERVICES_PRODUCT`.
