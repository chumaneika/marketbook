package org.magasbook.user.dto.request;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.magasbook.user.model.Preferences;

public record UpdateUserRequest(
        @NotNull UUID id,
        @NotNull @Valid FullnameRequest fullname,
        @NotBlank @Size(min = 5, max = 25) String nickname,
        @NotNull @Min(14) @Max(120) Byte age,
        @Size(max = 50) List<@NotNull Preferences> preferences,
        @Email @Size(min = 1, max = 255) String email) {
}
