package com.droplink.security;

import com.droplink.config.AppConfig;
import com.droplink.config.NetworkConfig;
import com.droplink.exception.TransferException;
import com.droplink.model.TransferFile;
import com.droplink.model.TransferRequest;
import com.droplink.util.FileUtils;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Validates incoming transfer requests against protocol rules, safety limits, and disk capacity.
 */
public final class TransferValidator {

    private static final Pattern SHA256_HEX_PATTERN = Pattern.compile("^[a-fA-F0-9]{64}$");

    private TransferValidator() {
    }

    public static void validateIncomingRequest(TransferRequest request, AppConfig config, Path destinationDir)
            throws TransferException {
        if (request == null) {
            throw new TransferException("Transfer request cannot be null.");
        }
        if (request.getProtocolVersion() != NetworkConfig.PROTOCOL_VERSION) {
            throw new TransferException("Unsupported protocol version: " + request.getProtocolVersion());
        }
        if (request.getTransferId() == null || request.getTransferId().isBlank() || request.getTransferId().length() > 64) {
            throw new TransferException("Invalid transfer identifier.");
        }
        if (request.getSenderDeviceName() == null || request.getSenderDeviceName().isBlank()
                || request.getSenderDeviceName().length() > 128) {
            throw new TransferException("Invalid sender device name.");
        }
        if (request.getFiles() == null || request.getFiles().isEmpty()) {
            throw new TransferException("Transfer must include at least one file.");
        }
        int maxFiles = Math.max(1, config.getMaxIncomingFileCount());
        if (request.getFileCount() > maxFiles) {
            throw new TransferException("Incoming file count (" + request.getFileCount()
                    + ") exceeds configured limit (" + maxFiles + ").");
        }
        if (request.getTotalSizeBytes() < 0) {
            throw new TransferException("Negative total transfer size is invalid.");
        }

        long maxFileSize = config.getMaxIncomingFileSizeBytes();
        long computedTotal = 0L;
        Set<String> seenPaths = new HashSet<>();

        for (TransferFile file : request.getFiles()) {
            FileValidator.validateRelativePath(file.getRelativePath());
            if (!seenPaths.add(file.getRelativePath())) {
                throw new TransferException("Duplicate relative file path in transfer: " + file.getRelativePath());
            }
            if (file.getSizeBytes() < 0) {
                throw new TransferException("Negative file size for: " + file.getRelativePath());
            }
            if (maxFileSize > 0 && file.getSizeBytes() > maxFileSize) {
                throw new TransferException("File '" + file.getFileName() + "' exceeds maximum permitted size.");
            }
            if (!isValidSha256Hex(file.getSha256Hex())) {
                throw new TransferException("Invalid SHA-256 checksum format for: " + file.getRelativePath());
            }
            try {
                computedTotal = Math.addExact(computedTotal, file.getSizeBytes());
            } catch (ArithmeticException e) {
                throw new TransferException("Total transfer size overflow.", e);
            }
        }

        if (computedTotal != request.getTotalSizeBytes()) {
            throw new TransferException("Declared total transfer size does not match sum of file sizes.");
        }

        if (destinationDir != null) {
            long usableSpace = FileUtils.getUsableSpaceSafe(destinationDir);
            if (usableSpace >= 0 && usableSpace < computedTotal) {
                throw new TransferException("Insufficient disk space in destination directory.");
            }
        }
    }

    public static boolean isValidSha256Hex(String sha256Hex) {
        return sha256Hex != null && SHA256_HEX_PATTERN.matcher(sha256Hex).matches();
    }
}
