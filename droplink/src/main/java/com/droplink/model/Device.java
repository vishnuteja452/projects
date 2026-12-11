package com.droplink.model;

import java.util.Objects;

/**
 * Represents a peer DropLink device discovered on the LAN or added manually.
 */
public class Device {

    private final String instanceId;
    private volatile String deviceName;
    private volatile String ipAddress;
    private volatile int listeningPort;
    private volatile short protocolVersion;
    private volatile long lastSeenMillis;
    private volatile boolean available;
    private final boolean manualEntry;

    public Device(String instanceId, String deviceName, String ipAddress, int listeningPort,
                  short protocolVersion, long lastSeenMillis, boolean available, boolean manualEntry) {
        this.instanceId = Objects.requireNonNull(instanceId, "instanceId");
        this.deviceName = deviceName;
        this.ipAddress = ipAddress;
        this.listeningPort = listeningPort;
        this.protocolVersion = protocolVersion;
        this.lastSeenMillis = lastSeenMillis;
        this.available = available;
        this.manualEntry = manualEntry;
    }

    public String getInstanceId() {
        return instanceId;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public void setDeviceName(String deviceName) {
        this.deviceName = deviceName;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public int getListeningPort() {
        return listeningPort;
    }

    public void setListeningPort(int listeningPort) {
        this.listeningPort = listeningPort;
    }

    public short getProtocolVersion() {
        return protocolVersion;
    }

    public void setProtocolVersion(short protocolVersion) {
        this.protocolVersion = protocolVersion;
    }

    public long getLastSeenMillis() {
        return lastSeenMillis;
    }

    public void setLastSeenMillis(long lastSeenMillis) {
        this.lastSeenMillis = lastSeenMillis;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public boolean isManualEntry() {
        return manualEntry;
    }

    public String getDisplayLabel() {
        return deviceName + " (" + ipAddress + ":" + listeningPort + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Device device)) return false;
        return Objects.equals(instanceId, device.instanceId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(instanceId);
    }

    @Override
    public String toString() {
        return getDisplayLabel();
    }
}
