package org.magasbook.auth.controller;

import java.security.Principal;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.magasbook.auth.dto.request.PasswordResetRequest;
import org.magasbook.auth.dto.request.RecoveryEmailRequest;
import org.magasbook.auth.dto.request.ResetPasswordRequest;
import org.magasbook.auth.dto.request.VerifyEmailRequest;
import org.magasbook.auth.service.PasswordRecoveryService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class PasswordRecoveryController {
    private final PasswordRecoveryService passwordRecoveryService;

    @Operation(tags = "Восстановление доступа", summary = "Привязать почту для восстановления",
            description = "На указанный адрес придёт одноразовый код. Почта для уведомлений задаётся отдельно в"
                    + " профиле.")
    @PostMapping("/recovery-email")
    @SecurityRequirement(name = "bearerAuth")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void requestEmailVerification(Principal principal, @Valid @RequestBody RecoveryEmailRequest request) {
        passwordRecoveryService.requestEmailVerification(UUID.fromString(principal.getName()), request);
    }

    @Operation(tags = "Восстановление доступа", summary = "Подтвердить адрес почты",
            description = "Передайте в поле token код из письма. Он действует 15 минут.")
    @PostMapping("/recovery-email/verify")
    @SecurityRequirement(name = "bearerAuth")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verifyRecoveryEmail(Principal principal, @Valid @RequestBody VerifyEmailRequest request) {
        passwordRecoveryService.verifyRecoveryEmail(UUID.fromString(principal.getName()), request.token());
    }

    @Operation(tags = "Восстановление доступа", summary = "Запросить сброс пароля",
            description = "Код придёт на подтверждённую почту. Ответ 202 не раскрывает, зарегистрирован ли номер.")
    @PostMapping("/request-password-reset")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void requestPasswordReset(@Valid @RequestBody PasswordResetRequest request) {
        passwordRecoveryService.requestPasswordReset(request.numberPhone());
    }

    @Operation(tags = "Восстановление доступа", summary = "Установить новый пароль по коду из письма",
            description = "Одноразовый код действует 15 минут. Сброс завершает все сессии.")
    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordRecoveryService.resetPassword(request.token(), request.newPassword());
    }
}
