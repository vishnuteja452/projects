package com.droplink.network;

import com.droplink.config.NetworkConfig;
import com.droplink.exception.NetworkException;
import com.droplink.util.NetworkUtils;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * Factory and helper for establishing bounded TCP client sockets.
 */
public class ConnectionManager {

    public Socket openConnection(String host, int port) throws NetworkException {
        if (!NetworkUtils.isValidIpOrHost(host)) {
            throw new NetworkException("Invalid IP address or hostname: " + host);
        }
        if (!NetworkUtils.isValidPort(port)) {
            throw new NetworkException("Invalid port number (must be 1024-65535): " + port);
        }
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(host.trim(), port), NetworkConfig.CONNECT_TIMEOUT_MS);
            socket.setSoTimeout(NetworkConfig.APPROVAL_TIMEOUT_MS);
            socket.setTcpNoDelay(true);
            return socket;
        } catch (IOException e) {
            closeQuietly(socket);
            throw new NetworkException(describeConnectError(host, port, e), e);
        }
    }

    public void closeQuietly(Socket socket) {
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {
                // Best-effort socket cleanup.
            }
        }
    }

    private String describeConnectError(String host, int port, IOException e) {
        String msg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
        if (msg.contains("timed out")) {
            return "Connection timed out trying to reach " + host + ":" + port + ".";
        }
        if (msg.contains("refused")) {
            return "Connection refused by " + host + ":" + port + ". Verify DropLink receiver is running.";
        }
        if (msg.contains("unreachable")) {
            return "Network unreachable for " + host + ". Ensure both devices share the same local network.";
        }
        return "Could not connect to " + host + ":" + port + ": " + e.getMessage();
    }
}
