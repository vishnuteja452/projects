package com.droplink.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Persistent record of a finished (completed, failed, cancelled, or rejected) transfer.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class HistoryEntry {

    private String transferId;
    private Instant timestamp;
    private List<String> fileNames = new ArrayList<>();
    private int fileCount;
    private long totalSizeBytes;
    private String remoteDeviceName;
    private String remoteIpAddress;
    private TransferDirection direction;
    private TransferStatus finalStatus;
    private long durationMillis;
    private String errorMessage;

    public HistoryEntry() {
    }

    public static HistoryEntry fromTransfer(Transfer transfer) {
        HistoryEntry entry = new HistoryEntry();
        entry.setTransferId(transfer.getTransferId());
        entry.setTimestamp(transfer.getCompletedAt() != null ? transfer.getCompletedAt() : Instant.now());
        List<String> names = new ArrayList<>();
        for (TransferFile file : transfer.getFiles()) {
            names.add(file.getRelativePath() != null ? file.getRelativePath() : file.getFileName());
        }
        entry.setFileNames(names);
        entry.setFileCount(transfer.getFileCount());
        entry.setTotalSizeBytes(transfer.getTotalBytes());
        entry.setRemoteDeviceName(transfer.getRemoteDeviceName());
        entry.setRemoteIpAddress(transfer.getRemoteIpAddress());
        entry.setDirection(transfer.getDirection());
        entry.setFinalStatus(transfer.getStatus());
        entry.setDurationMillis(transfer.getDurationMillis());
        entry.setErrorMessage(transfer.getErrorMessage());
        return entry;
    }

    public String getTransferId() {
        return transferId;
    }

    public void setTransferId(String transferId) {
        this.transferId = transferId;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public List<String> getFileNames() {
        return fileNames;
    }

    public void setFileNames(List<String> fileNames) {
        this.fileNames = fileNames != null ? new ArrayList<>(fileNames) : new ArrayList<>();
    }

    public int getFileCount() {
        return fileCount;
    }

    public void setFileCount(int fileCount) {
        this.fileCount = fileCount;
    }

    public long getTotalSizeBytes() {
        return totalSizeBytes;
    }

    public void setTotalSizeBytes(long totalSizeBytes) {
        this.totalSizeBytes = totalSizeBytes;
    }

    public String getRemoteDeviceName() {
        return remoteDeviceName;
    }

    public void setRemoteDeviceName(String remoteDeviceName) {
        this.remoteDeviceName = remoteDeviceName;
    }

    public String getRemoteIpAddress() {
        return remoteIpAddress;
    }

    public void setRemoteIpAddress(String remoteIpAddress) {
        this.remoteIpAddress = remoteIpAddress;
    }

    public TransferDirection getDirection() {
        return direction;
    }

    public void setDirection(TransferDirection direction) {
        this.direction = direction;
    }

    public TransferStatus getFinalStatus() {
        return finalStatus;
    }

    public void setFinalStatus(TransferStatus finalStatus) {
        this.finalStatus = finalStatus;
    }

    public long getDurationMillis() {
        return durationMillis;
    }

    public void setDurationMillis(long durationMillis) {
        this.durationMillis = durationMillis;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}
