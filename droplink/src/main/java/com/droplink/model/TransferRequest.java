package com.droplink.model;

import java.util.Collections;
import java.util.List;

/**
 * Immutable representation of an incoming transfer request awaiting user approval.
 */
public class TransferRequest {

    private final String transferId;
    private final short protocolVersion;
    private final String senderDeviceName;
    private final String senderIpAddress;
    private final int senderPort;
    private final List<TransferFile> files;
    private final long totalSizeBytes;

    public TransferRequest(String transferId, short protocolVersion, String senderDeviceName,
                           String senderIpAddress, int senderPort, List<TransferFile> files, long totalSizeBytes) {
        this.transferId = transferId;
        this.protocolVersion = protocolVersion;
        this.senderDeviceName = senderDeviceName;
        this.senderIpAddress = senderIpAddress;
        this.senderPort = senderPort;
        this.files = Collections.unmodifiableList(files);
        this.totalSizeBytes = totalSizeBytes;
    }

    public String getTransferId() {
        return transferId;
    }

    public short getProtocolVersion() {
        return protocolVersion;
    }

    public String getSenderDeviceName() {
        return senderDeviceName;
    }

    public String getSenderIpAddress() {
        return senderIpAddress;
    }

    public int getSenderPort() {
        return senderPort;
    }

    public List<TransferFile> getFiles() {
        return files;
    }

    public int getFileCount() {
        return files.size();
    }

    public long getTotalSizeBytes() {
        return totalSizeBytes;
    }
}
