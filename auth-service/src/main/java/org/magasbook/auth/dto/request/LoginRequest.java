package org.magasbook.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @Schema(example = "+79991234567") @NotBlank @Pattern(regexp = PHONE_NUMBER_PATTERN) String numberPhone,
        @Schema(example = "demo-password-123") @NotBlank @Size(max = 72) String password) {
    static final String PHONE_NUMBER_PATTERN = "(?:\\+[1-9][0-9]{6,14}|8[0-9]{10})";
}
