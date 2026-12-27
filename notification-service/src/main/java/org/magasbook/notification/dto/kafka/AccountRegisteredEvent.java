package org.magasbook.notification.dto.kafka;

import java.util.Objects;
import java.util.UUID;

public record AccountRegisteredEvent(UUID accountId) {
    public AccountRegisteredEvent {
        Objects.requireNonNull(accountId, "accountId");
    }
}
