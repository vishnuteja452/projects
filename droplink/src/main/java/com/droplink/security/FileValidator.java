package com.droplink.security;

import com.droplink.config.NetworkConfig;
import com.droplink.exception.TransferException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

/**
 * Security validator enforcing strict path traversal protection and safe filenames.
 */
public final class FileValidator {

    private static final Set<String> WINDOWS_RESERVED_NAMES = Set.of(
            "CON", "PRN", "AUX", "NUL",
            "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
            "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9"
    );

    private static final String FORBIDDEN_CHARS = "<>:\"|?*";

    private FileValidator() {
    }

    /**
     * Validates a remote-supplied relative path and resolves it strictly inside destinationRoot.
     * Rejects absolute paths, drive letters, backslashes, traversal segments, control chars, and symlinks.
     */
    public static Path validateAndResolveDestination(Path destinationRoot, String relativePath)
            throws TransferException {
        if (destinationRoot == null) {
            throw new TransferException("Destination directory is required.");
        }
        validateRelativePath(relativePath);

        Path normalizedRoot = destinationRoot.toAbsolutePath().normalize();
        String[] segments = relativePath.split("/");
        Path current = normalizedRoot;
        for (String segment : segments) {
            try {
                current = current.resolve(segment);
            } catch (InvalidPathException e) {
                throw new TransferException("Invalid destination path segment: " + segment, e);
            }
        }

        Path normalizedTarget = current.normalize();
        if (!normalizedTarget.startsWith(normalizedRoot) || normalizedTarget.equals(normalizedRoot)) {
            throw new TransferException("Blocked path traversal attempt: " + relativePath);
        }

        // Verify no existing ancestor inside destinationRoot is a symbolic link escaping the directory.
        Path check = normalizedTarget.getParent();
        while (check != null && !check.equals(normalizedRoot)) {
            if (Files.exists(check) && Files.isSymbolicLink(check)) {
                throw new TransferException("Refusing to write through symbolic link: " + check.getFileName());
            }
            check = check.getParent();
        }
        if (Files.exists(normalizedTarget) && Files.isSymbolicLink(normalizedTarget)) {
            throw new TransferException("Refusing to overwrite symbolic link: " + normalizedTarget.getFileName());
        }

        return normalizedTarget;
    }

    /**
     * Validates a relative path string transmitted over the network protocol.
     */
    public static void validateRelativePath(String relativePath) throws TransferException {
        if (relativePath == null || relativePath.isBlank()) {
            throw new TransferException("File relative path cannot be empty.");
        }
        if (relativePath.length() > NetworkConfig.MAX_RELATIVE_PATH_LENGTH) {
            throw new TransferException("File path exceeds maximum allowed length.");
        }
        if (relativePath.indexOf('\0') >= 0) {
            throw new TransferException("File path contains null byte.");
        }
        if (relativePath.startsWith("/") || relativePath.startsWith("\\") || relativePath.endsWith("/")) {
            throw new TransferException("Absolute or trailing-slash paths are rejected: " + relativePath);
        }
        if (relativePath.contains("\\")) {
            throw new TransferException("Backslashes are not permitted in protocol relative paths: " + relativePath);
        }
        if (relativePath.length() >= 2 && Character.isLetter(relativePath.charAt(0)) && relativePath.charAt(1) == ':') {
            throw new TransferException("Drive-qualified paths are rejected: " + relativePath);
        }

        String[] segments = relativePath.split("/", -1);
        for (String segment : segments) {
            validatePathSegment(segment);
        }
    }

    public static void validatePathSegment(String segment) throws TransferException {
        if (segment == null || segment.isEmpty()) {
            throw new TransferException("Empty path segment is not allowed.");
        }
        if (".".equals(segment) || "..".equals(segment)) {
            throw new TransferException("Directory traversal segment '..' or '.' is rejected.");
        }
        if (segment.endsWith(" ") || segment.endsWith(".")) {
            throw new TransferException("Unsafe trailing space or dot in filename: " + segment);
        }
        for (int i = 0; i < segment.length(); i++) {
            char c = segment.charAt(i);
            if (c < 0x20 || FORBIDDEN_CHARS.indexOf(c) >= 0) {
                throw new TransferException("Illegal character in filename: " + segment);
            }
        }
        String baseName = segment;
        int dotIdx = segment.indexOf('.');
        if (dotIdx >= 0) {
            baseName = segment.substring(0, dotIdx);
        }
        if (WINDOWS_RESERVED_NAMES.contains(baseName.toUpperCase(Locale.ROOT))) {
            throw new TransferException("Reserved OS filename rejected: " + segment);
        }
    }

    /**
     * Checks whether a local source path inside a shared folder stays within the root directory
     * and does not escape via symbolic links.
     */
    public static boolean isSafeLocalEntry(Path rootFolder, Path candidate) {
        try {
            if (Files.isSymbolicLink(candidate)) {
                Path realRoot = rootFolder.toRealPath();
                Path realCandidate = candidate.toRealPath();
                return realCandidate.startsWith(realRoot);
            }
            Path normalizedRoot = rootFolder.toAbsolutePath().normalize();
            Path normalizedCandidate = candidate.toAbsolutePath().normalize();
            return normalizedCandidate.startsWith(normalizedRoot);
        } catch (IOException e) {
            return false;
        }
    }
}
