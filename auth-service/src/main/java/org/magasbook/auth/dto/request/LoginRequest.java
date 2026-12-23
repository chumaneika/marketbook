package org.magasbook.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Pattern(regexp = PHONE_NUMBER_PATTERN) String numberPhone,
        @NotBlank @Size(max = 72) String password) {
    static final String PHONE_NUMBER_PATTERN = "(?:\\+[1-9][0-9]{6,14}|8[0-9]{10})";
}
