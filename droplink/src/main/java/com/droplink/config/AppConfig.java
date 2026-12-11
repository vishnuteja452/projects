package com.droplink.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.net.InetAddress;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Persistent application configuration settings.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AppConfig {

    public static final String THEME_LIGHT = "Light";
    public static final String THEME_DARK = "Dark";

    private String deviceName;
    private String downloadDirectory;
    private int listeningPort;
    private int discoveryPort;
    private boolean discoveryEnabled;
    private int maxSimultaneousTransfers;
    private long maxIncomingFileSizeBytes;
    private int maxIncomingFileCount;
    private int bufferSizeBytes;
    private String theme;
    private boolean autoStartServer;

    public AppConfig() {
        this.deviceName = resolveDefaultDeviceName();
        this.downloadDirectory = resolveDefaultDownloadDir();
        this.listeningPort = NetworkConfig.DEFAULT_TCP_PORT;
        this.discoveryPort = NetworkConfig.DEFAULT_DISCOVERY_PORT;
        this.discoveryEnabled = true;
        this.maxSimultaneousTransfers = 4;
        this.maxIncomingFileSizeBytes = NetworkConfig.DEFAULT_MAX_FILE_SIZE_BYTES;
        this.maxIncomingFileCount = NetworkConfig.DEFAULT_MAX_FILES_PER_TRANSFER;
        this.bufferSizeBytes = NetworkConfig.DEFAULT_BUFFER_SIZE;
        this.theme = THEME_LIGHT;
        this.autoStartServer = true;
    }

    public AppConfig copy() {
        AppConfig copy = new AppConfig();
        copy.setDeviceName(this.deviceName);
        copy.setDownloadDirectory(this.downloadDirectory);
        copy.setListeningPort(this.listeningPort);
        copy.setDiscoveryPort(this.discoveryPort);
        copy.setDiscoveryEnabled(this.discoveryEnabled);
        copy.setMaxSimultaneousTransfers(this.maxSimultaneousTransfers);
        copy.setMaxIncomingFileSizeBytes(this.maxIncomingFileSizeBytes);
        copy.setMaxIncomingFileCount(this.maxIncomingFileCount);
        copy.setBufferSizeBytes(this.bufferSizeBytes);
        copy.setTheme(this.theme);
        copy.setAutoStartServer(this.autoStartServer);
        return copy;
    }

    public static Path resolveDefaultDataDirectory() {
        String userHome = System.getProperty("user.home", ".");
        return Paths.get(userHome, ".droplink");
    }

    private static String resolveDefaultDeviceName() {
        try {
            String host = InetAddress.getLocalHost().getHostName();
            if (host != null && !host.isBlank()) {
                return host;
            }
        } catch (Exception ignored) {
            // Fall back to system property when hostname resolution fails.
        }
        String user = System.getProperty("user.name", "DropLink-Device");
        return user + "-PC";
    }

    private static String resolveDefaultDownloadDir() {
        String userHome = System.getProperty("user.home", ".");
        return Paths.get(userHome, "Downloads", "DropLink").toString();
    }

    public String getDeviceName() {
        return deviceName;
    }

    public void setDeviceName(String deviceName) {
        this.deviceName = deviceName;
    }

    public String getDownloadDirectory() {
        return downloadDirectory;
    }

    public void setDownloadDirectory(String downloadDirectory) {
        this.downloadDirectory = downloadDirectory;
    }

    public int getListeningPort() {
        return listeningPort;
    }

    public void setListeningPort(int listeningPort) {
        this.listeningPort = listeningPort;
    }

    public int getDiscoveryPort() {
        return discoveryPort;
    }

    public void setDiscoveryPort(int discoveryPort) {
        this.discoveryPort = discoveryPort;
    }

    public boolean isDiscoveryEnabled() {
        return discoveryEnabled;
    }

    public void setDiscoveryEnabled(boolean discoveryEnabled) {
        this.discoveryEnabled = discoveryEnabled;
    }

    public int getMaxSimultaneousTransfers() {
        return maxSimultaneousTransfers;
    }

    public void setMaxSimultaneousTransfers(int maxSimultaneousTransfers) {
        this.maxSimultaneousTransfers = maxSimultaneousTransfers;
    }

    public long getMaxIncomingFileSizeBytes() {
        return maxIncomingFileSizeBytes;
    }

    public void setMaxIncomingFileSizeBytes(long maxIncomingFileSizeBytes) {
        this.maxIncomingFileSizeBytes = maxIncomingFileSizeBytes;
    }

    public int getMaxIncomingFileCount() {
        return maxIncomingFileCount;
    }

    public void setMaxIncomingFileCount(int maxIncomingFileCount) {
        this.maxIncomingFileCount = maxIncomingFileCount;
    }

    public int getBufferSizeBytes() {
        return bufferSizeBytes;
    }

    public void setBufferSizeBytes(int bufferSizeBytes) {
        this.bufferSizeBytes = bufferSizeBytes;
    }

    public String getTheme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = theme;
    }

    public boolean isAutoStartServer() {
        return autoStartServer;
    }

    public void setAutoStartServer(boolean autoStartServer) {
        this.autoStartServer = autoStartServer;
    }
}
