package org.magasbook.auth.service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.auth.dto.request.RecoveryEmailRequest;
import org.magasbook.auth.exception.InvalidRequestException;
import org.magasbook.auth.model.AuthAccount;
import org.magasbook.auth.service.persistence.AuthPersistenceService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class PasswordRecoveryService {
    private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(15);
    private static final Duration RESEND_DELAY = Duration.ofMinutes(1);

    private final AuthPersistenceService authPersistenceService;
    private final AuthService authService;
    private final RecoveryMailSender recoveryMailSender;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void requestEmailVerification(UUID accountId, RecoveryEmailRequest request) {
        recoveryMailSender.requireConfigured();
        AuthAccount account = authPersistenceService.getAccountForUpdate(accountId);
        authService.requireCurrentPassword(account, request.currentPassword());
        Instant now = Instant.now();
        if (recentlyRequested(account.getVerificationExpiresAt(), now)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        }
        String token = AuthService.generateToken();
        account.requestEmailVerification(request.email(), AuthService.hash(token), now.plus(TOKEN_LIFETIME));
        eventPublisher.publishEvent(new RecoveryMailSender.Mail(request.email(), "Подтверждение почты", token));
    }

    @Transactional
    public void verifyRecoveryEmail(UUID accountId, String token) {
        AuthAccount account = authPersistenceService.getAccountForUpdate(accountId);
        if (account.isBlocked() || !AuthService.hash(token).equals(account.getVerificationHash())
                || !Instant.now().isBefore(account.getVerificationExpiresAt())) {
            throw invalidToken();
        }
        account.verifyRecoveryEmail();
    }

    @Transactional
    public void requestPasswordReset(String phoneNumber) {
        recoveryMailSender.requireConfigured();
        AuthAccount account = authPersistenceService.findByPhoneForUpdate(AuthService.normalizePhone(phoneNumber))
                .orElse(null);
        Instant now = Instant.now();
        if (account == null || account.isBlocked() || account.getRecoveryEmail() == null
                || recentlyRequested(account.getResetExpiresAt(), now)) {
            return;
        }
        String token = AuthService.generateToken();
        account.requestPasswordReset(AuthService.hash(token), now.plus(TOKEN_LIFETIME));
        eventPublisher.publishEvent(new RecoveryMailSender.Mail(account.getRecoveryEmail(), "Сброс пароля", token));
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        AuthAccount account = authPersistenceService.findByResetHashForUpdate(AuthService.hash(token))
                .orElseThrow(PasswordRecoveryService::invalidToken);
        if (account.isBlocked() || !Instant.now().isBefore(account.getResetExpiresAt())) {
            throw invalidToken();
        }
        authService.replacePassword(account, newPassword);
    }

    private static boolean recentlyRequested(Instant expiresAt, Instant now) {
        return expiresAt != null && now.isBefore(expiresAt.minus(TOKEN_LIFETIME).plus(RESEND_DELAY));
    }

    private static InvalidRequestException invalidToken() {
        return new InvalidRequestException("Invalid or expired token");
    }
}
