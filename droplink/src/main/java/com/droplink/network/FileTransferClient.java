package com.droplink.network;

import com.droplink.config.AppConfig;
import com.droplink.config.NetworkConfig;
import com.droplink.exception.NetworkException;
import com.droplink.exception.TransferException;
import com.droplink.model.Transfer;
import com.droplink.model.TransferFile;
import com.droplink.model.TransferRequest;
import com.droplink.model.TransferStatus;
import com.droplink.service.ChecksumService;
import com.droplink.service.FileService;
import com.droplink.util.LoggerUtil;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Executes outgoing TCP file transfers using buffered streaming and SHA-256 verification.
 */
public class FileTransferClient {

    private static final Logger LOGGER = LoggerUtil.getLogger(FileTransferClient.class);

    private final ConnectionManager connectionManager;
    private final FileService fileService;
    private final ChecksumService checksumService;

    public FileTransferClient(ConnectionManager connectionManager, FileService fileService,
                              ChecksumService checksumService) {
        this.connectionManager = connectionManager;
        this.fileService = fileService;
        this.checksumService = checksumService;
    }

    public void executeSend(Transfer transfer, AppConfig config, Runnable onProgress) {
        int bufferSize = Math.max(NetworkConfig.MIN_BUFFER_SIZE,
                Math.min(config.getBufferSizeBytes(), NetworkConfig.MAX_BUFFER_SIZE));
        Socket socket = null;

        try {
            transfer.setStatus(TransferStatus.CONNECTING);
            notifyProgress(onProgress);

            // Compute SHA-256 checksums before sending without loading files into RAM.
            fileService.populateChecksums(transfer.getFiles(), bufferSize, transfer::isCancelRequested);

            if (transfer.isCancelRequested()) {
                markCancelled(transfer, "Cancelled by user.", onProgress);
                return;
            }

            socket = connectionManager.openConnection(transfer.getRemoteIpAddress(), transfer.getRemotePort());
            transfer.setActiveChannel(socket);

            DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream(), bufferSize));
            DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream(), bufferSize));

            TransferRequest request = new TransferRequest(
                    transfer.getTransferId(),
                    NetworkConfig.PROTOCOL_VERSION,
                    config.getDeviceName(),
                    "",
                    config.getListeningPort(),
                    transfer.getFiles(),
                    transfer.getTotalBytes()
            );

            transfer.setStatus(TransferStatus.WAITING_FOR_APPROVAL);
            notifyProgress(onProgress);

            NetworkProtocol.writeTransferRequest(out, request);
            NetworkProtocol.TransferResponse response = NetworkProtocol.readTransferResponse(in);

            if (response.statusCode() != NetworkProtocol.RESP_ACCEPTED) {
                if (response.statusCode() == NetworkProtocol.RESP_REJECTED_BY_USER) {
                    transfer.setErrorMessage(response.message());
                    transfer.setStatus(TransferStatus.REJECTED);
                } else {
                    transfer.setErrorMessage(response.message());
                    transfer.setStatus(TransferStatus.FAILED);
                }
                notifyProgress(onProgress);
                return;
            }

            socket.setSoTimeout(NetworkConfig.SOCKET_SO_TIMEOUT_MS);
            transfer.setStatus(TransferStatus.TRANSFERRING);
            notifyProgress(onProgress);

            byte[] buffer = new byte[bufferSize];
            long lastNotifyTime = 0L;

            for (TransferFile file : transfer.getFiles()) {
                if (transfer.isCancelRequested()) {
                    sendCancelQuietly(out);
                    markCancelled(transfer, "Cancelled by user.", onProgress);
                    return;
                }

                transfer.setCurrentFileName(file.getFileName());
                notifyProgress(onProgress);

                Path source = file.getLocalSourcePath();
                if (source == null || !Files.isRegularFile(source)) {
                    throw new TransferException("Source file missing: " + file.getFileName());
                }
                long actualSize = Files.size(source);
                if (actualSize != file.getSizeBytes()) {
                    throw new TransferException("File changed before sending: " + file.getFileName());
                }

                NetworkProtocol.writeFileHeader(out, file.getIndex(), file.getSizeBytes());

                MessageDigest liveDigest = checksumService.createSha256Digest();
                long sentForFile = 0L;

                try (InputStream fileIn = new BufferedInputStream(Files.newInputStream(source), bufferSize)) {
                    int read;
                    while ((read = fileIn.read(buffer)) != -1) {
                        if (transfer.isCancelRequested()) {
                            sendCancelQuietly(out);
                            markCancelled(transfer, "Cancelled by user.", onProgress);
                            return;
                        }
                        NetworkProtocol.writeFileChunk(out, buffer, read);
                        liveDigest.update(buffer, 0, read);
                        sentForFile += read;
                        file.setTransferredBytes(sentForFile);
                        transfer.addTransferredBytes(read);

                        long now = System.currentTimeMillis();
                        if (now - lastNotifyTime >= 100) {
                            lastNotifyTime = now;
                            notifyProgress(onProgress);
                        }
                    }
                }

                if (sentForFile != file.getSizeBytes()) {
                    throw new TransferException("File size changed during transfer: " + file.getFileName());
                }
                String streamedSha = HexFormat.of().formatHex(liveDigest.digest());
                if (!checksumService.verifyMatch(file.getSha256Hex(), streamedSha)) {
                    throw new TransferException("File contents changed during transfer: " + file.getFileName());
                }

                transfer.setStatus(TransferStatus.VERIFYING);
                notifyProgress(onProgress);

                NetworkProtocol.writeFileEnd(out, file.getIndex(), streamedSha);
                NetworkProtocol.FileAck ack = NetworkProtocol.readFileAck(in);

                if (ack.status() == NetworkProtocol.ACK_OK) {
                    file.setVerified(true);
                    file.setStatusMessage("Verified");
                } else if (ack.status() == NetworkProtocol.ACK_SKIPPED) {
                    file.setSkipped(true);
                    file.setStatusMessage(ack.message());
                } else {
                    throw new TransferException("Verification failed on receiver: " + ack.message());
                }

                if (file.getIndex() < transfer.getFileCount() - 1) {
                    transfer.setStatus(TransferStatus.TRANSFERRING);
                }
            }

            NetworkProtocol.TransferComplete complete = NetworkProtocol.readTransferComplete(in);
            if (!complete.success()) {
                throw new TransferException(complete.message());
            }

            transfer.setStatus(TransferStatus.COMPLETED);
            notifyProgress(onProgress);
        } catch (TransferException | NetworkException e) {
            if (transfer.isCancelRequested()) {
                markCancelled(transfer, "Cancelled by user.", onProgress);
            } else {
                LOGGER.log(Level.WARNING, "Outgoing transfer failed: " + e.getMessage(), e);
                transfer.setErrorMessage(e.getMessage());
                transfer.setStatus(TransferStatus.FAILED);
                notifyProgress(onProgress);
            }
        } catch (IOException e) {
            if (transfer.isCancelRequested()) {
                markCancelled(transfer, "Cancelled by user.", onProgress);
            } else {
                LOGGER.log(Level.WARNING, "Network error during outgoing transfer.", e);
                transfer.setErrorMessage("Transfer interrupted: " + e.getMessage());
                transfer.setStatus(TransferStatus.FAILED);
                notifyProgress(onProgress);
            }
        } finally {
            transfer.setActiveChannel(null);
            connectionManager.closeQuietly(socket);
        }
    }

    private void sendCancelQuietly(DataOutputStream out) {
        try {
            NetworkProtocol.writeCancel(out, "Cancelled by sender");
        } catch (IOException ignored) {
            // Socket may already be closing.
        }
    }

    private void markCancelled(Transfer transfer, String message, Runnable onProgress) {
        transfer.setErrorMessage(message);
        transfer.setStatus(TransferStatus.CANCELLED);
        notifyProgress(onProgress);
    }

    private void notifyProgress(Runnable onProgress) {
        if (onProgress != null) {
            onProgress.run();
        }
    }
}
