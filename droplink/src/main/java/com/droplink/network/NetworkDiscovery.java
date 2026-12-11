package com.droplink.network;

import com.droplink.config.NetworkConfig;
import com.droplink.model.Device;
import com.droplink.util.FileUtils;
import com.droplink.util.LoggerUtil;
import com.droplink.util.NetworkUtils;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * UDP broadcast device discovery announcer and listener.
 * Advertises only minimal metadata (instance ID, device name, protocol version, TCP listening port).
 */
public class NetworkDiscovery {

    private static final Logger LOGGER = LoggerUtil.getLogger(NetworkDiscovery.class);

    private final String instanceId = FileUtils.generateSecureId().substring(0, 16);
    private final DeviceDiscoveryListener listener;
    private final Supplier<String> deviceNameSupplier;
    private final Supplier<Integer> tcpPortSupplier;
    private final Supplier<Boolean> serverRunningSupplier;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private ScheduledExecutorService scheduler;
    private Thread listenerThread;
    private volatile DatagramSocket receiveSocket;
    private volatile int discoveryPort;

    public NetworkDiscovery(DeviceDiscoveryListener listener,
                            Supplier<String> deviceNameSupplier,
                            Supplier<Integer> tcpPortSupplier,
                            Supplier<Boolean> serverRunningSupplier) {
        this.listener = listener;
        this.deviceNameSupplier = deviceNameSupplier;
        this.tcpPortSupplier = tcpPortSupplier;
        this.serverRunningSupplier = serverRunningSupplier;
    }

    public String getInstanceId() {
        return instanceId;
    }

    public synchronized void start(int discoveryPort) {
        if (running.get()) {
            return;
        }
        this.discoveryPort = discoveryPort;
        running.set(true);

        startListenerThread(discoveryPort);

        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "droplink-discovery-broadcaster");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(this::broadcastPresence, 0,
                NetworkConfig.DISCOVERY_INTERVAL_MS, TimeUnit.MILLISECONDS);
        scheduler.scheduleAtFixedRate(listener::onDevicesPruned,
                NetworkConfig.DEVICE_TIMEOUT_MS / 2,
                NetworkConfig.DEVICE_TIMEOUT_MS / 2, TimeUnit.MILLISECONDS);

        LOGGER.info("UDP device discovery started on port " + discoveryPort);
    }

    public synchronized void stop() {
        if (!running.compareAndSet(true, false)) {
            return;
        }
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
        if (receiveSocket != null && !receiveSocket.isClosed()) {
            receiveSocket.close();
        }
        if (listenerThread != null) {
            listenerThread.interrupt();
            listenerThread = null;
        }
        LOGGER.info("UDP device discovery stopped.");
    }

    public boolean isRunning() {
        return running.get();
    }

    public void broadcastOnce() {
        if (running.get()) {
            broadcastPresence();
        }
    }

    private void startListenerThread(int port) {
        listenerThread = new Thread(() -> {
            try (DatagramSocket socket = new DatagramSocket(null)) {
                socket.setReuseAddress(true);
                socket.setBroadcast(true);
                socket.setSoTimeout(2000);
                socket.bind(new InetSocketAddress(port));
                receiveSocket = socket;

                byte[] buf = new byte[1024];
                while (running.get()) {
                    DatagramPacket packet = new DatagramPacket(buf, buf.length);
                    try {
                        socket.receive(packet);
                        handlePacket(packet);
                    } catch (SocketTimeoutException ignored) {
                        // Periodic wakeup to check running flag.
                    } catch (SocketException e) {
                        if (running.get()) {
                            LOGGER.log(Level.WARNING, "Discovery receive socket closed unexpectedly.", e);
                        }
                        break;
                    }
                }
            } catch (IOException e) {
                LOGGER.log(Level.WARNING, "Could not bind UDP discovery listener on port " + port, e);
                listener.onDiscoveryError("Discovery listener unavailable on UDP port " + port
                        + " (manual IP connection still works).");
            }
        }, "droplink-discovery-listener");
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    private void broadcastPresence() {
        if (!running.get()) {
            return;
        }
        if (Boolean.FALSE.equals(serverRunningSupplier.get())) {
            return;
        }
        String sanitizedName = sanitizeDeviceName(deviceNameSupplier.get());
        int tcpPort = tcpPortSupplier.get();
        String payload = NetworkConfig.DISCOVERY_MAGIC + "|"
                + NetworkConfig.PROTOCOL_VERSION + "|"
                + instanceId + "|"
                + sanitizedName + "|"
                + tcpPort;
        byte[] data = payload.getBytes(StandardCharsets.UTF_8);

        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setBroadcast(true);
            List<InetAddress> targets = NetworkUtils.getBroadcastAddresses();
            for (InetAddress addr : targets) {
                try {
                    DatagramPacket packet = new DatagramPacket(data, data.length, addr, discoveryPort);
                    socket.send(packet);
                } catch (IOException ignored) {
                    // Some virtual interfaces may reject broadcast packets; continue to remaining interfaces.
                }
            }
        } catch (IOException e) {
            LOGGER.log(Level.FINE, "UDP discovery broadcast failed.", e);
        }
    }

    void handlePacket(DatagramPacket packet) {
        String message = new String(packet.getData(), packet.getOffset(), packet.getLength(), StandardCharsets.UTF_8).trim();
        Device parsed = parseAnnouncement(message, packet.getAddress().getHostAddress());
        if (parsed != null && !instanceId.equals(parsed.getInstanceId())) {
            listener.onDeviceDiscovered(parsed);
        }
    }

    /**
     * Parses a discovery packet. Package-private for direct unit testing.
     */
    Device parseAnnouncement(String message, String sourceIp) {
        if (message == null || !message.startsWith(NetworkConfig.DISCOVERY_MAGIC + "|")) {
            return null;
        }
        String[] parts = message.split("\\|", -1);
        if (parts.length < 5) {
            return null;
        }
        try {
            short protoVersion = Short.parseShort(parts[1]);
            String remoteInstanceId = parts[2].trim();
            String deviceName = parts[3].trim();
            int tcpPort = Integer.parseInt(parts[4]);

            if (remoteInstanceId.isEmpty() || remoteInstanceId.length() > 64) {
                return null;
            }
            if (deviceName.isEmpty() || deviceName.length() > 64) {
                return null;
            }
            if (!NetworkUtils.isValidPort(tcpPort)) {
                return null;
            }
            return new Device(remoteInstanceId, deviceName, sourceIp, tcpPort,
                    protoVersion, System.currentTimeMillis(), true, false);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String sanitizeDeviceName(String raw) {
        if (raw == null || raw.isBlank()) {
            return "DropLink-Device";
        }
        String cleaned = raw.replace('|', '-').replace('\n', ' ').replace('\r', ' ').trim();
        return cleaned.length() > 64 ? cleaned.substring(0, 64) : cleaned;
    }
}
