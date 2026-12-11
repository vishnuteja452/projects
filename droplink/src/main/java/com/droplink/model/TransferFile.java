package com.droplink.model;

import java.nio.file.Path;

/**
 * Metadata and progress state for an individual file within a transfer batch.
 */
public class TransferFile {

    private final int index;
    private final String relativePath;
    private final String fileName;
    private final long sizeBytes;
    private volatile String sha256Hex;
    private Path localSourcePath;
    private Path destinationPath;
    private volatile long transferredBytes;
    private volatile boolean verified;
    private volatile boolean skipped;
    private volatile String statusMessage;

    public TransferFile(int index, String relativePath, String fileName, long sizeBytes, String sha256Hex) {
        this.index = index;
        this.relativePath = relativePath;
        this.fileName = fileName;
        this.sizeBytes = sizeBytes;
        this.sha256Hex = sha256Hex;
    }

    public int getIndex() {
        return index;
    }

    public String getRelativePath() {
        return relativePath;
    }

    public String getFileName() {
        return fileName;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getSha256Hex() {
        return sha256Hex;
    }

    public void setSha256Hex(String sha256Hex) {
        this.sha256Hex = sha256Hex;
    }

    public Path getLocalSourcePath() {
        return localSourcePath;
    }

    public void setLocalSourcePath(Path localSourcePath) {
        this.localSourcePath = localSourcePath;
    }

    public Path getDestinationPath() {
        return destinationPath;
    }

    public void setDestinationPath(Path destinationPath) {
        this.destinationPath = destinationPath;
    }

    public long getTransferredBytes() {
        return transferredBytes;
    }

    public void setTransferredBytes(long transferredBytes) {
        this.transferredBytes = transferredBytes;
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    public boolean isSkipped() {
        return skipped;
    }

    public void setSkipped(boolean skipped) {
        this.skipped = skipped;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public void setStatusMessage(String statusMessage) {
        this.statusMessage = statusMessage;
    }
}
