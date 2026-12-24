package org.magasbook.auth.dto.kafka;

import java.util.UUID;

public record AccountRegisteredEvent(UUID accountId) {
}
