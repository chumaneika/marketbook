package org.magasbook.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import org.magasbook.auth.dto.response.SessionResponse;
import org.magasbook.auth.dto.response.TokenResponse;
import org.magasbook.auth.exception.InvalidRequestException;
import org.magasbook.auth.model.AuthAccount;
import org.magasbook.auth.model.RefreshSession;
import org.magasbook.auth.security.AccessTokenIssuer;
import org.magasbook.auth.service.persistence.AuthPersistenceService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private static final Duration REFRESH_LIFETIME = Duration.ofDays(7);
    private static final int BCRYPT_MAX_BYTES = 72;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AuthPersistenceService authPersistenceService;
    private final PasswordEncoder passwordEncoder;
    private final AccessTokenIssuer accessTokenIssuer;
    private final String dummyPasswordHash;

    public AuthService(AuthPersistenceService authPersistenceService, PasswordEncoder passwordEncoder,
            AccessTokenIssuer accessTokenIssuer) {
        this.authPersistenceService = authPersistenceService;
        this.passwordEncoder = passwordEncoder;
        this.accessTokenIssuer = accessTokenIssuer;
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public void register(String phoneNumber, String password) {
        if (exceedsPasswordLimit(password)) {
            throw new InvalidRequestException("Password must be at most 72 UTF-8 bytes");
        }
        authPersistenceService.createAccount(UUID.randomUUID(), normalizePhone(phoneNumber),
                passwordEncoder.encode(password));
    }

    @Transactional
    public TokenResponse login(String phoneNumber, String password) {
        if (exceedsPasswordLimit(password)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid phone number or password");
        }
        AuthAccount account = authPersistenceService.findByPhoneForUpdate(normalizePhone(phoneNumber)).orElse(null);
        String passwordHash = account == null ? dummyPasswordHash : account.getPasswordHash();
        if (!passwordEncoder.matches(password, passwordHash) || account == null || account.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid phone number or password");
        }

        Instant now = Instant.now();
        String refreshToken = generateToken();
        RefreshSession session = authPersistenceService.saveSession(
                new RefreshSession(account, hash(refreshToken), now.plus(REFRESH_LIFETIME)));
        return new TokenResponse(accessTokenIssuer.issue(account, session.getId(), now), refreshToken);
    }

    @Transactional
    public TokenResponse refresh(String refreshToken) {
        String tokenHash = hash(refreshToken);
        RefreshSession session = authPersistenceService.findSessionForUpdate(tokenHash)
                .orElseThrow(AuthService::invalidRefreshToken);
        Instant now = Instant.now();
        if (!session.getTokenHash().equals(tokenHash) || !now.isBefore(session.getExpiresAt())
                || session.getAccount().isBlocked()) {
            throw invalidRefreshToken();
        }

        String replacement = generateToken();
        session.rotate(hash(replacement));
        return new TokenResponse(accessTokenIssuer.issue(session.getAccount(), session.getId(), now), replacement);
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> getActiveSessions(UUID accountId, UUID currentSessionId) {
        return authPersistenceService.getActiveSessions(accountId).stream()
                .map(session -> new SessionResponse(session.getId(), session.getExpiresAt(),
                        session.getId().equals(currentSessionId)))
                .toList();
    }

    @Transactional
    public void logout(UUID accountId, UUID sessionId) {
        authPersistenceService.revokeSession(accountId, sessionId);
    }

    @Transactional
    public void logoutAllDevices(UUID accountId) {
        authPersistenceService.getAccountForUpdate(accountId);
        authPersistenceService.revokeAllSessions(accountId);
    }

    @Transactional
    public void changePassword(UUID accountId, String currentPassword, String newPassword) {
        AuthAccount account = authPersistenceService.getAccountForUpdate(accountId);
        requireCurrentPassword(account, currentPassword);
        replacePassword(account, newPassword);
    }

    void requireCurrentPassword(AuthAccount account, String password) {
        if (account.isBlocked() || exceedsPasswordLimit(password)
                || !passwordEncoder.matches(password, account.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid password");
        }
    }

    void replacePassword(AuthAccount account, String password) {
        if (exceedsPasswordLimit(password)) {
            throw new InvalidRequestException("Password must be at most 72 UTF-8 bytes");
        }
        account.changePassword(passwordEncoder.encode(password));
        authPersistenceService.revokeAllSessions(account.getId());
    }

    static String normalizePhone(String phoneNumber) {
        return phoneNumber.startsWith("8") ? "+7" + phoneNumber.substring(1) : phoneNumber;
    }

    private static boolean exceedsPasswordLimit(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES;
    }

    static String generateToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 provider is unavailable", e);
        }
    }

    private static ResponseStatusException invalidRefreshToken() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired refresh token");
    }
}
