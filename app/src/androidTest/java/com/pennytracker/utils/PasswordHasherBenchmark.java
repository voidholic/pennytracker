package com.pennytracker.utils;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assume.assumeTrue;

import android.os.Bundle;
import android.os.SystemClock;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;

import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Compares {@link PasswordHasher#derive} with the platform's SecretKeyFactory.
 *
 * <p>Slow, so it only runs on request: {@code -e benchmark true}. Use an idle device.
 */
@RunWith(AndroidJUnit4.class)
public class PasswordHasherBenchmark {

    private static final String PASSWORD = "contraseña-123";
    private static final byte[] SALT = "0123456789abcdef".getBytes(StandardCharsets.UTF_8);
    private static final int WARM_UPS = 2;
    private static final int RUNS = 5;

    private interface Derivation {
        byte[] derive(int iterations) throws Exception;
    }

    @Test
    public void deriveConfigured() throws Exception {
        compare(PasswordHasher.ITERATIONS);
    }

    @Test
    public void derive600k() throws Exception {
        compare(600_000);
    }

    @Test
    public void derive310k() throws Exception {
        compare(310_000);
    }

    @Test
    public void derive210k() throws Exception {
        compare(210_000);
    }

    @Test
    public void providers() throws Exception {
        assumeRequested();
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SALT, "HmacSHA256")); // the provider is chosen on init
        report("SecretKeyFactory: "
                + SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").getProvider()
                + " | Mac: " + mac.getProvider());
    }

    private static void compare(int iterations) throws Exception {
        assumeRequested();
        Derivation platform = PasswordHasherBenchmark::platformDerive;
        Derivation app = n -> PasswordHasher.derive(PASSWORD, SALT, n);
        assertArrayEquals(platform.derive(iterations), app.derive(iterations));

        // Alternate both so that background noise affects them equally
        long[] platformTimes = new long[RUNS];
        long[] appTimes = new long[RUNS];
        for (int i = 1 - WARM_UPS; i < RUNS; i++) {
            long platformTime = time(platform, iterations);
            long appTime = time(app, iterations);
            if (i >= 0) {
                platformTimes[i] = platformTime;
                appTimes[i] = appTime;
            }
        }
        report(String.format(Locale.US, "%d iterations: SecretKeyFactory %s | PasswordHasher %s",
                iterations, summary(platformTimes), summary(appTimes)));
    }

    private static byte[] platformDerive(int iterations) throws Exception {
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(new PBEKeySpec(PASSWORD.toCharArray(), SALT, iterations, 256))
                .getEncoded();
    }

    private static long time(Derivation derivation, int iterations) throws Exception {
        long start = SystemClock.elapsedRealtimeNanos();
        derivation.derive(iterations);
        return (SystemClock.elapsedRealtimeNanos() - start) / 1_000_000;
    }

    private static String summary(long[] times) {
        long[] sorted = times.clone();
        Arrays.sort(sorted);
        return "median " + sorted[sorted.length / 2] + " ms " + Arrays.toString(times);
    }

    private static void assumeRequested() {
        assumeTrue("Pass -e benchmark true to run it",
                "true".equals(InstrumentationRegistry.getArguments().getString("benchmark")));
    }

    private static void report(String message) {
        Bundle result = new Bundle();
        result.putString("benchmark", message);
        InstrumentationRegistry.getInstrumentation().sendStatus(0, result);
    }
}
