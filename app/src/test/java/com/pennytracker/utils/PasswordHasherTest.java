package com.pennytracker.utils;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PasswordHasherTest {

    private static final String PASSWORD = "contraseña-123";

    /** RFC 7914, section 11. The vectors are 64 bytes long; the first 32 are the first block. */
    @Test
    public void derive_matchesRfc7914Vectors() {
        assertEquals("55ac046e56e3089fec1691c22544b605f94185216dde0465e68b9d57c20dacbc",
                hex(PasswordHasher.derive("passwd", utf8("salt"), 1)));
        assertEquals("4ddcd8f60b98be21830cee5ef22701f9641a4418d04c0414aeff08876b34ab56",
                hex(PasswordHasher.derive("Password", utf8("NaCl"), 80_000)));
    }

    @Test
    public void derive_matchesSecretKeyFactory() throws Exception {
        String longerThanAnHmacBlock = String.join("", Collections.nCopies(10, "contraseña-"));
        for (String password : new String[]{"a", "demo12345", "contraseña-123", "clave 🔐", longerThanAnHmacBlock}) {
            byte[] expected = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(new PBEKeySpec(password.toCharArray(), utf8("0123456789abcdef"), 1000, 256))
                    .getEncoded();

            assertArrayEquals(password, expected,
                    PasswordHasher.derive(password, utf8("0123456789abcdef"), 1000));
        }
    }

    @Test
    public void verify_handlesAnEmptyPasswordHash() {
        String stored = PasswordHasher.hash("", 1000);

        assertTrue(PasswordHasher.verify("", stored));
        assertFalse(PasswordHasher.verify("a", stored));
    }

    @Test
    public void hash_neverContainsThePasswordAndUsesTheConfiguredIterations() {
        String stored = PasswordHasher.hash(PASSWORD);

        assertFalse(stored.contains(PASSWORD));
        assertTrue(stored.startsWith("pbkdf2_sha256$" + PasswordHasher.ITERATIONS + "$"));
        assertFalse(PasswordHasher.needsRehash(stored));
    }

    @Test
    public void hash_usesARandomSaltPerUser() {
        assertNotEquals(PasswordHasher.hash(PASSWORD, 1000), PasswordHasher.hash(PASSWORD, 1000));
    }

    @Test
    public void verify_acceptsOnlyTheRightPassword() {
        String stored = PasswordHasher.hash(PASSWORD, 1000);

        assertTrue(PasswordHasher.verify(PASSWORD, stored));
        assertFalse(PasswordHasher.verify("contraseña-124", stored));
        assertFalse(PasswordHasher.verify("", stored));
    }

    @Test
    public void verify_doesNotAcceptTheStoredHashAsAPassword() {
        String stored = PasswordHasher.hash(PASSWORD, 1000);

        assertFalse(PasswordHasher.verify(stored, stored));
    }

    @Test
    public void migration_legacyPlainTextIsVerifiedAndFlaggedForRehash() {
        assertTrue(PasswordHasher.verify(PASSWORD, PASSWORD));
        assertFalse(PasswordHasher.verify("otra", PASSWORD));
        assertTrue(PasswordHasher.needsRehash(PASSWORD));
    }

    @Test
    public void migration_hashWithFewerIterationsIsFlaggedForRehash() {
        assertTrue(PasswordHasher.needsRehash(PasswordHasher.hash(PASSWORD, 1000)));
    }

    @Test
    public void migration_500kHashStillWorksAndIsUpgraded() {
        String stored = PasswordHasher.hash(PASSWORD, 500_000);

        assertTrue(PasswordHasher.verify(PASSWORD, stored));
        assertTrue(PasswordHasher.needsRehash(stored));
        assertFalse(PasswordHasher.needsRehash(PasswordHasher.hash(PASSWORD)));
    }

    private static byte[] utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static String hex(byte[] bytes) {
        return String.format("%064x", new BigInteger(1, bytes));
    }
}
