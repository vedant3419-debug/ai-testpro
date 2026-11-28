package com.aitestpro.backend.service;

import com.aitestpro.backend.domain.PasswordResetToken;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.UserRole;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Password-reset tokens are single-use and time-limited.
 */
class PasswordResetTokenRulesTest {

    @Test
    void usableUntilExpiryThenNotAfterUseOrExpiry() {
        User user = new User("u", "u@example.com", "hash", "User", UserRole.QA_TESTER);
        PasswordResetToken fresh = new PasswordResetToken(
                user, "abc", Instant.now().plus(30, ChronoUnit.MINUTES)
        );
        assertTrue(fresh.isUsable());

        fresh.markUsed();
        assertFalse(fresh.isUsable());

        PasswordResetToken expired = new PasswordResetToken(
                user, "def", Instant.now().minus(1, ChronoUnit.MINUTES)
        );
        assertFalse(expired.isUsable());
    }
}
