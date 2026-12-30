package org.magasbook.auth.controller;

import java.security.Principal;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.magasbook.auth.model.AssignableRole;
import org.magasbook.auth.service.AccountRoleService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class AccountRoleController {
    private final AccountRoleService accountRoleService;

    @Operation(tags = "Управление аккаунтами", summary = "Заблокировать аккаунт",
            description = "ADMIN управляет обычными пользователями, SENIOR_ADMIN также управляет администраторами."
                    + " Блокировка завершает все сессии.")
    @PutMapping("/auth/accounts/{accountId}/block")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void blockAccount(Principal principal, @PathVariable UUID accountId) {
        accountRoleService.blockAccount(UUID.fromString(principal.getName()), accountId);
    }

    @Operation(tags = "Управление аккаунтами", summary = "Разблокировать аккаунт",
            description = "ADMIN управляет обычными пользователями, SENIOR_ADMIN также управляет администраторами."
                    + " Требуется новый вход.")
    @PutMapping("/auth/accounts/{accountId}/unblock")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unblockAccount(Principal principal, @PathVariable UUID accountId) {
        accountRoleService.unblockAccount(UUID.fromString(principal.getName()), accountId);
    }

    @Operation(tags = "Управление аккаунтами", summary = "Изменить роль пользователя",
            description = "Только SENIOR_ADMIN. В adminId укажите свой UUID, в role — целевую роль ADMIN"
                    + " или AUTHENTICATED. Повторный запрос сохраняет указанную роль.")
    @PutMapping("/api/v1/users/assign-role/{adminId}/{userId}")
    public void assignRole(Principal principal, @PathVariable UUID adminId, @PathVariable UUID userId,
            @RequestParam AssignableRole role) {
        accountRoleService.assignRole(UUID.fromString(principal.getName()), adminId, userId, role);
    }
}
