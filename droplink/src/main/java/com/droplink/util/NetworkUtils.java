package com.droplink.util;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Network interface, IP validation, and broadcast discovery utilities.
 */
public final class NetworkUtils {

    private static final Pattern IPV4_PATTERN = Pattern.compile(
            "^((25[0-5]|2[0-4]\\d|1\\d{2}|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d{2}|[1-9]?\\d)$");

    private static final Pattern HOSTNAME_PATTERN = Pattern.compile(
            "^[a-zA-Z0-9]([a-zA-Z0-9\\-]{0,61}[a-zA-Z0-9])?(\\.[a-zA-Z0-9]([a-zA-Z0-9\\-]{0,61}[a-zA-Z0-9])?)*$");

    private NetworkUtils() {
    }

    /**
     * Returns the best candidate LAN IPv4 address for display and binding hints.
     */
    public static String getPrimaryLocalIpAddress() {
        List<String> candidates = getLocalIpv4Addresses();
        if (!candidates.isEmpty()) {
            return candidates.get(0);
        }
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return "127.0.0.1";
        }
    }

    /**
     * Collects active non-loopback site-local IPv4 addresses, preferring physical LAN/Wi-Fi adapters.
     */
    public static List<String> getLocalIpv4Addresses() {
        List<String> preferred = new ArrayList<>();
        List<String> fallback = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces != null && interfaces.hasMoreElements()) {
                NetworkInterface nif = interfaces.nextElement();
                if (!nif.isUp() || nif.isLoopback() || nif.isVirtual()) {
                    continue;
                }
                String nameLower = nif.getDisplayName() != null ? nif.getDisplayName().toLowerCase() : "";
                boolean looksVirtual = nameLower.contains("vmware") || nameLower.contains("virtualbox")
                        || nameLower.contains("hyper-v") || nameLower.contains("vethernet")
                        || nameLower.contains("wsl") || nameLower.contains("docker")
                        || nameLower.contains("loopback");

                Enumeration<InetAddress> addresses = nif.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress() && !addr.isLinkLocalAddress()) {
                        String hostAddress = addr.getHostAddress();
                        if (addr.isSiteLocalAddress() && !looksVirtual) {
                            preferred.add(hostAddress);
                        } else {
                            fallback.add(hostAddress);
                        }
                    }
                }
            }
        } catch (SocketException ignored) {
            // Fall back to empty list if interfaces cannot be enumerated.
        }
        Set<String> ordered = new LinkedHashSet<>(preferred);
        ordered.addAll(fallback);
        return new ArrayList<>(ordered);
    }

    /**
     * Collects subnet broadcast addresses across active IPv4 interfaces plus 255.255.255.255.
     */
    public static List<InetAddress> getBroadcastAddresses() {
        Set<InetAddress> result = new LinkedHashSet<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces != null && interfaces.hasMoreElements()) {
                NetworkInterface nif = interfaces.nextElement();
                if (!nif.isUp() || nif.isLoopback()) {
                    continue;
                }
                for (InterfaceAddress ifAddr : nif.getInterfaceAddresses()) {
                    InetAddress broadcast = ifAddr.getBroadcast();
                    if (broadcast != null) {
                        result.add(broadcast);
                    }
                }
            }
        } catch (SocketException ignored) {
            // Fall through to global broadcast address.
        }
        try {
            result.add(InetAddress.getByName("255.255.255.255"));
        } catch (Exception ignored) {
            // Ignored.
        }
        return new ArrayList<>(result);
    }

    public static boolean isValidIpOrHost(String host) {
        if (host == null) {
            return false;
        }
        String trimmed = host.trim();
        if (trimmed.isEmpty() || trimmed.length() > 253) {
            return false;
        }
        if ("localhost".equalsIgnoreCase(trimmed)) {
            return true;
        }
        return IPV4_PATTERN.matcher(trimmed).matches() || HOSTNAME_PATTERN.matcher(trimmed).matches();
    }

    public static boolean isValidPort(int port) {
        return port >= 1024 && port <= 65535;
    }

    public static boolean isNetworkConnected() {
        return !getLocalIpv4Addresses().isEmpty();
    }
}
