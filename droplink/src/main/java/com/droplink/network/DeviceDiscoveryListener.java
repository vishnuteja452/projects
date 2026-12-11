package com.droplink.network;

import com.droplink.model.Device;

/**
 * Callback interface for local network UDP device discovery events.
 */
public interface DeviceDiscoveryListener {

    void onDeviceDiscovered(Device device);

    void onDevicesPruned();

    default void onDiscoveryError(String message) {
        // Optional hook for UI status updates.
    }
}
