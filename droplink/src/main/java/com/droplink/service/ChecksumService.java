package com.droplink.service;

import com.droplink.config.NetworkConfig;
import com.droplink.exception.TransferException;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.function.BooleanSupplier;

/**
 * Streaming SHA-256 checksum computation and verification service.
 */
public class ChecksumService {

    public String computeSha256(Path filePath) throws TransferException {
        return computeSha256(filePath, NetworkConfig.DEFAULT_BUFFER_SIZE, null);
    }

    public String computeSha256(Path filePath, int bufferSize, BooleanSupplier cancelCheck) throws TransferException {
        if (filePath == null || !Files.isRegularFile(filePath)) {
            throw new TransferException("Cannot compute checksum: file does not exist.");
        }
        int effectiveBuffer = Math.max(NetworkConfig.MIN_BUFFER_SIZE,
                Math.min(bufferSize, NetworkConfig.MAX_BUFFER_SIZE));
        MessageDigest digest = createSha256Digest();
        byte[] buffer = new byte[effectiveBuffer];

        try (InputStream in = new BufferedInputStream(Files.newInputStream(filePath), effectiveBuffer)) {
            int read;
            while ((read = in.read(buffer)) != -1) {
                if (cancelCheck != null && cancelCheck.getAsBoolean()) {
                    throw new TransferException("Transfer cancelled during checksum calculation.");
                }
                digest.update(buffer, 0, read);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (IOException e) {
            throw new TransferException("Failed to read file for SHA-256 checksum: " + filePath.getFileName(), e);
        }
    }

    public MessageDigest createSha256Digest() throws TransferException {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new TransferException("SHA-256 algorithm is unavailable in this JVM.", e);
        }
    }

    public boolean verifyMatch(String expectedHex, String actualHex) {
        if (expectedHex == null || actualHex == null) {
            return false;
        }
        String normExpected = expectedHex.trim().toLowerCase(Locale.ROOT);
        String normActual = actualHex.trim().toLowerCase(Locale.ROOT);
        if (normExpected.length() != 64 || normActual.length() != 64) {
            return false;
        }
        return MessageDigest.isEqual(
                normExpected.getBytes(java.nio.charset.StandardCharsets.US_ASCII),
                normActual.getBytes(java.nio.charset.StandardCharsets.US_ASCII)
        );
    }
}
