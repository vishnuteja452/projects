package com.droplink.service;

import com.droplink.config.AppConfig;
import com.droplink.config.NetworkConfig;
import com.droplink.exception.TransferException;
import com.droplink.util.LoggerUtil;
import com.droplink.util.NetworkUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Loads, validates, and persists AppConfig settings to local JSON storage.
 */
public class SettingsService {

    private static final Logger LOGGER = LoggerUtil.getLogger(SettingsService.class);
    private static final String SETTINGS_FILE_NAME = "settings.json";

    private final Path settingsFile;
    private final ObjectMapper objectMapper;
    private volatile AppConfig currentConfig;

    public SettingsService() {
        this(AppConfig.resolveDefaultDataDirectory());
    }

    public SettingsService(Path dataDirectory) {
        this.settingsFile = dataDirectory.resolve(SETTINGS_FILE_NAME);
        this.objectMapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
        this.currentConfig = loadOrCreateDefault();
    }

    public synchronized AppConfig getConfig() {
        return currentConfig.copy();
    }

    public synchronized void updateConfig(AppConfig updated) throws TransferException {
        validate(updated);
        save(updated);
        this.currentConfig = updated.copy();
    }

    public void validate(AppConfig config) throws TransferException {
        if (config == null) {
            throw new TransferException("Settings cannot be null.");
        }
        if (config.getDeviceName() == null || config.getDeviceName().isBlank()) {
            throw new TransferException("Device name cannot be empty.");
        }
        if (config.getDeviceName().length() > 64) {
            throw new TransferException("Device name must be 64 characters or fewer.");
        }
        if (!NetworkUtils.isValidPort(config.getListeningPort())) {
            throw new TransferException("Listening port must be between 1024 and 65535.");
        }
        if (!NetworkUtils.isValidPort(config.getDiscoveryPort())) {
            throw new TransferException("Discovery port must be between 1024 and 65535.");
        }
        if (config.getListeningPort() == config.getDiscoveryPort()) {
            throw new TransferException("Listening TCP port and discovery UDP port must be different.");
        }
        if (config.getDownloadDirectory() == null || config.getDownloadDirectory().isBlank()) {
            throw new TransferException("Download directory cannot be empty.");
        }
        Path downloadDir = Paths.get(config.getDownloadDirectory());
        try {
            Files.createDirectories(downloadDir);
        } catch (IOException e) {
            throw new TransferException("Cannot create download directory: " + downloadDir, e);
        }
        if (!Files.isDirectory(downloadDir) || !isDirectoryWritable(downloadDir)) {
            throw new TransferException("Download directory is not writable: " + downloadDir);
        }
        if (config.getMaxSimultaneousTransfers() < 1 || config.getMaxSimultaneousTransfers() > 16) {
            throw new TransferException("Max simultaneous transfers must be between 1 and 16.");
        }
        if (config.getMaxIncomingFileSizeBytes() < 1024) {
            throw new TransferException("Max incoming file size must be at least 1 KB.");
        }
        if (config.getMaxIncomingFileCount() < 1 || config.getMaxIncomingFileCount() > 100000) {
            throw new TransferException("Max incoming file count must be between 1 and 100000.");
        }
        if (config.getBufferSizeBytes() < NetworkConfig.MIN_BUFFER_SIZE
                || config.getBufferSizeBytes() > NetworkConfig.MAX_BUFFER_SIZE) {
            throw new TransferException("Buffer size must be between "
                    + NetworkConfig.MIN_BUFFER_SIZE + " and " + NetworkConfig.MAX_BUFFER_SIZE + " bytes.");
        }
        if (!AppConfig.THEME_LIGHT.equals(config.getTheme())
                && !AppConfig.THEME_DARK.equals(config.getTheme())) {
            config.setTheme(AppConfig.THEME_LIGHT);
        }
    }

    private boolean isDirectoryWritable(Path dir) {
        if (Files.isWritable(dir)) {
            return true;
        }
        // Windows ACL checks in Files.isWritable can report false negatives on writable folders.
        try {
            Path probe = Files.createTempFile(dir, ".droplink-write-test-", ".tmp");
            Files.deleteIfExists(probe);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private AppConfig loadOrCreateDefault() {
        if (Files.isRegularFile(settingsFile)) {
            try {
                AppConfig loaded = objectMapper.readValue(settingsFile.toFile(), AppConfig.class);
                validate(loaded);
                return loaded;
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "Failed to load settings file, falling back to defaults.", e);
            }
        }
        AppConfig defaults = new AppConfig();
        try {
            save(defaults);
        } catch (TransferException e) {
            LOGGER.log(Level.WARNING, "Unable to persist default settings.", e);
        }
        return defaults;
    }

    private void save(AppConfig config) throws TransferException {
        try {
            Path parent = settingsFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            objectMapper.writeValue(settingsFile.toFile(), config);
        } catch (IOException e) {
            throw new TransferException("Failed to save settings to disk.", e);
        }
    }
}
