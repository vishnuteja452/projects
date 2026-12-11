package com.droplink.network;

import com.droplink.config.NetworkConfig;
import com.droplink.model.Device;
import com.droplink.service.DeviceService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworkDiscoveryTest {

    @Test
    void parsesValidAnnouncementAndIgnoresMalformedOnes() {
        NetworkDiscovery discovery = new NetworkDiscovery(
                new DeviceDiscoveryListener() {
                    @Override
                    public void onDeviceDiscovered(Device device) {}

                    @Override
                    public void onDevicesPruned() {}
                },
                () -> "MyPC",
                () -> 48555,
                () -> true
        );

        String valid = NetworkConfig.DISCOVERY_MAGIC + "|1|abc12345|Office-Laptop|48555";
        Device device = discovery.parseAnnouncement(valid, "192.168.1.42");
        assertNotNull(device);
        assertEquals("abc12345", device.getInstanceId());
        assertEquals("Office-Laptop", device.getDeviceName());
        assertEquals("192.168.1.42", device.getIpAddress());
        assertEquals(48555, device.getListeningPort());

        assertNull(discovery.parseAnnouncement("OTHER_APP|1|id|name|48555", "192.168.1.42"));
        assertNull(discovery.parseAnnouncement(NetworkConfig.DISCOVERY_MAGIC + "|1|id|name|80", "192.168.1.42"));
    }

    @Test
    void prunesExpiredDiscoveredDevicesWithoutRemovingManualOnes() {
        DeviceService deviceService = new DeviceService();
        Device stale = new Device("stale-1", "OldPeer", "192.168.1.50", 48555,
                (short) 1, System.currentTimeMillis() - 20000L, true, false);
        Device fresh = new Device("fresh-1", "NewPeer", "192.168.1.51", 48555,
                (short) 1, System.currentTimeMillis(), true, false);

        deviceService.registerOrUpdateDiscovered(stale);
        deviceService.registerOrUpdateDiscovered(fresh);
        deviceService.addManualDevice("ManualPeer", "127.0.0.1", 49999);

        boolean changed = deviceService.pruneExpiredDevices(10000L);
        assertTrue(changed);
        assertEquals(2, deviceService.getDevices().size());
        assertTrue(deviceService.getDevices().stream().noneMatch(d -> d.getInstanceId().equals("stale-1")));
    }
}
