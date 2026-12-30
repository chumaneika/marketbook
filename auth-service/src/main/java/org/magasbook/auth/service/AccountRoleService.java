package org.magasbook.auth.service;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.auth.exception.InvalidRequestException;
import org.magasbook.auth.model.AssignableRole;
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
    public void assignRole(UUID callerAccountId, UUID adminId, UUID userId, AssignableRole role) {
        if (!callerAccountId.equals(adminId) || authPersistenceService.findAccount(callerAccountId)
                .filter(account -> "SENIOR_ADMIN".equals(account.getRole())).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only a senior administrator can change roles");
        }

        AuthAccount account = authPersistenceService.getAccountForUpdate(userId);
        if (!"AUTHENTICATED".equals(account.getRole()) && !"ADMIN".equals(account.getRole())) {
            throw new InvalidRequestException("The account role cannot be changed");
        }
        account.assignRole(role);
    }

    @Transactional
    public void blockAccount(UUID callerId, UUID accountId) {
        AuthAccount account = requireManageableAccount(callerId, accountId);
        account.setBlocked(true);
        authPersistenceService.revokeAllSessions(accountId);
    }

    @Transactional
    public void unblockAccount(UUID callerId, UUID accountId) {
        requireManageableAccount(callerId, accountId).setBlocked(false);
    }

    private AuthAccount requireManageableAccount(UUID callerId, UUID accountId) {
        AuthAccount caller = authPersistenceService.findAccount(callerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
        boolean senior = "SENIOR_ADMIN".equals(caller.getRole());
        if (caller.isBlocked() || callerId.equals(accountId) || (!senior && !"ADMIN".equals(caller.getRole()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        AuthAccount account = authPersistenceService.getAccountForUpdate(accountId);
        if ("SENIOR_ADMIN".equals(account.getRole()) || (!senior && "ADMIN".equals(account.getRole()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return account;
    }
}
