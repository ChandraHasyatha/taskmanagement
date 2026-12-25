package com.growfin.taskmanager.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import javax.crypto.SecretKeyFactory;
import java.security.NoSuchAlgorithmException;

class PasswordServiceTest {
    private final PasswordService passwords = new PasswordService();

    @Test
    void hashesAndChecksPasswords() {
        String hash = passwords.hash("safe-password-123");
        assertNotEquals("safe-password-123", hash);
        assertTrue(passwords.matches("safe-password-123", hash));
        assertFalse(passwords.matches("incorrect-password", hash));
    }

    @Test
    void safelyRejectsMalformedHashes() {
        assertFalse(passwords.matches("password", "bad"));
        assertFalse(passwords.matches("password", "pbkdf2$bad$abc$def"));
        assertFalse(passwords.matches("password", "pbkdf2$1$abc$def"));
        assertFalse(passwords.matches("password", "other$210000$abc$def"));
        assertFalse(passwords.matches("password", "pbkdf2$1000001$abc$def"));
    }

    @Test
    void reportsUnavailableCryptoProvider() {
        try (var crypto = org.mockito.Mockito.mockStatic(SecretKeyFactory.class)) {
            crypto.when(() -> SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256"))
                    .thenThrow(new NoSuchAlgorithmException("missing provider"));
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> passwords.hash("safe-password-123"));
            assertEquals("Password hashing unavailable", error.getMessage());
        }
    }
}
