package com.pennytracker.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;

public class PasswordHasherTest {

    private static final String PASSWORD = "contraseña-123";

    @Test
    public void derive_matchesPublishedTestVector() {
        byte[] key = PasswordHasher.derive("password", "salt".getBytes(StandardCharsets.UTF_8), 4096);

        assertEquals("c5e478d59288c841aa530db6845c4c8d962893a001ce4e11a4963873aa98134a",
                String.format("%064x", new BigInteger(1, key)));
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
}
