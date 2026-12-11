package com.droplink.network;

import com.droplink.config.AppConfig;
import com.droplink.config.NetworkConfig;
import com.droplink.exception.NetworkException;
import com.droplink.exception.TransferException;
import com.droplink.model.ConflictResolution;
import com.droplink.model.Transfer;
import com.droplink.model.TransferDirection;
import com.droplink.model.TransferFile;
import com.droplink.model.TransferRequest;
import com.droplink.model.TransferStatus;
import com.droplink.security.TransferValidator;
import com.droplink.service.ChecksumService;
import com.droplink.service.FileService;
import com.droplink.util.FileUtils;
import com.droplink.util.LoggerUtil;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Multi-threaded TCP server accepting incoming file transfers with strict validation and explicit user approval.
 */
public class FileTransferServer {

    private static final Logger LOGGER = LoggerUtil.getLogger(FileTransferServer.class);

    public interface IncomingTransferHandler {
        ApprovalDecision requestApproval(TransferRequest request, Path defaultDestination);
    }

    public record ApprovalDecision(boolean accepted, Path destinationDirectory, ConflictResolution conflictResolution) {
        public static ApprovalDecision rejected() {
            return new ApprovalDecision(false, null, ConflictResolution.AUTO_RENAME);
        }
    }

    private final Supplier<AppConfig> configSupplier;
    private final FileService fileService;
    private final ChecksumService checksumService;
    private final IncomingTransferHandler approvalHandler;
    private final Consumer<Transfer> onTransferRegistered;
    private final Consumer<Transfer> onTransferUpdated;
    private final Consumer<Transfer> onTransferFinished;
    private final Runnable onServerStateChanged;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile ServerSocket serverSocket;
    private volatile int boundPort = -1;
    private Thread acceptThread;
    private ExecutorService clientExecutor;
    private volatile Semaphore concurrencyLimiter;

    public FileTransferServer(Supplier<AppConfig> configSupplier,
                              FileService fileService,
                              ChecksumService checksumService,
                              IncomingTransferHandler approvalHandler,
                              Consumer<Transfer> onTransferRegistered,
                              Consumer<Transfer> onTransferUpdated,
                              Consumer<Transfer> onTransferFinished,
                              Runnable onServerStateChanged) {
        this.configSupplier = configSupplier;
        this.fileService = fileService;
        this.checksumService = checksumService;
        this.approvalHandler = approvalHandler;
        this.onTransferRegistered = onTransferRegistered;
        this.onTransferUpdated = onTransferUpdated;
        this.onTransferFinished = onTransferFinished;
        this.onServerStateChanged = onServerStateChanged;
    }

    public synchronized void start(int port) throws NetworkException {
        start(port, null);
    }

    public synchronized void start(int port, InetAddress bindAddress) throws NetworkException {
        if (running.get()) {
            return;
        }
        AppConfig config = configSupplier.get();
        int maxConcurrent = Math.max(1, config.getMaxSimultaneousTransfers());
        this.concurrencyLimiter = new Semaphore(maxConcurrent);
        this.clientExecutor = Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r, "droplink-server-worker");
            t.setDaemon(true);
            return t;
        });

        try {
            ServerSocket ss = new ServerSocket();
            ss.setReuseAddress(true);
            if (bindAddress != null) {
                ss.bind(new InetSocketAddress(bindAddress, port));
            } else {
                ss.bind(new InetSocketAddress(port));
            }
            this.serverSocket = ss;
            this.boundPort = ss.getLocalPort();
            this.running.set(true);
        } catch (IOException e) {
            shutdownExecutor();
            throw new NetworkException("Failed to start server on port " + port + ": " + e.getMessage(), e);
        }

        acceptThread = new Thread(this::acceptLoop, "droplink-tcp-acceptor");
        acceptThread.setDaemon(true);
        acceptThread.start();

        LOGGER.info("FileTransferServer listening on port " + boundPort);
        notifyStateChanged();
    }

    public synchronized void stop() {
        if (!running.compareAndSet(true, false)) {
            return;
        }
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
                // Closing server socket wakes acceptLoop.
            }
        }
        boundPort = -1;
        shutdownExecutor();
        if (acceptThread != null) {
            acceptThread.interrupt();
            acceptThread = null;
        }
        LOGGER.info("FileTransferServer stopped.");
        notifyStateChanged();
    }

    public boolean isRunning() {
        return running.get();
    }

    public int getBoundPort() {
        return boundPort;
    }

    private void shutdownExecutor() {
        if (clientExecutor != null) {
            clientExecutor.shutdownNow();
            clientExecutor = null;
        }
    }

    private void acceptLoop() {
        while (running.get()) {
            try {
                Socket client = serverSocket.accept();
                if (!running.get()) {
                    closeQuietly(client);
                    break;
                }
                clientExecutor.submit(() -> handleClient(client));
            } catch (SocketException e) {
                if (running.get()) {
                    LOGGER.log(Level.WARNING, "Server accept socket error.", e);
                }
                break;
            } catch (IOException e) {
                if (running.get()) {
                    LOGGER.log(Level.WARNING, "Error accepting incoming TCP connection.", e);
                }
            }
        }
    }

    private void handleClient(Socket socket) {
        AppConfig config = configSupplier.get();
        int bufferSize = Math.max(NetworkConfig.MIN_BUFFER_SIZE,
                Math.min(config.getBufferSizeBytes(), NetworkConfig.MAX_BUFFER_SIZE));
        String remoteIp = socket.getInetAddress().getHostAddress();
        boolean acquired = false;
        Transfer transfer = null;
        Path activeTempFile = null;

        try {
            socket.setSoTimeout(NetworkConfig.SOCKET_SO_TIMEOUT_MS);
            socket.setTcpNoDelay(true);

            DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream(), bufferSize));
            DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream(), bufferSize));

            if (!concurrencyLimiter.tryAcquire()) {
                NetworkProtocol.writeTransferResponse(out, NetworkProtocol.RESP_REJECTED_BUSY,
                        "Receiver is busy with maximum simultaneous transfers.");
                return;
            }
            acquired = true;

            TransferRequest request = NetworkProtocol.readTransferRequest(in, remoteIp,
                    Math.max(1, config.getMaxIncomingFileCount()));

            if (request.getProtocolVersion() != NetworkConfig.PROTOCOL_VERSION) {
                NetworkProtocol.writeTransferResponse(out, NetworkProtocol.RESP_UNSUPPORTED_VERSION,
                        "Unsupported protocol version " + request.getProtocolVersion()
                                + " (expected " + NetworkConfig.PROTOCOL_VERSION + ").");
                return;
            }

            Path defaultDest = Paths.get(config.getDownloadDirectory());
            try {
                TransferValidator.validateIncomingRequest(request, config, defaultDest);
            } catch (TransferException ve) {
                byte code = ve.getMessage() != null && ve.getMessage().contains("limit")
                        ? NetworkProtocol.RESP_REJECTED_LIMIT_EXCEEDED
                        : NetworkProtocol.RESP_REJECTED_INVALID_METADATA;
                NetworkProtocol.writeTransferResponse(out, code, ve.getMessage());
                return;
            }

            transfer = new Transfer(
                    request.getTransferId(),
                    TransferDirection.RECEIVED,
                    request.getSenderDeviceName(),
                    remoteIp,
                    request.getSenderPort(),
                    request.getFiles(),
                    request.getTotalSizeBytes()
            );
            transfer.setActiveChannel(socket);
            transfer.setDestinationDirectory(defaultDest);
            transfer.setStatus(TransferStatus.WAITING_FOR_APPROVAL);
            onTransferRegistered.accept(transfer);

            ApprovalDecision decision = approvalHandler.requestApproval(request, defaultDest);
            if (decision == null || !decision.accepted()) {
                NetworkProtocol.writeTransferResponse(out, NetworkProtocol.RESP_REJECTED_BY_USER,
                        "Transfer rejected by recipient.");
                transfer.setErrorMessage("Rejected by recipient.");
                transfer.setStatus(TransferStatus.REJECTED);
                onTransferUpdated.accept(transfer);
                return;
            }

            Path chosenDest = decision.destinationDirectory() != null
                    ? decision.destinationDirectory()
                    : defaultDest;
            Files.createDirectories(chosenDest);
            TransferValidator.validateIncomingRequest(request, config, chosenDest);

            transfer.setDestinationDirectory(chosenDest);
            transfer.setConflictResolution(decision.conflictResolution() != null
                    ? decision.conflictResolution()
                    : ConflictResolution.AUTO_RENAME);

            NetworkProtocol.writeTransferResponse(out, NetworkProtocol.RESP_ACCEPTED, "Accepted");
            transfer.setStatus(TransferStatus.TRANSFERRING);
            onTransferUpdated.accept(transfer);

            byte[] buffer = new byte[bufferSize];
            long lastNotifyTime = 0L;

            for (TransferFile file : transfer.getFiles()) {
                if (transfer.isCancelRequested()) {
                    NetworkProtocol.writeCancel(out, "Cancelled by recipient");
                    transfer.setErrorMessage("Cancelled by user.");
                    transfer.setStatus(TransferStatus.CANCELLED);
                    onTransferUpdated.accept(transfer);
                    return;
                }

                transfer.setCurrentFileName(file.getFileName());
                onTransferUpdated.accept(transfer);

                byte frameType = in.readByte();
                if (frameType == NetworkProtocol.MSG_CANCEL) {
                    NetworkProtocol.readBoundedString(in, 256);
                    transfer.setErrorMessage("Cancelled by sender.");
                    transfer.setStatus(TransferStatus.CANCELLED);
                    onTransferUpdated.accept(transfer);
                    return;
                }
                if (frameType != NetworkProtocol.MSG_FILE_HEADER) {
                    throw new NetworkException("Expected FILE_HEADER, received frame: " + frameType);
                }

                int fileIndex = in.readInt();
                long fileSize = in.readLong();
                if (fileIndex != file.getIndex() || fileSize != file.getSizeBytes()) {
                    throw new TransferException("File header mismatch for " + file.getRelativePath());
                }

                Path targetPath = fileService.resolveDestinationWithConflict(
                        chosenDest, file.getRelativePath(), transfer.getConflictResolution());

                if (targetPath == null) {
                    // ConflictResolution.SKIP: drain incoming bytes safely without writing to disk.
                    drainFileChunks(in, fileSize, buffer, transfer, file, onTransferUpdated);
                    file.setSkipped(true);
                    file.setStatusMessage("Skipped (already exists)");
                    NetworkProtocol.writeFileAck(out, fileIndex, NetworkProtocol.ACK_SKIPPED, "Skipped existing file");
                    continue;
                }

                Path parentDir = targetPath.getParent();
                if (parentDir != null) {
                    Files.createDirectories(parentDir);
                }

                String tempName = "." + targetPath.getFileName() + "."
                        + transfer.getTransferId().substring(0, Math.min(8, transfer.getTransferId().length()))
                        + ".part";
                activeTempFile = parentDir != null ? parentDir.resolve(tempName) : Paths.get(tempName);

                MessageDigest digest = checksumService.createSha256Digest();
                long receivedForFile = 0L;

                try (OutputStream fileOut = new BufferedOutputStream(Files.newOutputStream(activeTempFile), bufferSize)) {
                    while (true) {
                        if (transfer.isCancelRequested()) {
                            throw new TransferException("Cancelled by user.");
                        }
                        byte nextFrame = in.readByte();
                        if (nextFrame == NetworkProtocol.MSG_CANCEL) {
                            NetworkProtocol.readBoundedString(in, 256);
                            transfer.setErrorMessage("Cancelled by sender.");
                            transfer.setStatus(TransferStatus.CANCELLED);
                            onTransferUpdated.accept(transfer);
                            return;
                        }
                        if (nextFrame == NetworkProtocol.MSG_FILE_END) {
                            break;
                        }
                        if (nextFrame != NetworkProtocol.MSG_FILE_CHUNK) {
                            throw new NetworkException("Unexpected frame while receiving file data: " + nextFrame);
                        }
                        int chunkLen = in.readInt();
                        if (chunkLen <= 0 || chunkLen > NetworkConfig.MAX_BUFFER_SIZE) {
                            throw new NetworkException("Invalid chunk length: " + chunkLen);
                        }
                        if (receivedForFile + chunkLen > fileSize) {
                            throw new TransferException("Received bytes exceed declared file size.");
                        }
                        readFullyChunks(in, buffer, chunkLen, fileOut, digest);
                        receivedForFile += chunkLen;
                        file.setTransferredBytes(receivedForFile);
                        transfer.addTransferredBytes(chunkLen);

                        long now = System.currentTimeMillis();
                        if (now - lastNotifyTime >= 100) {
                            lastNotifyTime = now;
                            onTransferUpdated.accept(transfer);
                        }
                    }
                }

                int endIdx = in.readInt();
                String endSha = NetworkProtocol.readBoundedString(in, 64);
                if (endIdx != fileIndex || receivedForFile != fileSize) {
                    throw new TransferException("Incomplete file received: " + file.getFileName());
                }

                transfer.setStatus(TransferStatus.VERIFYING);
                onTransferUpdated.accept(transfer);

                String actualSha = HexFormat.of().formatHex(digest.digest());
                if (!checksumService.verifyMatch(file.getSha256Hex(), actualSha)
                        || !checksumService.verifyMatch(endSha, actualSha)) {
                    FileUtils.deleteQuietly(activeTempFile);
                    activeTempFile = null;
                    String msg = "SHA-256 checksum mismatch for " + file.getFileName();
                    NetworkProtocol.writeFileAck(out, fileIndex, NetworkProtocol.ACK_ERROR, msg);
                    throw new TransferException(msg);
                }

                // Re-resolve if another concurrent transfer created the file while streaming.
                Path finalTarget = Files.exists(targetPath) && transfer.getConflictResolution() == ConflictResolution.AUTO_RENAME
                        ? FileUtils.resolveUniqueFilePath(targetPath)
                        : targetPath;
                Files.move(activeTempFile, finalTarget, StandardCopyOption.ATOMIC_MOVE);
                activeTempFile = null;

                file.setDestinationPath(finalTarget);
                file.setVerified(true);
                file.setStatusMessage("Verified");
                NetworkProtocol.writeFileAck(out, fileIndex, NetworkProtocol.ACK_OK, "Verified");

                if (fileIndex < transfer.getFileCount() - 1) {
                    transfer.setStatus(TransferStatus.TRANSFERRING);
                }
            }

            NetworkProtocol.writeTransferComplete(out, true, "Transfer completed and verified.");
            transfer.setStatus(TransferStatus.COMPLETED);
            onTransferUpdated.accept(transfer);

        } catch (TransferException | NetworkException e) {
            if (transfer != null) {
                if (transfer.isCancelRequested()) {
                    transfer.setErrorMessage("Cancelled by user.");
                    transfer.setStatus(TransferStatus.CANCELLED);
                } else {
                    transfer.setErrorMessage(e.getMessage());
                    transfer.setStatus(TransferStatus.FAILED);
                }
                onTransferUpdated.accept(transfer);
            }
            LOGGER.log(Level.WARNING, "Incoming transfer error from " + remoteIp + ": " + e.getMessage(), e);
        } catch (EOFException e) {
            if (transfer != null && transfer.getStatus().isActive()) {
                transfer.setErrorMessage(transfer.isCancelRequested()
                        ? "Cancelled by user."
                        : "Transfer interrupted: sender disconnected unexpectedly.");
                transfer.setStatus(transfer.isCancelRequested()
                        ? TransferStatus.CANCELLED
                        : TransferStatus.FAILED);
                onTransferUpdated.accept(transfer);
            }
        } catch (IOException e) {
            if (transfer != null && transfer.getStatus().isActive()) {
                if (transfer.isCancelRequested()) {
                    transfer.setErrorMessage("Cancelled by user.");
                    transfer.setStatus(TransferStatus.CANCELLED);
                } else {
                    transfer.setErrorMessage("Network error: " + e.getMessage());
                    transfer.setStatus(TransferStatus.FAILED);
                }
                onTransferUpdated.accept(transfer);
            }
            LOGGER.log(Level.WARNING, "I/O error handling incoming connection from " + remoteIp, e);
        } finally {
            FileUtils.deleteQuietly(activeTempFile);
            if (transfer != null) {
                transfer.setActiveChannel(null);
                if (transfer.getStatus().isTerminal()) {
                    onTransferFinished.accept(transfer);
                }
            }
            if (acquired) {
                concurrencyLimiter.release();
            }
            closeQuietly(socket);
        }
    }

    private void readFullyChunks(DataInputStream in, byte[] buffer, int chunkLen,
                                 OutputStream fileOut, MessageDigest digest) throws IOException {
        int remaining = chunkLen;
        while (remaining > 0) {
            int toRead = Math.min(remaining, buffer.length);
            in.readFully(buffer, 0, toRead);
            fileOut.write(buffer, 0, toRead);
            digest.update(buffer, 0, toRead);
            remaining -= toRead;
        }
    }

    private void drainFileChunks(DataInputStream in, long expectedSize, byte[] buffer,
                                 Transfer transfer, TransferFile file,
                                 Consumer<Transfer> onUpdate) throws IOException, NetworkException, TransferException {
        long drained = 0L;
        while (true) {
            byte frame = in.readByte();
            if (frame == NetworkProtocol.MSG_FILE_END) {
                break;
            }
            if (frame == NetworkProtocol.MSG_CANCEL) {
                NetworkProtocol.readBoundedString(in, 256);
                throw new TransferException("Cancelled by sender.");
            }
            if (frame != NetworkProtocol.MSG_FILE_CHUNK) {
                throw new NetworkException("Unexpected frame while skipping file: " + frame);
            }
            int len = in.readInt();
            if (len <= 0 || len > NetworkConfig.MAX_BUFFER_SIZE) {
                throw new NetworkException("Invalid chunk length: " + len);
            }
            int remaining = len;
            while (remaining > 0) {
                int toRead = Math.min(remaining, buffer.length);
                in.readFully(buffer, 0, toRead);
                remaining -= toRead;
            }
            drained += len;
            file.setTransferredBytes(drained);
            transfer.addTransferredBytes(len);
            onUpdate.accept(transfer);
        }
        in.readInt();
        NetworkProtocol.readBoundedString(in, 64);
        if (drained != expectedSize) {
            throw new TransferException("Skipped file byte count mismatch.");
        }
    }

    private void notifyStateChanged() {
        if (onServerStateChanged != null) {
            onServerStateChanged.run();
        }
    }

    private void closeQuietly(Socket socket) {
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {
                // Ignored.
            }
        }
    }
}
