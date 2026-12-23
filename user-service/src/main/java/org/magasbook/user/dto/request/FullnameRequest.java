package org.magasbook.user.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FullnameRequest(@NotBlank @Size(min = 2, max = 30) String name,
        @NotBlank @Size(min = 2, max = 30) String surname) {
}
