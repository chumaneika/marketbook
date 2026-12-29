package org.magasbook.user.controller;

import java.security.Principal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.magasbook.user.dto.request.AddAddressRequest;
import org.magasbook.user.dto.request.CreateUserRequest;
import org.magasbook.user.dto.request.UpdatePreferencesRequest;
import org.magasbook.user.dto.request.UpdateUserRequest;
import org.magasbook.user.dto.response.AddressResponse;
import org.magasbook.user.dto.response.UserResponse;
import org.magasbook.user.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(tags = "Профиль", summary = "Заполнить профиль после регистрации")
    @PostMapping("/create")
    public UserResponse createProfile(Principal principal, @Valid @RequestBody CreateUserRequest request) {
        return userService.createProfile(UUID.fromString(principal.getName()), request);
    }

    @Operation(tags = "Профиль", summary = "Получить свой профиль по UUID")
    @GetMapping("/{id}")
    public UserResponse getProfile(Principal principal, @PathVariable("id") UUID accountId) {
        return userService.getProfile(UUID.fromString(principal.getName()), accountId);
    }

    @Operation(tags = "Профиль", summary = "Обновить профиль",
            description = "Пропущенные email и telegramChatId сохраняются. Явное значение null удаляет"
                    + " соответствующий контакт.")
    @PutMapping("/update-user")
    public void updateProfile(Principal principal, @Valid @RequestBody UpdateUserRequest request) {
        userService.updateProfile(UUID.fromString(principal.getName()), request);
    }

    @Operation(tags = "Профиль", summary = "Получить свой профиль")
    @GetMapping("/me")
    public UserResponse getCurrentUser(Principal principal) {
        return userService.getCurrentUser(UUID.fromString(principal.getName()));
    }

    @Operation(tags = "Профиль", summary = "Удалить профиль",
            description = "Удаляет адреса, избранное, предпочтения и контакты для уведомлений. Аккаунт остаётся"
                    + " активным.")
    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProfile(Principal principal) {
        userService.deleteProfile(UUID.fromString(principal.getName()));
    }

    @Operation(tags = "Профиль", summary = "Заменить предпочтения",
            description = "Пустой список очищает предпочтения.")
    @PutMapping("/me/preferences")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updatePreferences(Principal principal, @Valid @RequestBody UpdatePreferencesRequest request) {
        userService.updatePreferences(UUID.fromString(principal.getName()), request);
    }

    @Operation(tags = "Избранное", summary = "Получить UUID избранных книг")
    @GetMapping("/me/favorites")
    public Set<UUID> getFavorites(Principal principal) {
        return userService.getFavorites(UUID.fromString(principal.getName()));
    }

    @Operation(tags = "Избранное", summary = "Добавить книгу в избранное")
    @PutMapping("/me/favorites/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addToFavorites(Principal principal, @PathVariable UUID productId) {
        userService.addToFavorites(UUID.fromString(principal.getName()), productId);
    }

    @Operation(tags = "Избранное", summary = "Убрать книгу из избранного")
    @DeleteMapping("/me/favorites/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFromFavorites(Principal principal, @PathVariable UUID productId) {
        userService.removeFromFavorites(UUID.fromString(principal.getName()), productId);
    }

    @Operation(tags = "Адреса доставки", summary = "Получить мои адреса")
    @GetMapping("/me/addresses")
    public List<AddressResponse> getAddresses(Principal principal) {
        return userService.getAddresses(UUID.fromString(principal.getName()));
    }

    @Operation(tags = "Адреса доставки", summary = "Добавить адрес доставки")
    @PostMapping("/me/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressResponse addAddress(Principal principal, @Valid @RequestBody AddAddressRequest request) {
        return userService.addAddress(UUID.fromString(principal.getName()), request);
    }

    @Operation(tags = "Адреса доставки", summary = "Удалить адрес доставки")
    @DeleteMapping("/me/addresses/{addressId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeAddress(Principal principal, @PathVariable UUID addressId) {
        userService.removeAddress(UUID.fromString(principal.getName()), addressId);
    }
}
