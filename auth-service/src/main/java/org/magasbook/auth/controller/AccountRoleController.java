package org.magasbook.auth.controller;

import java.security.Principal;
import java.util.UUID;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.magasbook.auth.service.AccountRoleService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class AccountRoleController {
    private final AccountRoleService accountRoleService;

    @PutMapping("/api/v1/users/assign-role/{adminId}/{userId}")
    public void assignRole(Principal principal, @PathVariable UUID adminId, @PathVariable UUID userId) {
        accountRoleService.assignRole(UUID.fromString(principal.getName()), adminId, userId);
    }
}
