package org.magasbook.auth.service;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.auth.exception.InvalidRequestException;
import org.magasbook.auth.model.AuthAccount;
import org.magasbook.auth.service.persistence.AuthPersistenceService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AccountRoleService {
    private final AuthPersistenceService authPersistenceService;

    @Transactional
    public void assignRole(UUID callerAccountId, UUID adminId, UUID userId) {
        if (!callerAccountId.equals(adminId) || authPersistenceService.findAccount(callerAccountId)
                .filter(account -> "SENIOR_ADMIN".equals(account.getRole())).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only a senior administrator can change roles");
        }

        AuthAccount account = authPersistenceService.getAccountForUpdate(userId);
        if (!"AUTHENTICATED".equals(account.getRole()) && !"ADMIN".equals(account.getRole())) {
            throw new InvalidRequestException("The account role cannot be toggled");
        }
        account.toggleAdminRole();
    }
}
