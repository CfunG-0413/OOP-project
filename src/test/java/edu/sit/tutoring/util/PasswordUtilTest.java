package edu.sit.tutoring.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Base64;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * What matters about the stored pair (A11, NFR-07): the same password with two salts gives
 * two different hashes, the right password verifies, a wrong one does not, and corrupt
 * stored text fails the login instead of throwing at it.
 */
class PasswordUtilTest {

    private static final String PASSWORD = "Sit#2026!pass";
    private static final char[] ATTEMPT = PASSWORD.toCharArray();

    private String salt;
    private String hash;

    @BeforeEach
    void freshCredentials() {
        salt = PasswordUtil.newSaltBase64();
        hash = PasswordUtil.hash(ATTEMPT, salt);
    }

    @Test
    void saltIsSixteenBytesAndDifferentEveryTime() {
        assertEquals(PasswordUtil.SALT_BYTES, PasswordUtil.newSalt().length);
        assertNotEquals(PasswordUtil.newSaltBase64(), PasswordUtil.newSaltBase64());
    }

    @Test
    void samePasswordWithDifferentSaltsGivesDifferentHashes() {
        assertNotEquals(hash, PasswordUtil.hash(ATTEMPT, PasswordUtil.newSaltBase64()));
    }

    @Test
    void samePasswordAndSaltIsReproducible() {
        assertEquals(hash, PasswordUtil.hash(ATTEMPT, salt));
    }

    @Test
    void hashIsA256BitKeyInBase64AndNotThePassword() {
        assertEquals(PasswordUtil.KEY_LENGTH_BITS / 8, Base64.getDecoder().decode(hash).length);
        assertNotEquals(PASSWORD, hash);
        assertFalse(hash.contains("2026"));
    }

    @Test
    void verifyAcceptsTheRightPassword() {
        assertTrue(PasswordUtil.verify(ATTEMPT, salt, hash));
    }

    @Test
    void verifyRejectsAWrongPassword() {
        assertFalse(PasswordUtil.verify("Sit#2026!pasS".toCharArray(), salt, hash));
        assertFalse(PasswordUtil.verify("".toCharArray(), salt, hash));
    }

    @Test
    void verifyRejectsCorruptStoredMaterialInsteadOfThrowing() {
        assertFalse(PasswordUtil.verify(ATTEMPT, salt, "not base64!!"));
        assertFalse(PasswordUtil.verify(ATTEMPT, "not base64!!", hash));
        assertFalse(PasswordUtil.verify(ATTEMPT, "", ""));
        assertFalse(PasswordUtil.verify(null, salt, hash));
    }
}
