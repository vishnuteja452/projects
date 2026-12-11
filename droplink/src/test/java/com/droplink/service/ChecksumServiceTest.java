package com.droplink.service;

import com.droplink.exception.TransferException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChecksumServiceTest {

    @TempDir
    Path tempDir;

    private final ChecksumService checksumService = new ChecksumService();

    @Test
    void computesKnownSha256Vector() throws IOException, TransferException {
        Path file = tempDir.resolve("hello.txt");
        Files.writeString(file, "abc", StandardCharsets.UTF_8);

        String hash = checksumService.computeSha256(file);
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", hash);
        assertTrue(checksumService.verifyMatch(hash.toUpperCase(), hash));
        assertFalse(checksumService.verifyMatch(hash, "0".repeat(64)));
    }

    @Test
    void streamsLargeFileWithoutFullRamAllocation() throws IOException, TransferException {
        Path largeFile = tempDir.resolve("large-24mb.bin");
        byte[] chunk = new byte[65536];
        Arrays.fill(chunk, (byte) 0x5A);
        try (OutputStream out = Files.newOutputStream(largeFile)) {
            for (int i = 0; i < 384; i++) { // 24 MB
                out.write(chunk);
            }
        }

        String hash1 = checksumService.computeSha256(largeFile, 16384, null);
        String hash2 = checksumService.computeSha256(largeFile, 65536, null);
        assertEquals(64, hash1.length());
        assertEquals(hash1, hash2);
    }

    @Test
    void abortsChecksumWhenCancelled() throws IOException {
        Path file = tempDir.resolve("cancel.bin");
        Files.write(file, new byte[32768]);
        AtomicBoolean cancelled = new AtomicBoolean(true);

        assertThrows(TransferException.class,
                () -> checksumService.computeSha256(file, 8192, cancelled::get));
    }
}
