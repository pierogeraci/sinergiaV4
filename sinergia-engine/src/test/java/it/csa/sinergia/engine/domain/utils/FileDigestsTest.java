package it.csa.sinergia.engine.domain.utils;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class FileDigestsTest {

    private static final byte[] CONTENT = "abc".getBytes(StandardCharsets.UTF_8);
    private static final String SHA256_HEX = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";

    @Test
    void algorithmNamesAreNormalized() {
        assertEquals(Optional.of("SHA-256"), FileDigests.normalizeAlgorithm(" sha256 "));
        assertEquals(Optional.of("SHA-256"), FileDigests.normalizeAlgorithm("SHA-256"));
        assertEquals(Optional.of("SHA-1"), FileDigests.normalizeAlgorithm("sha_1"));
        assertEquals(Optional.of("MD5"), FileDigests.normalizeAlgorithm("md5"));
        assertTrue(FileDigests.normalizeAlgorithm("crc32").isEmpty());
        assertTrue(FileDigests.normalizeAlgorithm(null).isEmpty());
    }

    @Test
    void hexAndBase64DigestsAreAccepted() {
        assertTrue(FileDigests.matches(CONTENT, SHA256_HEX, "SHA-256"));
        assertTrue(FileDigests.matches(CONTENT, SHA256_HEX.toUpperCase(), "SHA-256"));
        String base64 = Base64.getEncoder().encodeToString(FileDigests.digest(CONTENT, "SHA-256"));
        assertTrue(FileDigests.matches(CONTENT, base64, "SHA-256"));
        String urlSafe = Base64.getUrlEncoder().withoutPadding().encodeToString(FileDigests.digest(CONTENT, "SHA-256"));
        assertTrue(FileDigests.matches(CONTENT, urlSafe, "SHA-256"));
    }

    @Test
    void wrongContentOrLengthDoesNotMatch() {
        assertFalse(FileDigests.matches("abd".getBytes(StandardCharsets.UTF_8), SHA256_HEX, "SHA-256"));
        assertTrue(FileDigests.decodeDigest(SHA256_HEX.substring(2), "SHA-256").isEmpty());
        assertTrue(FileDigests.decodeDigest("non-un-hash!", "SHA-256").isEmpty());
        assertFalse(FileDigests.matches(CONTENT, SHA256_HEX, "SHA-512"));
    }

    @Test
    void keyedLocksSerializeTheSameKeyAndForgetIdleKeys() throws Exception {
        KeyedLocks locks = new KeyedLocks();
        AtomicInteger inside = new AtomicInteger();
        AtomicInteger maxInside = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch done = new CountDownLatch(32);
        for (int i = 0; i < 32; i++) {
            pool.submit(() -> {
                locks.withLock("k", () -> {
                    maxInside.accumulateAndGet(inside.incrementAndGet(), Math::max);
                    Thread.onSpinWait();
                    inside.decrementAndGet();
                    return null;
                });
                done.countDown();
            });
        }
        assertTrue(done.await(10, TimeUnit.SECONDS));
        pool.shutdown();
        assertEquals(1, maxInside.get());
        assertEquals(0, locks.size());
    }
}
