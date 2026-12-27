package org.magasbook.user.dto.response;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.magasbook.user.model.Preferences;

public record UserResponse(UUID id, FullnameResponse fullname, String nickname, Byte age,
        List<Preferences> preferences, String email, Long telegramChatId, Set<UUID> markerIds) {
    public record FullnameResponse(String name, String surname) {
    }
}
