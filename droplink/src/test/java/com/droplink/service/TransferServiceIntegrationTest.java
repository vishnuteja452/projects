package com.droplink.service;

import com.droplink.config.AppConfig;
import com.droplink.model.ConflictResolution;
import com.droplink.model.Transfer;
import com.droplink.model.TransferStatus;
import com.droplink.network.FileTransferServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransferServiceIntegrationTest {

    @TempDir
    Path tempDir;

    private TransferService senderService;
    private TransferService receiverService;

    @AfterEach
    void cleanup() {
        if (senderService != null) {
            senderService.shutdown();
        }
        if (receiverService != null) {
            receiverService.shutdown();
        }
    }

    @Test
    void completesEndToEndTransferAndPersistsHistory() throws Exception {
        Path senderData = tempDir.resolve("sender-data");
        Path senderDownloads = tempDir.resolve("sender-downloads");
        Path receiverData = tempDir.resolve("receiver-data");
        Path receiverDownloads = tempDir.resolve("receiver-downloads");
        Files.createDirectories(senderDownloads);
        Files.createDirectories(receiverDownloads);

        SettingsService senderSettings = new SettingsService(senderData);
        AppConfig sCfg = senderSettings.getConfig();
        sCfg.setDeviceName("Sender-Node");
        sCfg.setDownloadDirectory(senderDownloads.toString());
        sCfg.setDiscoveryEnabled(false);
        sCfg.setAutoStartServer(false);
        senderSettings.updateConfig(sCfg);

        SettingsService receiverSettings = new SettingsService(receiverData);
        AppConfig rCfg = receiverSettings.getConfig();
        rCfg.setDeviceName("Receiver-Node");
        rCfg.setDownloadDirectory(receiverDownloads.toString());
        rCfg.setListeningPort(0); // ephemeral in test? Settings validates 1024..65535, so pick a high port:
        rCfg.setListeningPort(49234);
        rCfg.setDiscoveryPort(49235);
        rCfg.setDiscoveryEnabled(false);
        receiverSettings.updateConfig(rCfg);

        HistoryService senderHistory = new HistoryService(senderData);
        HistoryService receiverHistory = new HistoryService(receiverData);
        ChecksumService checksumService = new ChecksumService();
        FileService fileService = new FileService(checksumService);

        receiverService = new TransferService(
                receiverSettings, receiverHistory, new DeviceService(), fileService, checksumService);
        receiverService.setIncomingTransferHandler((req, dest) ->
                new FileTransferServer.ApprovalDecision(true, dest, ConflictResolution.AUTO_RENAME));
        receiverService.startServer();

        senderService = new TransferService(
                senderSettings, senderHistory, new DeviceService(), fileService, checksumService);

        CountDownLatch finishedLatch = new CountDownLatch(1);
        senderService.addObserver(new TransferService.TransferObserver() {
            @Override
            public void onTransfersChanged() {
                for (Transfer t : senderService.getTransfers()) {
                    if (t.getStatus().isTerminal()) {
                        finishedLatch.countDown();
                    }
                }
            }
        });

        Path sourceFile = tempDir.resolve("presentation.txt");
        Files.writeString(sourceFile, "End-to-end DropLink TransferService verification");

        Transfer tx = senderService.sendPaths("127.0.0.1", receiverService.getServerPort(),
                "Receiver-Node", List.of(sourceFile));

        assertTrue(finishedLatch.await(10, TimeUnit.SECONDS));
        assertEquals(TransferStatus.COMPLETED, tx.getStatus());
        assertTrue(Files.isRegularFile(receiverDownloads.resolve("presentation.txt")));
        assertEquals(1, senderHistory.getCompletedCount());
        assertEquals(1, receiverHistory.getCompletedCount());
    }
}
