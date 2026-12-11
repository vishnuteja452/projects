package com.droplink.config;

/**
 * Constants and defaults for TCP file transfer and UDP discovery networking.
 */
public final class NetworkConfig {

    public static final byte[] PROTOCOL_MAGIC = {'D', 'R', 'P', 'L'};
    public static final short PROTOCOL_VERSION = 1;

    public static final String DISCOVERY_MAGIC = "DROPLINK_DISCOVERY";
    public static final int DEFAULT_TCP_PORT = 48555;
    public static final int DEFAULT_DISCOVERY_PORT = 48556;

    public static final int DISCOVERY_INTERVAL_MS = 2500;
    public static final long DEVICE_TIMEOUT_MS = 10000L;

    public static final int CONNECT_TIMEOUT_MS = 8000;
    public static final int SOCKET_SO_TIMEOUT_MS = 30000;
    public static final int APPROVAL_TIMEOUT_MS = 120000;

    public static final int DEFAULT_BUFFER_SIZE = 65536;
    public static final int MIN_BUFFER_SIZE = 8192;
    public static final int MAX_BUFFER_SIZE = 1048576;

    public static final int MAX_CONTROL_FRAME_BYTES = 2 * 1024 * 1024;
    public static final int MAX_RELATIVE_PATH_LENGTH = 512;
    public static final int DEFAULT_MAX_FILES_PER_TRANSFER = 5000;
    public static final long DEFAULT_MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024 * 1024; // 10 GB

    private NetworkConfig() {
    }
}
