package com.droplink.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * File system and identifier utilities.
 */
public final class FileUtils {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private FileUtils() {
    }

    /**
     * Generates a cryptographically unpredictable 128-bit hex identifier.
     */
    public static String generateSecureId() {
        byte[] bytes = new byte[16];
        SECURE_RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    /**
     * Resolves a non-conflicting path by appending " (1)", " (2)", etc., before the extension.
     */
    public static Path resolveUniqueFilePath(Path targetPath) {
        if (!Files.exists(targetPath)) {
            return targetPath;
        }
        Path parent = targetPath.getParent();
        String fileName = targetPath.getFileName().toString();
        String baseName;
        String extension;
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex > 0) {
            baseName = fileName.substring(0, dotIndex);
            extension = fileName.substring(dotIndex);
        } else {
            baseName = fileName;
            extension = "";
        }

        int counter = 1;
        while (counter < 100000) {
            String candidateName = baseName + " (" + counter + ")" + extension;
            Path candidate = parent != null ? parent.resolve(candidateName) : Path.of(candidateName);
            if (!Files.exists(candidate)) {
                return candidate;
            }
            counter++;
        }
        return parent != null
                ? parent.resolve(baseName + "-" + generateSecureId().substring(0, 8) + extension)
                : Path.of(baseName + "-" + generateSecureId().substring(0, 8) + extension);
    }

    public static void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // Best-effort cleanup of incomplete temporary files.
        }
    }

    public static long getUsableSpaceSafe(Path directory) {
        try {
            Path existing = directory;
            while (existing != null && !Files.exists(existing)) {
                existing = existing.getParent();
            }
            if (existing != null) {
                return Files.getFileStore(existing).getUsableSpace();
            }
        } catch (IOException ignored) {
            // Return unknown (-1) if file store cannot be queried.
        }
        return -1L;
    }
}
