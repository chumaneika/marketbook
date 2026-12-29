package org.magasbook.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record PasswordResetRequest(@NotBlank @Pattern(regexp = LoginRequest.PHONE_NUMBER_PATTERN) String numberPhone) {
}
