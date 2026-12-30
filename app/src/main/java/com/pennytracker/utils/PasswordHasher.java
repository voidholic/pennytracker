package com.pennytracker.utils;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Hashes passwords with PBKDF2-HMAC-SHA256 and a random salt per user.
 *
 * <p>Stored format: {@code pbkdf2_sha256$iterations$salt$hash} (salt and hash in Base64).
 * Any other stored value is a plain-text password written by an older version of the app.
 */
public final class PasswordHasher {

    /**
     * OWASP's recommendation for PBKDF2-HMAC-SHA256. Each hash stores its own count, so hashes
     * made with fewer iterations keep working and are upgraded at the next login.
     */
    static final int ITERATIONS = 600_000;

    private static final String ALGORITHM = "HmacSHA256";
    private static final String PREFIX = "pbkdf2_sha256";
    private static final int SALT_BYTES = 16;
    private static final byte[] FIRST_BLOCK = {0, 0, 0, 1};
    private static final Pattern FORMAT = Pattern.compile(
            PREFIX + "\\$([1-9][0-9]{0,8})\\$([A-Za-z0-9+/]{22}==)\\$([A-Za-z0-9+/]{43}=)");

    private PasswordHasher() {
    }

    public static String hash(String password) {
        return hash(password, ITERATIONS);
    }

    static String hash(String password, int iterations) {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        Base64.Encoder encoder = Base64.getEncoder();
        return PREFIX + "$" + iterations
                + "$" + encoder.encodeToString(salt)
                + "$" + encoder.encodeToString(derive(password, salt, iterations));
    }

    /** Checks a password against a stored hash, or against a legacy plain-text value. */
    public static boolean verify(String password, String stored) {
        Matcher matcher = FORMAT.matcher(stored);
        if (!matcher.matches()) {
            return MessageDigest.isEqual(
                    password.getBytes(StandardCharsets.UTF_8),
                    stored.getBytes(StandardCharsets.UTF_8));
        }
        int iterations = Integer.parseInt(matcher.group(1));
        byte[] salt = Base64.getDecoder().decode(matcher.group(2));
        byte[] expected = Base64.getDecoder().decode(matcher.group(3));
        return MessageDigest.isEqual(expected, derive(password, salt, iterations));
    }

    /** True for legacy plain-text values and for hashes made with fewer iterations. */
    public static boolean needsRehash(String stored) {
        Matcher matcher = FORMAT.matcher(stored);
        return !matcher.matches() || Integer.parseInt(matcher.group(1)) < ITERATIONS;
    }

    /**
     * PBKDF2 (RFC 8018) for a single 32-byte block, the size of an HMAC-SHA256 output.
     *
     * <p>Written on top of {@link Mac} because Android's SecretKeyFactory runs PBKDF2 in Java,
     * while its Mac is native. Both give the same result.
     */
    static byte[] derive(String password, byte[] salt, int iterations) {
        try {
            byte[] key = password.getBytes(StandardCharsets.UTF_8);
            Mac mac = Mac.getInstance(ALGORITHM);
            // SecretKeySpec rejects empty keys; HMAC pads with zeros, so this one is equivalent
            mac.init(new SecretKeySpec(key.length == 0 ? new byte[1] : key, ALGORITHM));

            mac.update(salt);
            mac.update(FIRST_BLOCK);
            byte[] block = mac.doFinal();
            byte[] result = block.clone();
            for (int i = 1; i < iterations; i++) {
                block = mac.doFinal(block);
                for (int j = 0; j < result.length; j++) {
                    result[j] ^= block[j];
                }
            }
            return result;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(ALGORITHM + " is not available", e);
        }
    }
}
