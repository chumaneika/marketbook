package org.magasbook.notification.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

import org.magasbook.notification.model.NotificationType;

public record NotificationResponse(UUID id, NotificationType type, String title, String message,
        LocalDateTime createdAt) {
}
