# kafka-support

[Общая библиотека Book Market](../README.md#kafka-transactional-outbox-и-polling-publisher) для доставки событий через Kafka. Подключается как Maven-зависимость. Отдельный процесс, порт и база ей не нужны.

## Публикация

Бизнес-сервис сохраняет событие в локальной таблице outbox в той же транзакции, что и изменение данных. Публикатор по расписанию вызывает [OutboxRelay.publishPending](src/main/java/org/magasbook/messaging/OutboxRelay.java), передавая операции выбора строки с блокировкой и удаления по ID.

За один опрос обрабатывается до 50 событий. Для каждой строки открывается отдельная транзакция. После подтверждения Kafka запись удаляется. При откате возможна повторная публикация с тем же заголовком `event-id`, состоящим из ключа и ID записи.

Пример подключения — [OrderEventPublisher](../order-service/src/main/java/org/magasbook/order/kafka/publisher/OrderEventPublisher.java).

## Приём

[EventInbox.process](src/main/java/org/magasbook/messaging/EventInbox.java) сохраняет пару `(topic, event_id)` в таблице `processed_events` получателя и запускает обработчик в той же транзакции. Для старых событий без заголовка используются партиция и смещение. При повторе обработчик пропускается.

[InboxErrorHandler](src/main/java/org/magasbook/messaging/InboxErrorHandler.java) повторяет обработку при временных ошибках БД с паузой в секунду. Защита от повторов распространяется на изменения в локальной БД. Внешняя отправка письма или сообщения может повториться после сбоя.

## Сборка

Выполните из корня проекта `mvn -pl kafka-support -am verify`. [Тесты](src/test/java/org/magasbook/messaging/MessagingTest.java) используют H2 и Kafka MockProducer. Если сервис открыт в IDE отдельно, установите библиотеку в локальный Maven-репозиторий командой `mvn -pl kafka-support -am install`.
