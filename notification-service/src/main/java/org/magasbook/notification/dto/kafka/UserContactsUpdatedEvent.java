package org.magasbook.notification.dto.kafka;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.magasbook.notification.model.NotificationChannel;
import org.magasbook.notification.model.NotificationContact;

public record UserContactsUpdatedEvent(UUID userUuid, long version, Set<NotificationContact> contacts) {
    public UserContactsUpdatedEvent {
        Objects.requireNonNull(userUuid, "userUuid");
        if (version <= 0) {
            throw new IllegalArgumentException("Expected a positive contacts version");
        }
        contacts = Set.copyOf(contacts);
        var channels = EnumSet.noneOf(NotificationChannel.class);
        for (var contact : contacts) {
            String address = contact.destination();
            if (address == null || address.isBlank() || address.length() > 255
                    || address.contains("\r") || address.contains("\n") || !channels.add(contact.channel())) {
                throw new IllegalArgumentException("Expected one valid destination per channel");
            }
        }
    }
}
