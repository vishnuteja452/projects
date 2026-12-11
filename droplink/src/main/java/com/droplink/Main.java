package com.droplink;

import com.droplink.service.ChecksumService;
import com.droplink.service.DeviceService;
import com.droplink.service.FileService;
import com.droplink.service.HistoryService;
import com.droplink.service.SettingsService;
import com.droplink.service.TransferService;
import com.droplink.ui.MainFrame;
import com.droplink.ui.ThemeManager;
import com.droplink.util.LoggerUtil;

import javax.swing.SwingUtilities;
import java.util.logging.Logger;

/**
 * DropLink application entry point.
 */
public final class Main {

    private static final Logger LOGGER = LoggerUtil.getLogger(Main.class);

    private Main() {
    }

    public static void main(String[] args) {
        LoggerUtil.init();
        LOGGER.info("Starting DropLink...");

        SettingsService settingsService = new SettingsService();
        ThemeManager.applyTheme(settingsService.getConfig().getTheme());

        HistoryService historyService = new HistoryService();
        DeviceService deviceService = new DeviceService();
        ChecksumService checksumService = new ChecksumService();
        FileService fileService = new FileService(checksumService);
        TransferService transferService = new TransferService(
                settingsService, historyService, deviceService, fileService, checksumService);

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame(settingsService, historyService, deviceService, transferService);
            frame.setVisible(true);
            transferService.startNetworking();
        });
    }
}
