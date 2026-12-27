package edu.sit.tutoring.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Hashes passwords with PBKDF2 and a random salt. The plain password is never stored. */
public final class PasswordUtil {

    public static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    public static final int ITERATIONS = 120_000;
    public static final int KEY_LENGTH_BITS = 256;
    public static final int SALT_BYTES = 16;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder ENCODER = Base64.getEncoder();
    private static final Base64.Decoder DECODER = Base64.getDecoder();

    private PasswordUtil() {
    }

    public static byte[] newSalt() {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return salt;
    }

    public static String newSaltBase64() {
        return ENCODER.encodeToString(newSalt());
    }

    public static String hash(char[] password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            return ENCODER.encodeToString(factory.generateSecret(spec).getEncoded());
        } catch (NoSuchAlgorithmException | InvalidKeySpecException cause) {
            throw new IllegalStateException("Cannot derive a " + ALGORITHM + " hash", cause);
        } finally {
            spec.clearPassword();
        }
    }

    public static String hash(char[] password, String saltBase64) {
        return hash(password, DECODER.decode(saltBase64));
    }

    public static boolean verify(char[] attempt, String saltBase64, String hashBase64) {
        if (attempt == null || saltBase64 == null || hashBase64 == null) {
            return false;
        }
        try {
            byte[] salt = DECODER.decode(saltBase64);
            byte[] expected = DECODER.decode(hashBase64);
            byte[] actual = DECODER.decode(hash(attempt, salt));
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException corruptOrEmpty) {
            return false;
        }
    }
}
