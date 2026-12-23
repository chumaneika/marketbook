package org.magasbook.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Pattern(regexp = LoginRequest.PHONE_NUMBER_PATTERN) String numberPhone,
        @NotBlank @Size(min = 8, max = 72) String password) {
}
