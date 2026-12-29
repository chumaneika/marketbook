package org.magasbook.auth.model;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthAccountTest {
    private final AuthAccount account = new AuthAccount();
    private final Instant expiresAt = Instant.now().plusSeconds(900);

    @Test
    void recoveryEmailChangesOnlyAfterVerificationAndInvalidatesPreviousReset() {
        account.requestEmailVerification("first@example.com", "first", expiresAt);
        account.verifyRecoveryEmail();
        account.requestPasswordReset("reset", expiresAt);
        account.requestEmailVerification("second@example.com", "second", expiresAt);

        assertEquals("first@example.com", account.getRecoveryEmail());
        account.verifyRecoveryEmail();

        assertEquals("second@example.com", account.getRecoveryEmail());
        assertNoPendingCodes();
    }

    @Test
    void changingPasswordInvalidatesAllPendingCodes() {
        account.requestEmailVerification("new@example.com", "verify", expiresAt);
        account.requestPasswordReset("reset", expiresAt);
        account.changePassword("new-hash");

        assertEquals("new-hash", account.getPasswordHash());
        assertNoPendingCodes();
    }

    @Test
    void blockingAnAccountDoesNotLeaveCodesUsableAfterUnblocking() {
        account.requestEmailVerification("new@example.com", "verify", expiresAt);
        account.requestPasswordReset("reset", expiresAt);
        account.setBlocked(true);
        assertTrue(account.isBlocked());
        account.setBlocked(false);

        assertNoPendingCodes();
    }

    private void assertNoPendingCodes() {
        assertNull(account.getPendingEmail());
        assertNull(account.getVerificationHash());
        assertNull(account.getVerificationExpiresAt());
        assertNull(account.getResetHash());
        assertNull(account.getResetExpiresAt());
    }
}
