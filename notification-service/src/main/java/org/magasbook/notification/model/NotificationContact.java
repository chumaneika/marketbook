package org.magasbook.notification.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Embeddable
public record NotificationContact(
        @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) NotificationChannel channel,
        @Column(nullable = false) String destination) {
}
