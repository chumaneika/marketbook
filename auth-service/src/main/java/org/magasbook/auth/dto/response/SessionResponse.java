package org.magasbook.auth.dto.response;

import java.time.Instant;
import java.util.UUID;

public record SessionResponse(UUID id, Instant expiresAt, boolean current) {
}
