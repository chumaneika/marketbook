# API Gateway

Единая точка входа для клиентов Book Market на Spring Cloud Gateway. Локальный адрес — [http://localhost:8080](http://localhost:8080). Собственной базы и обработчиков Kafka у шлюза нет.

[Проект](../README.md) · [Диаграмма](diagram.puml) · [Маршруты](src/main/java/org/magasbook/GatewayRoutes.java) · [Доступ](src/main/java/org/magasbook/gateway/security/SecurityConfig.java)

## Маршруты

| Путь | Сервис | Адрес назначения | OpenAPI |
|---|---|---|---|
| `/auth/**`, `/api/v1/users/assign-role/**` | [auth](../auth-service/README.md) | `SERVICES_AUTH` | `/openapi/auth` |
| `/api/v1/users/**` | [user](../user-service/README.md) | `SERVICES_USER` | `/openapi/user` |
| `/api/v1/orders/**` | [order](../order-service/README.md) | `SERVICES_ORDER` | `/openapi/order` |
| `/api/v1/products/**` | [product](../product-service/README.md) | `SERVICES_PRODUCT` | `/openapi/product` |
| `/api/v1/review/**` | [review](../review-service/README.md) | `SERVICES_REVIEW` | `/openapi/review` |
| `/api/v1/notifications/**` | [notification](../notification-service/README.md) | `SERVICES_NOTIFICATION` | `/openapi/notification` |

Маршрут назначения ролей проверяется раньше общего маршрута пользователей. Swagger UI получает спецификации сервисов через соответствующие маршруты `/openapi/*`.

## Доступ

Регистрация, вход, обновление токенов, запрос сброса пароля и сброс доступны без токена. Для остальных бизнес-запросов передавайте `Authorization: Bearer <token>`. Gateway проверяет токен в auth-service по адресу `AUTH_INTROSPECTION_URI` с общим секретом `AUTH_INTROSPECTION_SECRET`. Внешние запросы к `/internal/**` запрещены.

## Проверка

После [запуска проекта](../README.md#быстрый-старт) откройте [Swagger UI](http://localhost:8080/swagger-ui.html). Для проверки шлюза и маршрута к каталогу выполните два запроса.

```sh
curl -fsS http://localhost:8080/actuator/health/readiness
curl -fsS http://localhost:8080/openapi/product
```

Первый запрос проверяет готовность самого Gateway. Второй получает спецификацию от product-service. Если шлюз готов, но спецификация недоступна, проверьте `docker compose ps` и `docker compose logs api-gateway product-service`.
