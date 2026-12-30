package com.pennytracker.utils;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Same checks as the unit tests, but against Android's own crypto providers. */
@RunWith(AndroidJUnit4.class)
public class PasswordHasherDeviceTest {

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

    private static byte[] utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static String hex(byte[] bytes) {
        return String.format("%064x", new BigInteger(1, bytes));
    }
}
