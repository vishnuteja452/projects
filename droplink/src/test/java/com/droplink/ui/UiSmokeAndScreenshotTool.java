package com.droplink.ui;

import com.droplink.config.AppConfig;
import com.droplink.model.Device;
import com.droplink.model.HistoryEntry;
import com.droplink.model.TransferDirection;
import com.droplink.model.TransferFile;
import com.droplink.model.TransferRequest;
import com.droplink.model.TransferStatus;
import com.droplink.service.ChecksumService;
import com.droplink.service.DeviceService;
import com.droplink.service.FileService;
import com.droplink.service.HistoryService;
import com.droplink.service.SettingsService;
import com.droplink.service.TransferService;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.List;

/**
 * Offscreen Swing smoke-test and screenshot generator for DropLink documentation.
 * Uses isolated temporary directories so user settings and history are untouched.
 */
public final class UiSmokeAndScreenshotTool {

    private UiSmokeAndScreenshotTool() {
    }

    public static void main(String[] args) throws Exception {
        Path outputDir = Paths.get("docs", "screenshots");
        Files.createDirectories(outputDir);

        Path tempRoot = Files.createTempDirectory("droplink-ui-preview-");
        Path dataDir = tempRoot.resolve("data");
        Path dlDir = tempRoot.resolve("downloads");
        Files.createDirectories(dlDir);

        SettingsService settingsService = new SettingsService(dataDir);
        AppConfig cfg = settingsService.getConfig();
        cfg.setDeviceName("Workstation-Demo");
        cfg.setDownloadDirectory(dlDir.toString());
        cfg.setListeningPort(49555);
        cfg.setDiscoveryPort(49556);
        cfg.setDiscoveryEnabled(false);
        cfg.setAutoStartServer(false);
        settingsService.updateConfig(cfg);
        ThemeManager.applyTheme(cfg.getTheme());

        HistoryService historyService = new HistoryService(dataDir);
        HistoryEntry sample1 = new HistoryEntry();
        sample1.setTransferId("demo-tx-1001");
        sample1.setTimestamp(Instant.now().minusSeconds(600));
        sample1.setFileNames(List.of("Quarterly-Report.pdf", "Charts/Q4-Revenue.png"));
        sample1.setFileCount(2);
        sample1.setTotalSizeBytes(4_820_112L);
        sample1.setRemoteDeviceName("ThinkPad-X1");
        sample1.setRemoteIpAddress("192.168.1.42");
        sample1.setDirection(TransferDirection.SENT);
        sample1.setFinalStatus(TransferStatus.COMPLETED);
        sample1.setDurationMillis(840);
        historyService.addEntry(sample1);

        DeviceService deviceService = new DeviceService();
        deviceService.registerOrUpdateDiscovered(new Device(
                "peer-1", "ThinkPad-X1", "192.168.1.42", 48555,
                (short) 1, System.currentTimeMillis(), true, false));
        deviceService.registerOrUpdateDiscovered(new Device(
                "peer-2", "Studio-MacBook", "192.168.1.88", 48555,
                (short) 1, System.currentTimeMillis(), true, false));

        ChecksumService checksumService = new ChecksumService();
        FileService fileService = new FileService(checksumService);
        TransferService transferService = new TransferService(
                settingsService, historyService, deviceService, fileService, checksumService);
        transferService.startServer();

        SwingUtilities.invokeAndWait(() -> {
            MainFrame frame = new MainFrame(settingsService, historyService, deviceService, transferService);
            frame.setSize(1200, 760);
            frame.addNotify();
            frame.validate();

            try {
                capturePage(frame, "Dashboard", outputDir.resolve("dashboard.png"));
                capturePage(frame, "Send Files", outputDir.resolve("send-files.png"));
                capturePage(frame, "Receive Files", outputDir.resolve("receive-files.png"));
                capturePage(frame, "Nearby Devices", outputDir.resolve("nearby-devices.png"));
                capturePage(frame, "Transfer History", outputDir.resolve("transfer-history.png"));
                capturePage(frame, "Settings", outputDir.resolve("settings.png"));

                TransferRequest sampleReq = new TransferRequest(
                        "demo-req-1", (short) 1, "ThinkPad-X1", "192.168.1.42", 48555,
                        List.of(
                                new TransferFile(0, "Design/Architecture.pdf", "Architecture.pdf", 2_450_000L, "a".repeat(64)),
                                new TransferFile(1, "Design/Mockup.png", "Mockup.png", 1_120_000L, "b".repeat(64))
                        ),
                        3_570_000L
                );
                IncomingTransferDialog dialog = new IncomingTransferDialog(frame, sampleReq, dlDir);
                dialog.setSize(580, 500);
                dialog.addNotify();
                dialog.validate();
                renderComponentToPng(dialog.getContentPane(), outputDir.resolve("incoming-approval-dialog.png"), 580, 470);
                dialog.dispose();
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            } finally {
                frame.dispose();
            }
        });

        transferService.shutdown();
        System.out.println("Screenshots generated in: " + outputDir.toAbsolutePath());
    }

    private static void capturePage(MainFrame frame, String pageName, Path target) throws Exception {
        frame.showPage(pageName);
        frame.getContentPane().setSize(1200, 760);
        frame.getContentPane().doLayout();
        validateRecursively(frame.getContentPane());
        renderComponentToPng(frame.getContentPane(), target, 1200, 760);
    }

    private static void validateRecursively(java.awt.Container c) {
        c.doLayout();
        for (java.awt.Component child : c.getComponents()) {
            if (child instanceof java.awt.Container sub) {
                validateRecursively(sub);
            }
        }
    }

    private static void renderComponentToPng(java.awt.Container component, Path target, int w, int h) throws Exception {
        component.setSize(w, h);
        validateRecursively(component);
        javax.swing.RepaintManager rm = javax.swing.RepaintManager.currentManager(component);
        boolean wasDb = rm.isDoubleBufferingEnabled();
        rm.setDoubleBufferingEnabled(false);
        try {
            BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = image.createGraphics();
            component.printAll(g2);
            g2.dispose();
            ImageIO.write(image, "PNG", target.toFile());
        } finally {
            rm.setDoubleBufferingEnabled(wasDb);
        }
    }
}
