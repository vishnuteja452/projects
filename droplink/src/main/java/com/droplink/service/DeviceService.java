package com.droplink.service;

import com.droplink.config.NetworkConfig;
import com.droplink.model.Device;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Maintains the live list of discovered and manually added peer DropLink devices.
 */
public class DeviceService {

    private final Map<String, Device> devicesById = new ConcurrentHashMap<>();
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    public void registerOrUpdateDiscovered(Device device) {
        if (device == null) {
            return;
        }
        Device existing = devicesById.get(device.getInstanceId());
        if (existing != null) {
            existing.setDeviceName(device.getDeviceName());
            existing.setIpAddress(device.getIpAddress());
            existing.setListeningPort(device.getListeningPort());
            existing.setProtocolVersion(device.getProtocolVersion());
            existing.setLastSeenMillis(device.getLastSeenMillis());
            existing.setAvailable(true);
        } else {
            devicesById.put(device.getInstanceId(), device);
        }
        notifyListeners();
    }

    public Device addManualDevice(String deviceName, String ipAddress, int port) {
        String cleanHost = ipAddress.trim();
        String id = "manual-" + cleanHost + ":" + port;
        String displayName = (deviceName == null || deviceName.isBlank()) ? cleanHost : deviceName.trim();
        boolean reachable = testConnection(cleanHost, port, 1500);
        Device manual = new Device(id, displayName, cleanHost, port,
                NetworkConfig.PROTOCOL_VERSION, System.currentTimeMillis(), reachable, true);
        devicesById.put(id, manual);
        notifyListeners();
        return manual;
    }

    public void removeManualDevice(String instanceId) {
        Device removed = devicesById.remove(instanceId);
        if (removed != null) {
            notifyListeners();
        }
    }

    public boolean pruneExpiredDevices(long timeoutMillis) {
        long now = System.currentTimeMillis();
        boolean changed = false;
        for (Map.Entry<String, Device> entry : devicesById.entrySet()) {
            Device device = entry.getValue();
            if (!device.isManualEntry() && (now - device.getLastSeenMillis()) > timeoutMillis) {
                if (devicesById.remove(entry.getKey(), device)) {
                    changed = true;
                }
            }
        }
        if (changed) {
            notifyListeners();
        }
        return changed;
    }

    public void clearDiscoveredDevices() {
        boolean changed = devicesById.entrySet().removeIf(e -> !e.getValue().isManualEntry());
        if (changed) {
            notifyListeners();
        }
    }

    public List<Device> getDevices() {
        List<Device> list = new ArrayList<>(devicesById.values());
        list.sort(Comparator.comparing(Device::getDeviceName, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    public boolean testConnection(String host, int port, int timeoutMs) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            return true;
        } catch (Exception e) {
            return false;
        }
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
}
