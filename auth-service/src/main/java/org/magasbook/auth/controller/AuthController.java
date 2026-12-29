package org.magasbook.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.magasbook.auth.dto.request.LoginRequest;
import org.magasbook.auth.dto.request.RefreshRequest;
import org.magasbook.auth.dto.request.RegisterRequest;
import org.magasbook.auth.dto.response.TokenResponse;
import org.magasbook.auth.service.AuthService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/auth", consumes = MediaType.APPLICATION_JSON_VALUE)
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(tags = "Регистрация и вход", summary = "Создать аккаунт",
            description = "Номер в международном формате или российский номер с начальной 8. Пароль от 8 символов до"
                    + " 72 байт UTF-8.")
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request.numberPhone(), request.password());
    }

    @Operation(tags = "Регистрация и вход", summary = "Получить пару токенов",
            description = "Вставьте значение token в поле Authorize. Для обновления используйте refreshToken.")
    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return tokenResponse(authService.login(request.numberPhone(), request.password()));
    }

    @Operation(tags = "Регистрация и вход", summary = "Обновить пару токенов",
            description = "Передайте текущий refreshToken без заголовка Authorization. Сохраните оба новых токена.")
    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return tokenResponse(authService.refresh(request.refreshToken()));
    }

    private static ResponseEntity<TokenResponse> tokenResponse(TokenResponse response) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.PRAGMA, "no-cache")
                .body(response);
    }
}
