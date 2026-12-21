package com.securechat.client;

import com.securechat.common.Protocol;

import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.MulticastSocket;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;

/**
 * LAN server discovery. Listens on the multicast group the server
 * announces itself on, and returns the server's address and port.
 * This is how a client on the same network finds the server without
 * typing an IP address.
 */
public final class Discovery {

    private Discovery() {}

    /** Result of a discovery attempt. */
    public record Found(String host, int port) {}

    /**
     * Waits up to timeoutMillis for a server announcement.
     * Returns null when no server answered in time.
     */
    public static Found findServer(int timeoutMillis) {
        try (MulticastSocket socket = new MulticastSocket(Protocol.DISCOVERY_PORT)) {
            InetAddress group = InetAddress.getByName(Protocol.DISCOVERY_GROUP);
            socket.joinGroup(new InetSocketAddress(group, Protocol.DISCOVERY_PORT),
                    NetworkInterface.getByInetAddress(InetAddress.getLocalHost()));
            socket.setSoTimeout(timeoutMillis);
            byte[] buf = new byte[256];
            DatagramPacket packet = new DatagramPacket(buf, buf.length);
            long deadline = System.currentTimeMillis() + timeoutMillis;
            while (System.currentTimeMillis() < deadline) {
                try {
                    socket.receive(packet);
                    String msg = new String(packet.getData(), 0, packet.getLength(),
                            StandardCharsets.UTF_8);
                    String[] parts = msg.split("\\|");
                    if (parts.length == 2 && parts[0].equals(Protocol.DISCOVERY_MAGIC)) {
                        return new Found(packet.getAddress().getHostAddress(),
                                Integer.parseInt(parts[1]));
                    }
                } catch (java.net.SocketTimeoutException e) {
                    break;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
