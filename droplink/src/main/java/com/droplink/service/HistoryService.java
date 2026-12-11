package com.droplink.service;

import com.droplink.config.AppConfig;
import com.droplink.model.HistoryEntry;
import com.droplink.model.TransferStatus;
import com.droplink.util.LoggerUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Manages persistent transfer history stored locally as JSON.
 */
public class HistoryService {

    private static final Logger LOGGER = LoggerUtil.getLogger(HistoryService.class);
    private static final String HISTORY_FILE_NAME = "history.json";

    private final Path historyFile;
    private final ObjectMapper objectMapper;
    private final List<HistoryEntry> entries = new ArrayList<>();
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    public HistoryService() {
        this(AppConfig.resolveDefaultDataDirectory());
    }

    public HistoryService(Path dataDirectory) {
        this.historyFile = dataDirectory.resolve(HISTORY_FILE_NAME);
        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .enable(SerializationFeature.INDENT_OUTPUT);
        loadFromDisk();
    }

    public synchronized void addEntry(HistoryEntry entry) {
        if (entry == null) {
            return;
        }
        entries.add(0, entry);
        saveToDisk();
        notifyListeners();
    }

    public synchronized List<HistoryEntry> getAllEntries() {
        return Collections.unmodifiableList(new ArrayList<>(entries));
    }

    public synchronized List<HistoryEntry> searchAndFilter(String query, TransferStatus statusFilter, LocalDate dateFilter) {
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        ZoneId zone = ZoneId.systemDefault();
        List<HistoryEntry> filtered = new ArrayList<>();

        for (HistoryEntry entry : entries) {
            if (statusFilter != null && entry.getFinalStatus() != statusFilter) {
                continue;
            }
            if (dateFilter != null && entry.getTimestamp() != null) {
                LocalDate entryDate = entry.getTimestamp().atZone(zone).toLocalDate();
                if (!entryDate.equals(dateFilter)) {
                    continue;
                }
            }
            if (!normalizedQuery.isEmpty() && !matchesQuery(entry, normalizedQuery)) {
                continue;
            }
            filtered.add(entry);
        }
        return filtered;
    }

    private boolean matchesQuery(HistoryEntry entry, String query) {
        if (entry.getRemoteDeviceName() != null
                && entry.getRemoteDeviceName().toLowerCase(Locale.ROOT).contains(query)) {
            return true;
        }
        if (entry.getRemoteIpAddress() != null
                && entry.getRemoteIpAddress().toLowerCase(Locale.ROOT).contains(query)) {
            return true;
        }
        if (entry.getFileNames() != null) {
            for (String fileName : entry.getFileNames()) {
                if (fileName != null && fileName.toLowerCase(Locale.ROOT).contains(query)) {
                    return true;
                }
            }
        }
        return false;
    }

    public synchronized void clearHistory() {
        entries.clear();
        saveToDisk();
        notifyListeners();
    }

    public synchronized long getCompletedCount() {
        long count = 0;
        for (HistoryEntry entry : entries) {
            if (entry.getFinalStatus() == TransferStatus.COMPLETED) {
                count++;
            }
        }
        return count;
    }

    public void addListener(Runnable listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    private void notifyListeners() {
        for (Runnable listener : listeners) {
            listener.run();
        }
    }

    private synchronized void loadFromDisk() {
        entries.clear();
        if (!Files.isRegularFile(historyFile)) {
            return;
        }
        try {
            List<HistoryEntry> loaded = objectMapper.readValue(
                    historyFile.toFile(), new TypeReference<>() {
                    });
            if (loaded != null) {
                entries.addAll(loaded);
            }
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Failed to read transfer history JSON.", e);
        }
    }

    private synchronized void saveToDisk() {
        try {
            Path parent = historyFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            objectMapper.writeValue(historyFile.toFile(), entries);
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Failed to persist transfer history JSON.", e);
        }
    }
}
