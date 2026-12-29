package org.magasbook.auth.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Generated;

@Entity
@Table(name = "auth_accounts")
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class AuthAccount {
    @Id
    private UUID id;

    @Generated
    @Column(name = "internal_id", nullable = false, unique = true, insertable = false, updatable = false)
    private Long internalId;

    @Column(name = "phone_number", nullable = false, length = 16)
    private String phoneNumber;

    @Column(name = "password_hash", nullable = false, length = 60)
    private String passwordHash;

    @Column(nullable = false, length = 20)
    private String role;

    @Column(nullable = false)
    private boolean blocked;

    @Column(name = "recovery_email")
    private String recoveryEmail;

    @Column(name = "pending_email")
    private String pendingEmail;

    @Column(name = "verification_hash", length = 64)
    private String verificationHash;

    @Column(name = "verification_expires_at")
    private Instant verificationExpiresAt;

    @Column(name = "reset_hash", length = 64)
    private String resetHash;

    @Column(name = "reset_expires_at")
    private Instant resetExpiresAt;

    public void requestEmailVerification(String email, String hash, Instant expiresAt) {
        pendingEmail = email;
        verificationHash = hash;
        verificationExpiresAt = expiresAt;
    }

    public void verifyRecoveryEmail() {
        recoveryEmail = pendingEmail;
        clearPendingTokens();
    }

    public void requestPasswordReset(String hash, Instant expiresAt) {
        resetHash = hash;
        resetExpiresAt = expiresAt;
    }

    public void changePassword(String hash) {
        passwordHash = hash;
        clearPendingTokens();
    }

    public void setBlocked(boolean blocked) {
        this.blocked = blocked;
        if (blocked) {
            clearPendingTokens();
        }
    }

    private void clearPendingTokens() {
        pendingEmail = null;
        verificationHash = null;
        verificationExpiresAt = null;
        resetHash = null;
        resetExpiresAt = null;
    }

    public void toggleAdminRole() {
        role = switch (role) {
            case "AUTHENTICATED" -> "ADMIN";
            case "ADMIN" -> "AUTHENTICATED";
            default -> throw new IllegalStateException("Only regular accounts and administrators can change roles here");
        };
    }
}
