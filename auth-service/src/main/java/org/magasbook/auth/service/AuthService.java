package org.magasbook.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

import org.magasbook.auth.dto.kafka.AccountRegisteredEvent;
import org.magasbook.auth.dto.response.TokenResponse;
import org.magasbook.auth.exception.InvalidRequestException;
import org.magasbook.auth.exception.PhoneAlreadyRegisteredException;
import org.magasbook.auth.model.AuthAccount;
import org.magasbook.auth.model.RefreshSession;
import org.magasbook.auth.repository.AuthAccountRepository;
import org.magasbook.auth.repository.RefreshSessionRepository;
import org.magasbook.auth.security.AccessTokenIssuer;
import org.springframework.context.ApplicationEventPublisher;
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

    private final AuthAccountRepository authAccountRepository;
    private final RefreshSessionRepository refreshSessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final AccessTokenIssuer accessTokenIssuer;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final String dummyPasswordHash;

    public AuthService(AuthAccountRepository authAccountRepository, RefreshSessionRepository refreshSessionRepository,
            PasswordEncoder passwordEncoder, AccessTokenIssuer accessTokenIssuer,
            ApplicationEventPublisher applicationEventPublisher) {
        this.authAccountRepository = authAccountRepository;
        this.refreshSessionRepository = refreshSessionRepository;
        this.passwordEncoder = passwordEncoder;
        this.accessTokenIssuer = accessTokenIssuer;
        this.applicationEventPublisher = applicationEventPublisher;
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public void register(String phoneNumber, String password) {
        if (exceedsPasswordLimit(password)) {
            throw new InvalidRequestException("Password must be at most 72 UTF-8 bytes");
        }
        UUID accountId = UUID.randomUUID();
        int insertedRows = authAccountRepository.insertAccount(accountId, normalizePhone(phoneNumber), passwordEncoder.encode(password));
        if (insertedRows == 0) {
            throw new PhoneAlreadyRegisteredException();
        }
        applicationEventPublisher.publishEvent(new AccountRegisteredEvent(accountId));
    }

    @Transactional
    public TokenResponse login(String phoneNumber, String password) {
        if (exceedsPasswordLimit(password)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid phone number or password");
        }
        AuthAccount account = authAccountRepository.findByPhoneNumber(normalizePhone(phoneNumber)).orElse(null);
        String passwordHash = account == null ? dummyPasswordHash : account.getPasswordHash();
        if (!passwordEncoder.matches(password, passwordHash) || account == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid phone number or password");
        }

        Instant now = Instant.now();
        String refreshToken = generateRefreshToken();
        refreshSessionRepository.save(new RefreshSession(account, hash(refreshToken), now.plus(REFRESH_LIFETIME)));
        return new TokenResponse(accessTokenIssuer.issue(account, now), refreshToken);
    }

    @Transactional
    public TokenResponse refresh(String refreshToken) {
        String tokenHash = hash(refreshToken);
        RefreshSession session = refreshSessionRepository.findByTokenHash(tokenHash).orElseThrow(AuthService::invalidRefreshToken);
        Instant now = Instant.now();
        if (!session.getTokenHash().equals(tokenHash) || !now.isBefore(session.getExpiresAt())) {
            throw invalidRefreshToken();
        }

        String replacement = generateRefreshToken();
        session.rotate(hash(replacement));
        return new TokenResponse(accessTokenIssuer.issue(session.getAccount(), now), replacement);
    }

    private static String normalizePhone(String phoneNumber) {
        return phoneNumber.startsWith("8") ? "+7" + phoneNumber.substring(1) : phoneNumber;
    }

    private static boolean exceedsPasswordLimit(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES;
    }

    private static String generateRefreshToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String token) {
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
