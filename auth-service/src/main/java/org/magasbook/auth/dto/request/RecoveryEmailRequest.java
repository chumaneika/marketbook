package org.magasbook.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecoveryEmailRequest(
        @NotBlank @Size(max = 72) String currentPassword,
        @NotBlank @Email @Size(max = 255) String email) {
}
