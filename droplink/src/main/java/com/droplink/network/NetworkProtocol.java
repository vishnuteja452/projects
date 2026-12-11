package com.droplink.network;

import com.droplink.config.NetworkConfig;
import com.droplink.exception.NetworkException;
import com.droplink.model.TransferFile;
import com.droplink.model.TransferRequest;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Explicit binary framing protocol over TCP for DropLink transfers.
 * Never uses Java object serialization for untrusted network payloads.
 */
public final class NetworkProtocol {

    public static final byte MSG_TRANSFER_REQUEST = 0x01;
    public static final byte MSG_TRANSFER_RESPONSE = 0x02;
    public static final byte MSG_FILE_HEADER = 0x03;
    public static final byte MSG_FILE_CHUNK = 0x04;
    public static final byte MSG_FILE_END = 0x05;
    public static final byte MSG_FILE_ACK = 0x06;
    public static final byte MSG_CANCEL = 0x07;
    public static final byte MSG_TRANSFER_COMPLETE = 0x08;
    public static final byte MSG_ERROR = 0x09;

    public static final byte RESP_ACCEPTED = 0x01;
    public static final byte RESP_REJECTED_BY_USER = 0x02;
    public static final byte RESP_REJECTED_INVALID_METADATA = 0x03;
    public static final byte RESP_REJECTED_LIMIT_EXCEEDED = 0x04;
    public static final byte RESP_REJECTED_BUSY = 0x05;
    public static final byte RESP_UNSUPPORTED_VERSION = 0x06;
    public static final byte RESP_ERROR = 0x07;

    public static final byte ACK_OK = 0x01;
    public static final byte ACK_SKIPPED = 0x02;
    public static final byte ACK_ERROR = 0x00;

    private NetworkProtocol() {
    }

    public static void writeTransferRequest(DataOutputStream out, TransferRequest request) throws IOException {
        out.write(NetworkConfig.PROTOCOL_MAGIC);
        out.writeShort(request.getProtocolVersion());
        out.writeByte(MSG_TRANSFER_REQUEST);
        writeBoundedString(out, request.getTransferId(), 64);
        writeBoundedString(out, request.getSenderDeviceName(), 128);
        out.writeInt(request.getSenderPort());
        out.writeInt(request.getFileCount());
        out.writeLong(request.getTotalSizeBytes());
        for (TransferFile file : request.getFiles()) {
            out.writeInt(file.getIndex());
            writeBoundedString(out, file.getRelativePath(), NetworkConfig.MAX_RELATIVE_PATH_LENGTH);
            out.writeLong(file.getSizeBytes());
            writeBoundedString(out, file.getSha256Hex(), 64);
        }
        out.flush();
    }

    public static TransferRequest readTransferRequest(DataInputStream in, String remoteIp, int maxAllowedFiles)
            throws IOException, NetworkException {
        byte[] magic = new byte[NetworkConfig.PROTOCOL_MAGIC.length];
        in.readFully(magic);
        if (!Arrays.equals(magic, NetworkConfig.PROTOCOL_MAGIC)) {
            throw new NetworkException("Invalid protocol magic header from " + remoteIp);
        }

        short version = in.readShort();
        byte msgType = in.readByte();
        if (version != NetworkConfig.PROTOCOL_VERSION) {
            return new TransferRequest("unsupported", version, "Unknown", remoteIp, 0, List.of(), 0L);
        }
        if (msgType != MSG_TRANSFER_REQUEST) {
            throw new NetworkException("Expected TRANSFER_REQUEST message, got: " + msgType);
        }

        String transferId = readBoundedString(in, 64);
        String senderName = readBoundedString(in, 128);
        int senderPort = in.readInt();
        int fileCount = in.readInt();
        long totalSize = in.readLong();

        if (fileCount <= 0 || fileCount > Math.max(1, maxAllowedFiles)) {
            throw new NetworkException("Incoming file count out of bounds: " + fileCount);
        }

        List<TransferFile> files = new ArrayList<>(fileCount);
        for (int i = 0; i < fileCount; i++) {
            int index = in.readInt();
            String relativePath = readBoundedString(in, NetworkConfig.MAX_RELATIVE_PATH_LENGTH);
            long fileSize = in.readLong();
            String sha256 = readBoundedString(in, 64);
            String fileName = extractFileName(relativePath);
            files.add(new TransferFile(index, relativePath, fileName, fileSize, sha256));
        }

        return new TransferRequest(transferId, version, senderName, remoteIp, senderPort, files, totalSize);
    }

    public static void writeTransferResponse(DataOutputStream out, byte statusCode, String message)
            throws IOException {
        out.writeByte(MSG_TRANSFER_RESPONSE);
        out.writeShort(NetworkConfig.PROTOCOL_VERSION);
        out.writeByte(statusCode);
        writeBoundedString(out, message == null ? "" : message, 512);
        out.flush();
    }

    public static TransferResponse readTransferResponse(DataInputStream in) throws IOException, NetworkException {
        byte msgType = in.readByte();
        if (msgType == MSG_CANCEL) {
            throw new NetworkException("Transfer cancelled by remote peer.");
        }
        if (msgType != MSG_TRANSFER_RESPONSE) {
            throw new NetworkException("Unexpected protocol response type: " + msgType);
        }
        short version = in.readShort();
        byte code = in.readByte();
        String message = readBoundedString(in, 512);
        return new TransferResponse(version, code, message);
    }

    public static void writeFileHeader(DataOutputStream out, int fileIndex, long fileSize) throws IOException {
        out.writeByte(MSG_FILE_HEADER);
        out.writeInt(fileIndex);
        out.writeLong(fileSize);
        out.flush();
    }

    public static void writeFileChunk(DataOutputStream out, byte[] buffer, int length) throws IOException {
        out.writeByte(MSG_FILE_CHUNK);
        out.writeInt(length);
        out.write(buffer, 0, length);
    }

    public static void writeFileEnd(DataOutputStream out, int fileIndex, String sha256Hex) throws IOException {
        out.writeByte(MSG_FILE_END);
        out.writeInt(fileIndex);
        writeBoundedString(out, sha256Hex, 64);
        out.flush();
    }

    public static void writeFileAck(DataOutputStream out, int fileIndex, byte ackStatus, String message)
            throws IOException {
        out.writeByte(MSG_FILE_ACK);
        out.writeInt(fileIndex);
        out.writeByte(ackStatus);
        writeBoundedString(out, message == null ? "" : message, 512);
        out.flush();
    }

    public static FileAck readFileAck(DataInputStream in) throws IOException, NetworkException {
        byte msgType = in.readByte();
        if (msgType == MSG_CANCEL) {
            throw new NetworkException("Transfer cancelled by remote peer.");
        }
        if (msgType == MSG_ERROR) {
            String err = readBoundedString(in, 512);
            throw new NetworkException("Remote peer error: " + err);
        }
        if (msgType != MSG_FILE_ACK) {
            throw new NetworkException("Expected FILE_ACK, received frame type: " + msgType);
        }
        int fileIndex = in.readInt();
        byte status = in.readByte();
        String message = readBoundedString(in, 512);
        return new FileAck(fileIndex, status, message);
    }

    public static void writeCancel(DataOutputStream out, String reason) throws IOException {
        out.writeByte(MSG_CANCEL);
        writeBoundedString(out, reason == null ? "Cancelled" : reason, 256);
        out.flush();
    }

    public static void writeTransferComplete(DataOutputStream out, boolean success, String message)
            throws IOException {
        out.writeByte(MSG_TRANSFER_COMPLETE);
        out.writeBoolean(success);
        writeBoundedString(out, message == null ? "" : message, 512);
        out.flush();
    }

    public static TransferComplete readTransferComplete(DataInputStream in) throws IOException, NetworkException {
        byte msgType = in.readByte();
        if (msgType == MSG_CANCEL) {
            throw new NetworkException("Transfer cancelled by remote peer.");
        }
        if (msgType != MSG_TRANSFER_COMPLETE) {
            throw new NetworkException("Expected TRANSFER_COMPLETE, received frame type: " + msgType);
        }
        boolean success = in.readBoolean();
        String message = readBoundedString(in, 512);
        return new TransferComplete(success, message);
    }

    public static void writeBoundedString(DataOutputStream out, String value, int maxChars) throws IOException {
        String safe = value == null ? "" : value;
        byte[] bytes = safe.getBytes(StandardCharsets.UTF_8);
        int maxBytes = maxChars * 4;
        if (bytes.length > maxBytes) {
            throw new IOException("Encoded string exceeds protocol limit (" + maxBytes + " bytes).");
        }
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    public static String readBoundedString(DataInputStream in, int maxChars) throws IOException, NetworkException {
        int len = in.readInt();
        int maxBytes = maxChars * 4;
        if (len < 0 || len > maxBytes || len > NetworkConfig.MAX_CONTROL_FRAME_BYTES) {
            throw new NetworkException("Protocol string length out of bounds: " + len);
        }
        byte[] bytes = new byte[len];
        in.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static String extractFileName(String relativePath) {
        if (relativePath == null) {
            return "";
        }
        int slash = relativePath.lastIndexOf('/');
        return slash >= 0 ? relativePath.substring(slash + 1) : relativePath;
    }

    public record TransferResponse(short protocolVersion, byte statusCode, String message) {
    }

    public record FileAck(int fileIndex, byte status, String message) {
    }

    public record TransferComplete(boolean success, String message) {
    }
}
