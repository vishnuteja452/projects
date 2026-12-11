package com.droplink.model;

import java.io.Closeable;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe state object representing an active or recently completed file transfer.
 */
public class Transfer {

    private final String transferId;
    private final TransferDirection direction;
    private final String remoteDeviceName;
    private final String remoteIpAddress;
    private final int remotePort;
    private final List<TransferFile> files;
    private final long totalBytes;

    private final AtomicLong transferredBytes = new AtomicLong(0L);
    private final AtomicBoolean cancelRequested = new AtomicBoolean(false);

    private volatile TransferStatus status;
    private volatile String currentFileName;
    private volatile String errorMessage;
    private volatile Path destinationDirectory;
    private volatile ConflictResolution conflictResolution = ConflictResolution.AUTO_RENAME;

    private final Instant createdAt;
    private volatile Instant transferStartedAt;
    private volatile Instant completedAt;

    private volatile double speedBytesPerSec;
    private volatile long estimatedRemainingSeconds = -1L;
    private volatile Closeable activeChannel;

    public Transfer(String transferId, TransferDirection direction, String remoteDeviceName,
                    String remoteIpAddress, int remotePort, List<TransferFile> files, long totalBytes) {
        this.transferId = transferId;
        this.direction = direction;
        this.remoteDeviceName = remoteDeviceName;
        this.remoteIpAddress = remoteIpAddress;
        this.remotePort = remotePort;
        this.files = Collections.unmodifiableList(new ArrayList<>(files));
        this.totalBytes = totalBytes;
        this.status = TransferStatus.PENDING;
        this.createdAt = Instant.now();
        this.currentFileName = files.isEmpty() ? "" : files.get(0).getFileName();
    }

    public String getTransferId() {
        return transferId;
    }

    public TransferDirection getDirection() {
        return direction;
    }

    public String getRemoteDeviceName() {
        return remoteDeviceName;
    }

    public String getRemoteIpAddress() {
        return remoteIpAddress;
    }

    public int getRemotePort() {
        return remotePort;
    }

    public List<TransferFile> getFiles() {
        return files;
    }

    public int getFileCount() {
        return files.size();
    }

    public long getTotalBytes() {
        return totalBytes;
    }

    public long getTransferredBytes() {
        return transferredBytes.get();
    }

    public void addTransferredBytes(long delta) {
        long current = transferredBytes.addAndGet(delta);
        updateMetrics(current);
    }

    public void setTransferredBytes(long bytes) {
        transferredBytes.set(bytes);
        updateMetrics(bytes);
    }

    private void updateMetrics(long currentBytes) {
        Instant started = this.transferStartedAt;
        if (started == null || currentBytes <= 0) {
            return;
        }
        long elapsedMs = Math.max(1L, Instant.now().toEpochMilli() - started.toEpochMilli());
        double speed = (currentBytes * 1000.0) / elapsedMs;
        this.speedBytesPerSec = speed;
        if (speed > 1.0 && totalBytes > currentBytes) {
            this.estimatedRemainingSeconds = (long) Math.ceil((totalBytes - currentBytes) / speed);
        } else if (currentBytes >= totalBytes) {
            this.estimatedRemainingSeconds = 0L;
        }
    }

    public int getProgressPercent() {
        if (totalBytes <= 0) {
            return status == TransferStatus.COMPLETED ? 100 : 0;
        }
        long done = Math.min(transferredBytes.get(), totalBytes);
        return (int) Math.min(100L, (done * 100L) / totalBytes);
    }

    public TransferStatus getStatus() {
        return status;
    }

    public void setStatus(TransferStatus status) {
        this.status = status;
        if (status == TransferStatus.TRANSFERRING && this.transferStartedAt == null) {
            this.transferStartedAt = Instant.now();
        }
        if (status.isTerminal() && this.completedAt == null) {
            this.completedAt = Instant.now();
        }
    }

    public String getCurrentFileName() {
        return currentFileName;
    }

    public void setCurrentFileName(String currentFileName) {
        this.currentFileName = currentFileName;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Path getDestinationDirectory() {
        return destinationDirectory;
    }

    public void setDestinationDirectory(Path destinationDirectory) {
        this.destinationDirectory = destinationDirectory;
    }

    public ConflictResolution getConflictResolution() {
        return conflictResolution;
    }

    public void setConflictResolution(ConflictResolution conflictResolution) {
        this.conflictResolution = conflictResolution;
    }

    public boolean isCancelRequested() {
        return cancelRequested.get();
    }

    public void requestCancel() {
        cancelRequested.set(true);
        Closeable ch = this.activeChannel;
        if (ch != null) {
            try {
                ch.close();
            } catch (Exception ignored) {
                // Closing socket unblocks active I/O during cancellation.
            }
        }
    }

    public void setActiveChannel(Closeable activeChannel) {
        this.activeChannel = activeChannel;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getTransferStartedAt() {
        return transferStartedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public long getDurationMillis() {
        Instant start = transferStartedAt != null ? transferStartedAt : createdAt;
        Instant end = completedAt != null ? completedAt : Instant.now();
        return Math.max(0L, end.toEpochMilli() - start.toEpochMilli());
    }

    public double getSpeedBytesPerSec() {
        return speedBytesPerSec;
    }

    public long getEstimatedRemainingSeconds() {
        return estimatedRemainingSeconds;
    }

    public String getSummaryTitle() {
        if (files.isEmpty()) {
            return "Empty transfer";
        }
        if (files.size() == 1) {
            return files.get(0).getFileName();
        }
        return files.get(0).getFileName() + " + " + (files.size() - 1) + " more";
    }
}
