package org.magasbook.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @Schema(example = "+79991234567") @NotBlank @Pattern(regexp = LoginRequest.PHONE_NUMBER_PATTERN) String numberPhone,
        @Schema(example = "demo-password-123") @NotBlank @Size(min = 8, max = 72) String password) {
}
