package org.magasbook.auth.service;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.auth.exception.InvalidRequestException;
import org.magasbook.auth.exception.ResourceNotFoundException;
import org.magasbook.auth.model.AuthAccount;
import org.magasbook.auth.repository.AuthAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AccountRoleService {
    private final AuthAccountRepository accounts;

    @Transactional
    public void assignRole(UUID caller, UUID adminId, UUID userId) {
        if (!caller.equals(adminId) || accounts.findById(caller)
                .filter(account -> "SENIOR_ADMIN".equals(account.getRole())).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only a senior administrator can change roles");
        }

        AuthAccount account = accounts.findForUpdateById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        if (!"AUTHENTICATED".equals(account.getRole()) && !"ADMIN".equals(account.getRole())) {
            throw new InvalidRequestException("The account role cannot be toggled");
        }
        account.toggleAdminRole();
    }
}
