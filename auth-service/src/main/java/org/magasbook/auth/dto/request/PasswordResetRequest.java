package org.magasbook.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record PasswordResetRequest(
        @Schema(example = "+79991234567") @NotBlank @Pattern(regexp = LoginRequest.PHONE_NUMBER_PATTERN) String numberPhone) {
}
