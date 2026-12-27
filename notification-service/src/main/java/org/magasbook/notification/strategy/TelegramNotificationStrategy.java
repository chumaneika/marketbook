package org.magasbook.notification.strategy;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

import org.magasbook.notification.exception.NotificationDeliveryException;
import org.magasbook.notification.model.NotificationChannel;
import org.magasbook.notification.model.NotificationEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

@Component
@ConditionalOnProperty(name = "app.telegram.enabled", havingValue = "true")
public class TelegramNotificationStrategy implements NotificationStrategy {
    private final RestClient restClient;
    private final URI sendMessageUri;

    public TelegramNotificationStrategy(@Value("${app.telegram.bot-token}") String token,
                                        @Value("${app.telegram.base-url:https://api.telegram.org}") String baseUrl) {
        Assert.isTrue(token.matches("[0-9]+:[A-Za-z0-9_-]+"), "Set a valid TELEGRAM_BOT_TOKEN");
        sendMessageUri = URI.create(baseUrl).resolve("/bot" + token + "/sendMessage");
        var httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        var requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.TELEGRAM;
    }

    @Override
    public void send(NotificationEntity entity, String destination) {
        String text = entity.getTitle() + "\n\n" + entity.getMessage();
        restClient.post().uri(sendMessageUri)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("chat_id", Long.parseLong(destination), "text", text))
                .exchange((request, response) -> {
                    var status = response.getStatusCode();
                    JsonNode body = response.bodyTo(JsonNode.class);
                    if (body == null || !status.is2xxSuccessful() || !body.path("ok").asBoolean(false)) {
                        int retryAfter = body == null ? 0 : body.path("parameters").path("retry_after").asInt(0);
                        throw new NotificationDeliveryException("Telegram rejected sendMessage (HTTP "
                                + status.value() + ")", retryAfter);
                    }
                    return null;
                });
    }
}
