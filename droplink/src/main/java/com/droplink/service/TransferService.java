package com.droplink.service;

import com.droplink.config.AppConfig;
import com.droplink.config.NetworkConfig;
import com.droplink.exception.NetworkException;
import com.droplink.exception.TransferException;
import com.droplink.model.Device;
import com.droplink.model.HistoryEntry;
import com.droplink.model.Transfer;
import com.droplink.model.TransferDirection;
import com.droplink.model.TransferFile;
import com.droplink.model.TransferStatus;
import com.droplink.network.ConnectionManager;
import com.droplink.network.DeviceDiscoveryListener;
import com.droplink.network.FileTransferClient;
import com.droplink.network.FileTransferServer;
import com.droplink.network.NetworkDiscovery;
import com.droplink.util.FileUtils;
import com.droplink.util.LoggerUtil;
import com.droplink.util.NetworkUtils;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Coordinates outgoing/incoming transfers, TCP server lifecycle, UDP discovery, and history persistence.
 */
public class TransferService implements DeviceDiscoveryListener {

    private static final Logger LOGGER = LoggerUtil.getLogger(TransferService.class);

    public interface TransferObserver {
        void onTransfersChanged();
        default void onServerStatusChanged(boolean running, int port) {}
        default void onDiscoveryMessage(String message) {}
    }

    private final SettingsService settingsService;
    private final HistoryService historyService;
    private final DeviceService deviceService;
    private final FileService fileService;
    private final ChecksumService checksumService;
    private final ConnectionManager connectionManager;
    private final FileTransferClient transferClient;

    private final Map<String, Transfer> transfers = new ConcurrentHashMap<>();
    private final java.util.Set<String> recordedHistoryIds = ConcurrentHashMap.newKeySet();
    private final List<Transfer> orderedTransfers = new CopyOnWriteArrayList<>();
    private final List<TransferObserver> observers = new CopyOnWriteArrayList<>();

    private volatile FileTransferServer.IncomingTransferHandler approvalHandler;
    private volatile FileTransferServer transferServer;
    private volatile NetworkDiscovery networkDiscovery;
    private ExecutorService outgoingExecutor;

    public TransferService(SettingsService settingsService,
                           HistoryService historyService,
                           DeviceService deviceService,
                           FileService fileService,
                           ChecksumService checksumService) {
        this.settingsService = settingsService;
        this.historyService = historyService;
        this.deviceService = deviceService;
        this.fileService = fileService;
        this.checksumService = checksumService;
        this.connectionManager = new ConnectionManager();
        this.transferClient = new FileTransferClient(connectionManager, fileService, checksumService);
        this.approvalHandler = (req, dest) -> FileTransferServer.ApprovalDecision.rejected();

        initExecutor(settingsService.getConfig().getMaxSimultaneousTransfers());
    }

    private void initExecutor(int maxThreads) {
        int poolSize = Math.max(1, Math.min(maxThreads, 16));
        this.outgoingExecutor = Executors.newFixedThreadPool(poolSize, r -> {
            Thread t = new Thread(r, "droplink-send-worker");
            t.setDaemon(true);
            return t;
        });
    }

    public void setIncomingTransferHandler(FileTransferServer.IncomingTransferHandler handler) {
        this.approvalHandler = handler != null
                ? handler
                : (req, dest) -> FileTransferServer.ApprovalDecision.rejected();
    }

    public synchronized void startNetworking() {
        AppConfig config = settingsService.getConfig();
        if (config.isAutoStartServer()) {
            try {
                startServer();
            } catch (NetworkException e) {
                LOGGER.log(Level.WARNING, "Could not auto-start receiving server.", e);
            }
        }
        if (config.isDiscoveryEnabled()) {
            startDiscovery();
        }
    }

    public synchronized void startServer() throws NetworkException {
        if (transferServer != null && transferServer.isRunning()) {
            return;
        }
        AppConfig config = settingsService.getConfig();
        transferServer = new FileTransferServer(
                settingsService::getConfig,
                fileService,
                checksumService,
                (req, dest) -> approvalHandler.requestApproval(req, dest),
                this::registerTransfer,
                t -> notifyObservers(),
                this::recordFinishedTransfer,
                () -> notifyServerStatus(isServerRunning(), getServerPort())
        );
        transferServer.start(config.getListeningPort());
    }

    public synchronized void stopServer() {
        if (transferServer != null) {
            transferServer.stop();
        }
        notifyServerStatus(false, -1);
    }

    public boolean isServerRunning() {
        return transferServer != null && transferServer.isRunning();
    }

    public int getServerPort() {
        return transferServer != null && transferServer.isRunning()
                ? transferServer.getBoundPort()
                : settingsService.getConfig().getListeningPort();
    }

    public synchronized void startDiscovery() {
        if (networkDiscovery != null && networkDiscovery.isRunning()) {
            return;
        }
        networkDiscovery = new NetworkDiscovery(
                this,
                () -> settingsService.getConfig().getDeviceName(),
                this::getServerPort,
                this::isServerRunning
        );
        networkDiscovery.start(settingsService.getConfig().getDiscoveryPort());
    }

    public synchronized void stopDiscovery() {
        if (networkDiscovery != null) {
            networkDiscovery.stop();
            networkDiscovery = null;
        }
        deviceService.clearDiscoveredDevices();
    }

    public boolean isDiscoveryRunning() {
        return networkDiscovery != null && networkDiscovery.isRunning();
    }

    public void refreshDiscovery() {
        if (networkDiscovery != null && networkDiscovery.isRunning()) {
            networkDiscovery.broadcastOnce();
        }
    }

    public synchronized void applyUpdatedSettings(AppConfig newConfig, boolean restartServerIfNeeded)
            throws TransferException, NetworkException {
        AppConfig oldConfig = settingsService.getConfig();
        settingsService.updateConfig(newConfig);

        boolean portChanged = oldConfig.getListeningPort() != newConfig.getListeningPort()
                || oldConfig.getMaxSimultaneousTransfers() != newConfig.getMaxSimultaneousTransfers();

        if (isServerRunning() && (portChanged || restartServerIfNeeded)) {
            stopServer();
            startServer();
        }

        if (oldConfig.getMaxSimultaneousTransfers() != newConfig.getMaxSimultaneousTransfers()) {
            outgoingExecutor.shutdown();
            initExecutor(newConfig.getMaxSimultaneousTransfers());
        }

        if (newConfig.isDiscoveryEnabled()) {
            if (oldConfig.getDiscoveryPort() != newConfig.getDiscoveryPort() && isDiscoveryRunning()) {
                stopDiscovery();
            }
            startDiscovery();
        } else {
            stopDiscovery();
        }
    }

    public Transfer sendPaths(String remoteIp, int remotePort, String remoteDeviceName, List<Path> selectedPaths)
            throws TransferException {
        if (!NetworkUtils.isValidIpOrHost(remoteIp)) {
            throw new TransferException("Enter a valid target IP address or hostname.");
        }
        if (!NetworkUtils.isValidPort(remotePort)) {
            throw new TransferException("Enter a valid target port (1024-65535).");
        }

        List<TransferFile> files = fileService.collectFiles(selectedPaths);
        long totalBytes = 0L;
        for (TransferFile file : files) {
            totalBytes += file.getSizeBytes();
        }

        String displayRemote = (remoteDeviceName == null || remoteDeviceName.isBlank())
                ? remoteIp.trim()
                : remoteDeviceName.trim();

        Transfer transfer = new Transfer(
                FileUtils.generateSecureId(),
                TransferDirection.SENT,
                displayRemote,
                remoteIp.trim(),
                remotePort,
                files,
                totalBytes
        );

        registerTransfer(transfer);

        AppConfig configSnapshot = settingsService.getConfig();
        outgoingExecutor.submit(() -> {
            try {
                transferClient.executeSend(transfer, configSnapshot, this::notifyObservers);
            } finally {
                recordFinishedTransfer(transfer);
                notifyObservers();
            }
        });

        return transfer;
    }

    public void cancelTransfer(String transferId) {
        Transfer transfer = transfers.get(transferId);
        if (transfer != null && transfer.getStatus().isActive()) {
            transfer.requestCancel();
            if (transfer.getStatus() == TransferStatus.PENDING) {
                transfer.setErrorMessage("Cancelled by user.");
                transfer.setStatus(TransferStatus.CANCELLED);
                recordFinishedTransfer(transfer);
            }
            notifyObservers();
        }
    }

    public List<Transfer> getTransfers() {
        return Collections.unmodifiableList(new ArrayList<>(orderedTransfers));
    }

    public int getActiveTransferCount() {
        int count = 0;
        for (Transfer t : orderedTransfers) {
            if (t.getStatus().isActive()) {
                count++;
            }
        }
        return count;
    }

    public void clearCompletedTransfersFromView() {
        orderedTransfers.removeIf(t -> t.getStatus().isTerminal());
        transfers.entrySet().removeIf(e -> e.getValue().getStatus().isTerminal());
        notifyObservers();
    }

    public void addObserver(TransferObserver observer) {
        if (observer != null) {
            observers.add(observer);
        }
    }

    public void shutdown() {
        LOGGER.info("Shutting down DropLink TransferService...");
        for (Transfer t : orderedTransfers) {
            if (t.getStatus().isActive()) {
                t.requestCancel();
            }
        }
        stopDiscovery();
        stopServer();
        if (outgoingExecutor != null) {
            outgoingExecutor.shutdownNow();
        }
    }

    @Override
    public void onDeviceDiscovered(Device device) {
        deviceService.registerOrUpdateDiscovered(device);
    }

    @Override
    public void onDevicesPruned() {
        deviceService.pruneExpiredDevices(NetworkConfig.DEVICE_TIMEOUT_MS);
    }

    @Override
    public void onDiscoveryError(String message) {
        for (TransferObserver obs : observers) {
            obs.onDiscoveryMessage(message);
        }
    }

    private void registerTransfer(Transfer transfer) {
        transfers.put(transfer.getTransferId(), transfer);
        orderedTransfers.add(0, transfer);
        notifyObservers();
    }

    private void recordFinishedTransfer(Transfer transfer) {
        if (transfer != null && transfer.getStatus().isTerminal()
                && recordedHistoryIds.add(transfer.getTransferId())) {
            historyService.addEntry(HistoryEntry.fromTransfer(transfer));
        }
    }

    private void notifyObservers() {
        for (TransferObserver observer : observers) {
            observer.onTransfersChanged();
        }
    }

    private void notifyServerStatus(boolean running, int port) {
        for (TransferObserver observer : observers) {
            observer.onServerStatusChanged(running, port);
        }
    }
}
