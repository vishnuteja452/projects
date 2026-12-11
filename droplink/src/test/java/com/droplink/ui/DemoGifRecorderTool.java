package com.droplink.ui;

import com.droplink.config.AppConfig;
import com.droplink.model.ConflictResolution;
import com.droplink.model.Device;
import com.droplink.model.Transfer;
import com.droplink.model.TransferStatus;
import com.droplink.network.FileTransferServer;
import com.droplink.service.ChecksumService;
import com.droplink.service.DeviceService;
import com.droplink.service.FileService;
import com.droplink.service.HistoryService;
import com.droplink.service.SettingsService;
import com.droplink.service.TransferService;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;
import javax.swing.RepaintManager;
import javax.swing.SwingUtilities;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Container;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Runs a real two-instance localhost TCP transfer and captures an animated GIF demo
 * of DropLink working end-to-end for README / portfolio presentation.
 */
public final class DemoGifRecorderTool {

    private DemoGifRecorderTool() {
    }

    public static void main(String[] args) throws Exception {
        Path demoDir = Paths.get("docs", "demo");
        Files.createDirectories(demoDir);
        Path outGif = demoDir.resolve("droplink-demo.gif");

        Path tempRoot = Files.createTempDirectory("droplink-demo-gif-");
        Path senderData = tempRoot.resolve("sender-data");
        Path senderDl = tempRoot.resolve("sender-dl");
        Path receiverData = tempRoot.resolve("receiver-data");
        Path receiverDl = tempRoot.resolve("receiver-dl");
        Path sampleSrcDir = tempRoot.resolve("Release-Bundle");
        Files.createDirectories(senderDl);
        Files.createDirectories(receiverDl);
        Files.createDirectories(sampleSrcDir);

        // Create real payload files for an authentic streamed transfer
        byte[] payload = new byte[4 * 1024 * 1024]; // 4 MB
        new Random(7).nextBytes(payload);
        try (OutputStream os = Files.newOutputStream(sampleSrcDir.resolve("Project-Archive.bin"))) {
            os.write(payload);
        }
        Files.writeString(sampleSrcDir.resolve("Architecture-Notes.txt"),
                "DropLink peer-to-peer LAN transfer verified with SHA-256.");

        SettingsService senderSettings = new SettingsService(senderData);
        AppConfig sCfg = senderSettings.getConfig();
        sCfg.setDeviceName("Sender-Laptop");
        sCfg.setDownloadDirectory(senderDl.toString());
        sCfg.setListeningPort(49601);
        sCfg.setDiscoveryPort(49602);
        sCfg.setDiscoveryEnabled(false);
        sCfg.setAutoStartServer(false);
        sCfg.setBufferSizeBytes(32768);
        senderSettings.updateConfig(sCfg);

        SettingsService receiverSettings = new SettingsService(receiverData);
        AppConfig rCfg = receiverSettings.getConfig();
        rCfg.setDeviceName("Receiver-Desktop");
        rCfg.setDownloadDirectory(receiverDl.toString());
        rCfg.setListeningPort(49611);
        rCfg.setDiscoveryPort(49612);
        rCfg.setDiscoveryEnabled(false);
        rCfg.setAutoStartServer(false);
        rCfg.setBufferSizeBytes(32768);
        receiverSettings.updateConfig(rCfg);

        ThemeManager.applyTheme(AppConfig.THEME_LIGHT);

        HistoryService senderHistory = new HistoryService(senderData);
        HistoryService receiverHistory = new HistoryService(receiverData);
        DeviceService senderDevices = new DeviceService();
        senderDevices.registerOrUpdateDiscovered(new Device(
                "peer-recv", "Receiver-Desktop", "127.0.0.1", 49611,
                (short) 1, System.currentTimeMillis(), true, false));

        ChecksumService checksumService = new ChecksumService();
        FileService fileService = new FileService(checksumService);

        TransferService receiverService = new TransferService(
                receiverSettings, receiverHistory, new DeviceService(), fileService, checksumService);
        TransferService senderService = new TransferService(
                senderSettings, senderHistory, senderDevices, fileService, checksumService);

        CountDownLatch approvalLatch = new CountDownLatch(1);
        CountDownLatch transferDoneLatch = new CountDownLatch(1);
        List<Frame> frames = new ArrayList<>();

        MainFrame[] senderFrameRef = new MainFrame[1];
        MainFrame[] receiverFrameRef = new MainFrame[1];

        SwingUtilities.invokeAndWait(() -> {
            senderFrameRef[0] = new MainFrame(senderSettings, senderHistory, senderDevices, senderService);
            senderFrameRef[0].setSize(1200, 760);
            senderFrameRef[0].addNotify();
            senderFrameRef[0].validate();

            receiverFrameRef[0] = new MainFrame(receiverSettings, receiverHistory, new DeviceService(), receiverService);
            receiverFrameRef[0].setSize(1200, 760);
            receiverFrameRef[0].addNotify();
            receiverFrameRef[0].validate();
        });

        // Override incoming handler so we can capture the approval dialog frame cleanly during the real transfer
        receiverService.setIncomingTransferHandler((req, dest) -> {
            try {
                SwingUtilities.invokeAndWait(() -> {
                    IncomingTransferDialog dlg = new IncomingTransferDialog(receiverFrameRef[0], req, dest);
                    dlg.setSize(580, 500);
                    dlg.addNotify();
                    dlg.validate();
                    BufferedImage dlgImg = renderWithOverlay(
                            dlg.getContentPane(), 580, 470,
                            "Step 3: Receiver reviews Incoming Approval Dialog & clicks Accept");
                    frames.add(new Frame(scaleTo(dlgImg, 960, 608), 170));
                    dlg.dispose();
                });
            } catch (Exception ignored) {
                // Continue demo capture.
            }
            approvalLatch.countDown();
            return new FileTransferServer.ApprovalDecision(true, dest, ConflictResolution.AUTO_RENAME);
        });

        receiverService.startServer();

        // 1. Capture Dashboard & Nearby Devices
        SwingUtilities.invokeAndWait(() -> {
            senderFrameRef[0].showPage("Dashboard");
            frames.add(new Frame(captureScaled(senderFrameRef[0],
                    "Step 1: DropLink Dashboard (Local IP, Receiver Status, Live Stats)"), 150));

            senderFrameRef[0].showPage("Nearby Devices");
            frames.add(new Frame(captureScaled(senderFrameRef[0],
                    "Step 2: Nearby Devices (LAN Discovery + Manual IP Connection)"), 150));

            senderFrameRef[0].showPage("Send Files");
            frames.add(new Frame(captureScaled(senderFrameRef[0],
                    "Step 3: Starting real TCP transfer to Receiver-Desktop (127.0.0.1:49611)"), 120));
        });

        senderService.addObserver(new TransferService.TransferObserver() {
            @Override
            public void onTransfersChanged() {
                for (Transfer t : senderService.getTransfers()) {
                    if (t.getStatus().isTerminal()) {
                        transferDoneLatch.countDown();
                    }
                }
            }
        });

        // 2. Start real TCP transfer
        Transfer tx = senderService.sendPaths("127.0.0.1", 49611, "Receiver-Desktop", List.of(sampleSrcDir));
        approvalLatch.await(10, TimeUnit.SECONDS);

        // Capture live transfer frames while streaming
        long deadline = System.currentTimeMillis() + 10000;
        while (!tx.getStatus().isTerminal() && System.currentTimeMillis() < deadline) {
            SwingUtilities.invokeAndWait(() -> {
                senderFrameRef[0].showPage("Send Files");
                frames.add(new Frame(captureScaled(senderFrameRef[0],
                        "Step 4: Streaming chunks & tracking real-time progress (" + tx.getProgressPercent() + "%)"), 25));
            });
            Thread.sleep(60);
        }

        transferDoneLatch.await(10, TimeUnit.SECONDS);

        // 3. Capture Completed state, Receive view, History, and Settings
        SwingUtilities.invokeAndWait(() -> {
            senderFrameRef[0].showPage("Send Files");
            frames.add(new Frame(captureScaled(senderFrameRef[0],
                    "Step 5: Transfer Completed & SHA-256 Verified (" + tx.getStatus().getDisplayName() + ")"), 160));

            receiverFrameRef[0].showPage("Receive Files");
            frames.add(new Frame(captureScaled(receiverFrameRef[0],
                    "Step 6: Receiver verified SHA-256 checksums and saved files safely"), 150));

            senderFrameRef[0].showPage("Transfer History");
            frames.add(new Frame(captureScaled(senderFrameRef[0],
                    "Step 7: Persistent Transfer History with Search & Filtering"), 160));

            senderFrameRef[0].showPage("Settings");
            frames.add(new Frame(captureScaled(senderFrameRef[0],
                    "Step 8: Settings (Device Name, Ports, Limits, Light/Dark Theme)"), 150));

            senderFrameRef[0].dispose();
            receiverFrameRef[0].dispose();
        });

        senderService.shutdown();
        receiverService.shutdown();

        writeAnimatedGif(outGif, frames);
        System.out.println("Generated animated demo GIF (" + frames.size() + " frames, "
                + Files.size(outGif) + " bytes): " + outGif.toAbsolutePath());
    }

    private static BufferedImage captureScaled(MainFrame frame, String caption) {
        frame.getContentPane().setSize(1200, 760);
        validateRecursively(frame.getContentPane());
        BufferedImage full = renderWithOverlay(frame.getContentPane(), 1200, 760, caption);
        return scaleTo(full, 960, 608);
    }

    private static void validateRecursively(Container c) {
        c.doLayout();
        for (java.awt.Component child : c.getComponents()) {
            if (child instanceof Container sub) {
                validateRecursively(sub);
            }
        }
    }

    private static BufferedImage renderWithOverlay(Container component, int w, int h, String caption) {
        component.setSize(w, h);
        validateRecursively(component);
        RepaintManager rm = RepaintManager.currentManager(component);
        boolean wasDb = rm.isDoubleBufferingEnabled();
        rm.setDoubleBufferingEnabled(false);
        try {
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = img.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(ThemeManager.contentBg());
            g2.fillRect(0, 0, w, h);
            component.printAll(g2);

            // Subtle bottom caption bar for portfolio clarity
            g2.setColor(new Color(17, 24, 39, 230));
            g2.fillRoundRect(16, h - 42, w - 32, 30, 10, 10);
            g2.setColor(new Color(59, 130, 246));
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(16, h - 42, w - 32, 30, 10, 10);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
            g2.drawString(caption, 28, h - 22);
            g2.dispose();
            return img;
        } finally {
            rm.setDoubleBufferingEnabled(wasDb);
        }
    }

    private static BufferedImage scaleTo(BufferedImage src, int targetW, int targetH) {
        BufferedImage out = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = out.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setColor(new Color(248, 250, 252));
        g2.fillRect(0, 0, targetW, targetH);
        double scale = Math.min((double) targetW / src.getWidth(), (double) targetH / src.getHeight());
        int drawW = (int) Math.round(src.getWidth() * scale);
        int drawH = (int) Math.round(src.getHeight() * scale);
        int x = (targetW - drawW) / 2;
        int y = (targetH - drawH) / 2;
        g2.drawImage(src, x, y, drawW, drawH, null);
        g2.dispose();
        return out;
    }

    private static void writeAnimatedGif(Path outPath, List<Frame> frames) throws Exception {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("gif").next();
        ImageWriteParam param = writer.getDefaultWriteParam();
        ImageTypeSpecifier spec = ImageTypeSpecifier.createFromBufferedImageType(BufferedImage.TYPE_INT_RGB);

        try (ImageOutputStream ios = ImageIO.createImageOutputStream(outPath.toFile())) {
            writer.setOutput(ios);
            writer.prepareWriteSequence(null);

            for (int i = 0; i < frames.size(); i++) {
                Frame f = frames.get(i);
                IIOMetadata metadata = writer.getDefaultImageMetadata(spec, param);
                String metaFormatName = metadata.getNativeMetadataFormatName();
                IIOMetadataNode root = (IIOMetadataNode) metadata.getAsTree(metaFormatName);

                IIOMetadataNode gce = getOrCreateChild(root, "GraphicControlExtension");
                gce.setAttribute("disposalMethod", "none");
                gce.setAttribute("userInputFlag", "FALSE");
                gce.setAttribute("transparentColorFlag", "FALSE");
                gce.setAttribute("delayTime", String.valueOf(f.delayCs()));
                gce.setAttribute("transparentColorIndex", "0");

                if (i == 0) {
                    IIOMetadataNode appExtensions = getOrCreateChild(root, "ApplicationExtensions");
                    IIOMetadataNode appExt = new IIOMetadataNode("ApplicationExtension");
                    appExt.setAttribute("applicationID", "NETSCAPE");
                    appExt.setAttribute("authenticationCode", "2.0");
                    appExt.setUserObject(new byte[]{0x1, 0x0, 0x0}); // Infinite loop
                    appExtensions.appendChild(appExt);
                }

                metadata.setFromTree(metaFormatName, root);
                writer.writeToSequence(new IIOImage(f.image(), null, metadata), param);
            }
            writer.endWriteSequence();
        } finally {
            writer.dispose();
        }
    }

    private static IIOMetadataNode getOrCreateChild(IIOMetadataNode root, String name) {
        for (int i = 0; i < root.getLength(); i++) {
            if (root.item(i).getNodeName().equals(name)) {
                return (IIOMetadataNode) root.item(i);
            }
        }
        IIOMetadataNode node = new IIOMetadataNode(name);
        root.appendChild(node);
        return node;
    }

    private record Frame(BufferedImage image, int delayCs) {
    }
}
