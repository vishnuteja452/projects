package com.droplink.service;

import com.droplink.config.AppConfig;
import com.droplink.exception.TransferException;
import com.droplink.model.HistoryEntry;
import com.droplink.model.TransferDirection;
import com.droplink.model.TransferStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsAndHistoryPersistenceTest {

    @TempDir
    Path tempDir;

    @Test
    void persistsAndValidatesSettings() throws TransferException {
        Path dataDir = tempDir.resolve("data");
        Path dlDir = tempDir.resolve("downloads");

        SettingsService svc = new SettingsService(dataDir);
        AppConfig cfg = svc.getConfig();
        cfg.setDeviceName("Workstation-01");
        cfg.setDownloadDirectory(dlDir.toString());
        cfg.setListeningPort(49100);
        cfg.setDiscoveryPort(49101);
        cfg.setTheme(AppConfig.THEME_DARK);
        svc.updateConfig(cfg);

        SettingsService reloaded = new SettingsService(dataDir);
        assertEquals("Workstation-01", reloaded.getConfig().getDeviceName());
        assertEquals(49100, reloaded.getConfig().getListeningPort());
        assertEquals(AppConfig.THEME_DARK, reloaded.getConfig().getTheme());

        AppConfig invalidPort = reloaded.getConfig();
        invalidPort.setListeningPort(80);
        assertThrows(TransferException.class, () -> reloaded.updateConfig(invalidPort));

        AppConfig samePorts = reloaded.getConfig();
        samePorts.setDiscoveryPort(samePorts.getListeningPort());
        assertThrows(TransferException.class, () -> reloaded.updateConfig(samePorts));
    }

    @Test
    void persistsSearchesFiltersAndClearsHistory() {
        Path dataDir = tempDir.resolve("history-data");
        HistoryService history = new HistoryService(dataDir);

        HistoryEntry e1 = new HistoryEntry();
        e1.setTransferId("tx-1");
        e1.setTimestamp(Instant.now());
        e1.setFileNames(List.of("budget.xlsx"));
        e1.setFileCount(1);
        e1.setTotalSizeBytes(2048);
        e1.setRemoteDeviceName("Laptop-A");
        e1.setRemoteIpAddress("192.168.1.10");
        e1.setDirection(TransferDirection.SENT);
        e1.setFinalStatus(TransferStatus.COMPLETED);
        e1.setDurationMillis(320);

        HistoryEntry e2 = new HistoryEntry();
        e2.setTransferId("tx-2");
        e2.setTimestamp(Instant.now().minusSeconds(86400 * 2));
        e2.setFileNames(List.of("archive.zip"));
        e2.setFileCount(1);
        e2.setTotalSizeBytes(50000);
        e2.setRemoteDeviceName("Desktop-B");
        e2.setRemoteIpAddress("192.168.1.25");
        e2.setDirection(TransferDirection.RECEIVED);
        e2.setFinalStatus(TransferStatus.FAILED);
        e2.setDurationMillis(1200);

        history.addEntry(e1);
        history.addEntry(e2);

        HistoryService reloaded = new HistoryService(dataDir);
        assertEquals(2, reloaded.getAllEntries().size());
        assertEquals(1, reloaded.getCompletedCount());
        assertEquals(1, reloaded.searchAndFilter("budget", null, null).size());
        assertEquals(1, reloaded.searchAndFilter("", TransferStatus.FAILED, null).size());

        LocalDate today = e1.getTimestamp().atZone(ZoneId.systemDefault()).toLocalDate();
        assertEquals(1, reloaded.searchAndFilter("", null, today).size());

        reloaded.clearHistory();
        assertTrue(new HistoryService(dataDir).getAllEntries().isEmpty());
    }
}
