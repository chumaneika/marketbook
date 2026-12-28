package org.magasbook.auth.service.persistence;

import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.auth.exception.PhoneAlreadyRegisteredException;
import org.magasbook.auth.exception.ResourceNotFoundException;
import org.magasbook.auth.model.AuthAccount;
import org.magasbook.auth.model.RefreshSession;
import org.magasbook.auth.repository.AccountOutboxRepository;
import org.magasbook.auth.repository.AuthAccountRepository;
import org.magasbook.auth.repository.RefreshSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class AuthPersistenceService {
    private final AuthAccountRepository authAccountRepository;
    private final RefreshSessionRepository refreshSessionRepository;
    private final AccountOutboxRepository accountOutboxRepository;

    public void createAccount(UUID accountId, String phoneNumber, String passwordHash) {
        if (authAccountRepository.insertAccount(accountId, phoneNumber, passwordHash) == 0) {
            throw new PhoneAlreadyRegisteredException();
        }
        accountOutboxRepository.enqueue(accountId);
    }

    public Optional<AuthAccount> findAccountByPhone(String phoneNumber) {
        return authAccountRepository.findByPhoneNumber(phoneNumber);
    }

    public Optional<AuthAccount> findAccount(UUID accountId) {
        return authAccountRepository.findById(accountId);
    }

    public AuthAccount getAccountForUpdate(UUID accountId) {
        return authAccountRepository.findForUpdateById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
    }

    public void saveSession(RefreshSession session) {
        refreshSessionRepository.save(session);
    }

    public Optional<RefreshSession> findSessionForUpdate(String tokenHash) {
        return refreshSessionRepository.findByTokenHash(tokenHash);
    }
}
