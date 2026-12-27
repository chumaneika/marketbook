package org.magasbook.user.dto.kafka;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public record UserContactsUpdatedEvent(UUID userUuid, long version, Set<Contact> contacts) {
    public record Contact(String channel, String destination) {
    }

    public static UserContactsUpdatedEvent from(UUID userUuid, long version, String email, Long telegramChatId) {
        var contacts = new HashSet<Contact>();
        if (email != null && !email.isBlank()) {
            contacts.add(new Contact("EMAIL", email));
        }
        if (telegramChatId != null) {
            contacts.add(new Contact("TELEGRAM", telegramChatId.toString()));
        }
        return new UserContactsUpdatedEvent(userUuid, version, Set.copyOf(contacts));
    }
}
