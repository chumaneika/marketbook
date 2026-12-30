# Интеграционные тесты

Модуль проверяет [Book Market](../README.md) через HTTP, Kafka, PostgreSQL и SMTP. На один прогон JUnit создаёт изолированное окружение с семью приложениями. Каждому бизнес-сервису выделена своя база в одном экземпляре PostgreSQL 17. Сервисы сами запускают Flyway и проверяют схему через Hibernate.

## Запуск

Потребуются JDK 21, Maven и работающий Docker. Запускайте команды из корня репозитория. При первом запуске Docker загрузит образы Java 21, PostgreSQL 17, Kafka 4.1.2, Mailpit и вспомогательные образы Testcontainers.

```sh
# Все интеграционные тесты
mvn -Pintegration-tests clean verify

# Только заказы
mvn -Pintegration-tests verify -Dit.test=OrderServiceIT

# Один сценарий
mvn -Pintegration-tests verify '-Dit.test=AuthServiceIT#refreshRotatesTokenAndLogoutRevokesOnlyTheCurrentSession'
```

Профиль `integration-tests` пропускает Surefire и запускает классы `*IT` через Maven Failsafe. До старта тестов Maven упаковывает приложения в JAR. Фаза `test` для этого профиля недостаточна. Без профиля команда `mvn clean verify` работает как обычно и Docker не нужен.

## Сценарии

| Класс | Что проверяет |
|---|---|
| [GatewayIT](src/test/java/org/magasbook/integration/GatewayIT.java) | Health всех приложений, маршруты OpenAPI, защита API, назначение ролей и запрет внешнего доступа к introspection |
| [AuthServiceIT](src/test/java/org/magasbook/integration/AuthServiceIT.java) | Вход, ротация токенов, выход с устройств, блокировка, смена пароля и одноразовый код из письма |
| [UserServiceIT](src/test/java/org/magasbook/integration/UserServiceIT.java) | Создание профиля по событию, права владельца, адреса, избранное, предпочтения и синхронизация контактов |
| [ProductServiceIT](src/test/java/org/magasbook/integration/ProductServiceIT.java) | Фильтры каталога, права администратора, откат частичного резерва, конкуренция за последний экземпляр, повторные запросы и возврат остатков |
| [OrderServiceIT](src/test/java/org/magasbook/integration/OrderServiceIT.java) | Пересчёт корзины, проверка цен при оформлении и повторе, статусы, автоотмена через 24 часа, возврат резерва и доступность через Kafka |
| [ReviewServiceIT](src/test/java/org/magasbook/integration/ReviewServiceIT.java) | Право на отзыв после покупки, рейтинг, жалобы, редактирование и удаление |
| [NotificationServiceIT](src/test/java/org/magasbook/integration/NotificationServiceIT.java) | Доставка по доступным каналам, отмена ожидающей доставки, история и одноразовые подписки |
| [KafkaDeliveryIT](src/test/java/org/magasbook/integration/KafkaDeliveryIT.java) | Откат оформления при ошибке outbox и повторная доставка `order.completed` двум получателям |

## Изоляция и диагностика

- [MarketStack](src/test/java/org/magasbook/integration/MarketStack.java) создаёт Docker-сеть, временные ключи JWT и контейнеры с динамическими портами. Готовность приложений проверяется через `/actuator/health/readiness`. Тесты не используют тома и настройки рабочего Compose.
- Каждый сценарий создаёт собственные аккаунты и книги. Для подготовки администратора тест меняет роль в тестовой базе перед входом. Бизнес-запросы проходят через Gateway с токенами от auth-service.
- Письма остаются в Mailpit. Отправка в реальный Telegram отключена. Для Telegram проверяются создание и отмена ожидающей доставки.
- Проверки асинхронных событий ждут нужного результата через Awaitility. После завершения прогона JUnit закрывает контейнеры и сеть. Отчёты Failsafe находятся в `integration-tests/target/failsafe-reports/`.
