package org.magasbook.user.dto.request;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.magasbook.user.model.Preferences;

public record UpdatePreferencesRequest(@NotNull @Size(max = 50) List<@NotNull Preferences> preferences) {
}
