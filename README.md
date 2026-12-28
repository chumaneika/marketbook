# Book Market: заготовка микросервисов

Java 21, Spring Boot 4 и Spring Cloud Gateway. Перед запуском настройте пару ключей JWT и секрет внутренней проверки токенов по инструкции ниже, затем выполните `docker compose up --build`.
Gateway доступен на localhost:8080; маршруты соответствуют прежнему API.

Swagger UI доступен по адресу [localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html). Выберите сервис в списке. Для защищённых запросов нажмите **Authorize** и введите access-токен.

Сервисы проверяют входящие JWT и предоставляют `/actuator/health`. Через Gateway доступны регистрация, вход, обновление токенов, каталог, профили, отзывы и корзина. Исторические данные из `backend` ещё предстоит перенести. Запрос к защищённому API без действительного токена получает `401`.

Локальная сборка: `mvn clean verify` с JDK 21. Для запуска отдельного приложения после сборки используйте `java -jar <имя-сервиса>/target/<имя-сервиса>-1.0-SNAPSHOT.jar` из корня проекта.

У каждого сервиса своя PostgreSQL в Compose и собственный том данных. Учётные данные для локальной разработки задаются переменными `DB_USER` и `DB_PASSWORD`; значения по умолчанию предназначены только для локального запуска. Изменение пароля после создания томов не изменяет существующие учётные записи в PostgreSQL.

Во всех шести бизнес-сервисах схему PostgreSQL создаёт Flyway, а JPA проверяет её при запуске. При запуске сервисов вне Compose задайте `DB_URL`, `DB_USER` и `DB_PASSWORD` для доступной базы.

## Kafka, Transactional Outbox и Polling Publisher

Каждый отправитель сохраняет событие в одной транзакции с бизнес-изменением. Например, `OrderService.archiveOrder()` меняет статус заказа на `COMPLETED` и через `OrderPersistenceService` записывает `OrderCompletedEvent` в `outbox_events`. При откате отменяются обе записи. Для контактов и остатков события создают триггеры PostgreSQL.

| Топик | Отправитель | Таблица outbox | Получатели |
|---|---|---|---|
| `auth.account.registered` | auth-service | `account_outbox` | user-service, notification-service |
| `user.contacts.updated` | user-service | `contact_outbox` | notification-service |
| `order.completed` | order-service | `outbox_events` | review-service, notification-service |
| `product.out-of-stock` | product-service | `stock_outbox` | order-service |
| `product.back-in-stock` | product-service | `stock_outbox` | order-service |

В каждом сервисе-отправителе отдельный Polling Publisher запускается через `@Scheduled`. Задержка между опросами по умолчанию составляет 1 секунду. В разделе `app.kafka` её задают параметры `account-outbox-poll-delay`, `contacts-poll-delay`, `order-outbox-poll-delay` и `stock-outbox-poll-delay` соответственно.

За один запуск `OutboxRelay` обрабатывает до 50 записей, каждую в отдельной транзакции. Отправитель блокирует строку через `FOR UPDATE SKIP LOCKED`, ждёт подтверждения Kafka и удаляет строку. Для контактов используется `FOR UPDATE` без пропуска заблокированных строк, чтобы сохранить порядок снимков в топике с компакцией. При сбое запись остаётся для следующего опроса.

Если после подтверждения Kafka транзакция откатилась, отправитель публикует событие повторно с тем же заголовком `event-id`. Он состоит из ключа и номера записи outbox. `EventInbox` записывает пару `(topic, event_id)` в локальную таблицу `processed_events` в одной транзакции с действиями обработчика. Дубликаты пропускаются. Для старых сообщений без заголовка учитываются партиция и смещение. При временной недоступности БД обработчик повторяет попытки с интервалом в секунду. Идемпотентность распространяется на изменения в БД получателя. Сбой после отправки через SMTP или Telegram всё ещё может привести к повторной доставке.

Каталог публикует события при переходе между нулевым и положительным остатком. При создании товара с нулевым остатком и при миграции таких товаров также формируется событие. `order-service` сравнивает версии из обоих топиков для каждого товара, чтобы запоздавшее событие не отменило более новое изменение.

Общие классы находятся в модуле `kafka-support`. Для сборки одного сервиса с зависимостями запускайте из корня проекта, например, `mvn -pl order-service -am verify`.

В IntelliJ IDEA открывайте корневой `pom.xml`, чтобы Maven связал сервисы с исходниками `kafka-support`. Если открываете сервис отдельным проектом, сначала выполните из корня `mvn -pl kafka-support -am install`, затем перезагрузите Maven-проект в IDE. Повторяйте установку после изменений в `kafka-support`.

## Уведомления по email и в Telegram

После регистрации и завершения заказа `notification-service` ставит в очередь отдельную доставку для каждого контакта. Каналы включаются независимо. По умолчанию оба выключены. При включении канала сервис обработает и ранее накопленные записи со статусом `PENDING`.

Контакты задаются в профиле через `POST /api/v1/users/create` и `PUT /api/v1/users/update-user`. Поле `email` принимает адрес, а `telegramChatId` — числовой идентификатор чата. При обновлении профиля пропущенное поле контакта сохраняет значение, явный `null` удаляет его.

При изменении контактов `user-service` сохраняет полный набор в `contact_outbox` в той же транзакции, что и профиль. После подтверждения публикации в Kafka запись удаляется из очереди. Миграция V4 добавляет в очередь существующие профили с контактами. Событие `user.contacts.updated` имеет ключ `userUuid` и содержит версию и набор пар `channel`, `destination`. Пустой набор очищает контакты. Слушатель применяет только более новые версии.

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

После настройки JWT и `AUTH_INTROSPECTION_SECRET` запустите `docker compose --env-file .local/mail.env up -d --build user-service notification-service`.

Перед отправкой сервис читает адрес из локальной базы. Если уведомление пришло раньше контактов, первый непустой набор создаёт доставки для ожидающих уведомлений за последние сутки. При удалении канала ожидающие доставки по нему получают статус `CANCELLED`. При ошибке сервис делает три повторные попытки с интервалами в одну, две и три минуты. Если Telegram вернул больший интервал в `retry_after`, сервис ждёт указанное время. Статус `SENT` означает, что SMTP-сервер или Telegram подтвердил приём сообщения. После исчерпания попыток доставка получает статус `FAILED`.

## Регистрация, вход и обновление токенов

Для нового локального окружения создайте пару ключей один раз:

```sh
mkdir -p .local
(umask 077; openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out .local/jwt-private.pem)
openssl pkey -in .local/jwt-private.pem -pubout -out .local/jwt-public.pem
export AUTH_INTROSPECTION_SECRET="$(openssl rand -hex 32)"
```

Для уже настроенного публичного ключа положите соответствующий приватный ключ PKCS#8 в `.local/jwt-private.pem`. Compose монтирует его только в `auth-service` и только для чтения. Путь на хосте можно переопределить через `JWT_PRIVATE_KEY_FILE`. При запуске JAR можно задать `JWT_PRIVATE_KEY_LOCATION` в формате `file:/путь/к/jwt-private.pem`.

Отправляйте запросы через Gateway на `localhost:8080` с `Content-Type: application/json`.

| Запрос | Тело запроса | Результат |
|---|---|---|
| `POST /auth/register` | `{"numberPhone":"+79991234567","password":"<пароль>"}` | `201`. Создаёт учётную запись с ролью `AUTHENTICATED`. |
| `POST /auth/login` | `{"numberPhone":"+79991234567","password":"<пароль>"}` | `200` с полями `token` и `refreshToken`. |
| `POST /auth/refresh` | `{"refreshToken":"<текущий refreshToken>"}` | `200` с новой парой токенов. |

Пароль при регистрации должен содержать минимум 8 символов и занимать максимум 72 байта в UTF-8. Номер принимается в международном формате с `+`. Российский номер с начальной `8` приводится к виду `+7`.

Поле `token` содержит access JWT на 15 минут. Refresh-токен даёт возможность обновлять пару в течение 7 дней с момента входа. На каждый успешный refresh клиент сохраняет оба новых токена. Предыдущий refresh-токен больше не действует. Отправляйте refresh-токен в теле запроса и опускайте заголовок `Authorization` при обновлении. Неверный пароль, просроченный или уже использованный refresh-токен дают `401`.

## Проверка входящих JWT

Gateway и бизнес-сервисы извлекают токен из `Authorization: Bearer <access_token>` и проверяют его через внутренний `POST /internal/tokens/introspect` в `auth-service`. Только `auth-service` проверяет подпись и поля JWT. После успешной проверки Spring Security использует `sub` как имя пользователя и преобразует `role` в полномочие с префиксом `ROLE_`. Например, для `ADMIN` можно проверять `hasRole("ADMIN")`. Защищённые запросы зависят от доступности `auth-service`. Без access-токена доступны `GET /actuator/health` и три POST-маршрута аутентификации на Gateway и в `auth-service`.

Внутренний маршрут проверки требует Basic-аутентификацию с именем `book-market` и секретом `AUTH_INTROSPECTION_SECRET`. Задайте одинаковый секрет всем шести приложениям и держите маршрут внутри сети сервисов. Gateway блокирует `/internal/**`. При запуске JAR вне Compose можно переопределить адрес проверки через `AUTH_INTROSPECTION_URI`.

Публичный RSA-ключ (PEM с заголовком `BEGIN PUBLIC KEY`, минимум 2048 бит) нужен только `auth-service`. В Compose можно указать другой путь на хосте через `JWT_PUBLIC_KEY_FILE`. При запуске JAR можно задать `JWT_PUBLIC_KEY_LOCATION` в формате `file:/путь/к/jwt-public.pem`.

Поля access-токена:

| Поле | Требование |
|---|---|
| `alg` | `RS256` |
| `iss` | `book-market-auth` |
| `aud` | содержит `book-market-api` |
| `sub` | UUID учётной записи в `auth-service` |
| `exp` | обязательный срок действия |
| `nbf` | если указан, токен принимается только начиная с этого времени |
| `token_use` | `access` |
| `role` | обязательная строка: `GUEST`, `AUTHENTICATED`, `ADMIN` или `SENIOR_ADMIN` |

Токены из старого backend использовали общий симметричный ключ и не содержали признака access-токена. Новые сервисы их отклоняют.

## Структура бизнес-сервисов

У каждого бизнес-сервиса свой корневой пакет `org.magasbook.<service>` и одинаковая структура: `controller`, `dto.request`, `dto.response`, `mapper`, `service`, `repository`, `model`, `config`, `security`, `exception`. `client` добавляется при необходимости вызовов другого сервиса. Сущности и базы принадлежат конкретному сервису; взаимодействие между сервисами происходит через их API. API Gateway использует собственную структуру для маршрутизации.

Новые сущности имеют локальный первичный ключ `id` типа `Long` и стабильный уникальный `uuid` для API и будущих событий. Связи внутри одной базы используют числовые ключи. Для ссылок на данные другого сервиса храним UUID. В частности, UUID профиля совпадает с UUID аккаунта из `sub` токена. У аккаунтов и refresh-сессий в `auth-service` UUID остаётся первичным ключом для совместимости с текущей авторизацией. PostgreSQL присваивает им дополнительный уникальный `internal_id` типа `Long`, в том числе для уже существующих записей.

Позиция заказа хранит UUID товара, цену за единицу и данные для отображения в корзине. `order-service` рассчитывает стоимость по сохранённой цене и количеству. Профиль создаётся отдельным запросом с access-токеном после регистрации аккаунта.

В каждом бизнес-сервисе классы из пакета `service` отвечают за бизнес-правила и границы транзакций. Классы `*PersistenceService` в `service.persistence` объединяют операции с репозиториями, блокировки и обработку ошибок БД. Например, `ProductService` вызывает `ProductPersistenceService`, который работает с `ProductRepository` и `CategoryRepository`.

По умолчанию методы этого слоя требуют активную транзакцию (`Propagation.MANDATORY`). Сохранение нового отзыва открывает транзакцию после HTTP-проверки товара. Поиск адреса доставки может выполняться в отдельной транзакции чтения. Фоновые публикаторы обращаются к выделенным outbox-репозиториям внутри транзакций `OutboxRelay`.

## Операции магазина

Все пути ниже принимают `Authorization: Bearer <token>`. Поля `id`, `categoryId` и `productId` в HTTP API содержат UUID. Если сервис уже знает локальный числовой ключ, он может использовать унаследованный `findById(Long)`. Запросы по публичному UUID используют `findByUuid(UUID)`.

| Сценарий | Маршруты |
|---|---|
| Категории | `POST /api/v1/products/categories` с `title` и необязательным `parentId`; `GET /api/v1/products/categories/{id}` |
| Товары | `POST /api/v1/products/create`, `GET /api/v1/products/{id}`, `PUT /api/v1/products/update-product`, `DELETE /api/v1/products/delete-product?id=<uuid>&status=DELETED` |
| Профиль | `POST /api/v1/users/create`, `GET /api/v1/users/{id}`, `PUT /api/v1/users/update-user` |
| Роли | `PUT /api/v1/users/assign-role/{adminId}/{userId}` переключает роль между `AUTHENTICATED` и `ADMIN` |
| Отзывы | `POST /api/v1/review/create`, `GET /api/v1/review/{id}`, `PUT /api/v1/review/update-review` |
| Корзина | `POST /api/v1/orders/cart/items` с `productId` и `quantity`; `GET /api/v1/orders/cart`; `GET /api/v1/orders/get-cart/{userId}` |
| Очистка и завершение | `PUT /api/v1/orders/clean-cart/{orderId}`, `PUT /api/v1/orders/archive-order/{orderId}` |

Управление каталогом доступно ролям `ADMIN` и `SENIOR_ADMIN`. Первого `SENIOR_ADMIN` назначает администратор базы `auth-service` после регистрации аккаунта. После смены роли клиент получает её в новом access-токене при входе или обновлении. Профиль и корзина доступны владельцу. Автора отзыва определяет токен; редактировать отзыв может автор.

Товар в корзине хранится с ценой, полученной из каталога при добавлении. Повторное добавление увеличивает количество и обновляет сохранённые сведения о товаре. Завершение переводит корзину в `COMPLETED`. Интеграции с оплатой и резервированием остатков относятся к следующим этапам.

Из Compose `order-service` и `review-service` обращаются к каталогу по адресу `http://product-service:8083`. При запуске JAR можно переопределить адрес через `SERVICES_PRODUCT`.
