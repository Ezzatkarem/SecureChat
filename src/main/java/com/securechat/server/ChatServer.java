package com.securechat.server;

import com.securechat.common.Protocol;

import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import javax.net.ssl.SSLSocket;
import java.io.IOException;
import java.net.InetAddress;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * SecureChat server.
 *
 * Listens for TLS client connections on a ServerSocket (SSLServerSocket),
 * spawns one thread per connected client, keeps the shared state
 * (online users and chat groups), and announces itself on the LAN
 * with UDP multicast so clients can find it automatically.
 *
 * Usage: java com.securechat.server.ChatServer [port]
 * Requires the system property javax.net.ssl.keyStore (see scripts/run-server).
 */
public class ChatServer {

    private final int port;
    /** username -> handler, the live online user list. */
    final Map<String, ClientHandler> users = new ConcurrentHashMap<>();
    /** group name -> member usernames. */
    final Map<String, Set<String>> groups = new ConcurrentHashMap<>();
    private volatile boolean running = true;

    public ChatServer(int port) {
        this.port = port;
    }

    public static void main(String[] args) {
        try {
            com.securechat.common.Keys.useServer();
            System.out.println("[server] keys: " + System.getProperty("javax.net.ssl.keyStore"));
        } catch (Exception e) {
            System.err.println("[server] cannot prepare the TLS keystore: " + e.getMessage());
            return;
        }
        int port = args.length > 0 ? Integer.parseInt(args[0]) : Protocol.DEFAULT_PORT;
        new ChatServer(port).start();
    }

    public void start() {
        SSLServerSocketFactory factory =
                (SSLServerSocketFactory) SSLServerSocketFactory.getDefault();
        try (SSLServerSocket serverSocket = (SSLServerSocket) factory.createServerSocket(port)) {
            System.out.println("[server] SecureChat TLS server listening on port " + port);
            System.out.println("[server] LAN address: " + InetAddress.getLocalHost().getHostAddress());
            startDiscoveryAnnouncer();
            while (running) {
                SSLSocket socket = (SSLSocket) serverSocket.accept();
                ClientHandler handler = new ClientHandler(this, socket);
                new Thread(handler, "client-" + socket.getRemoteSocketAddress()).start();
            }
        } catch (IOException e) {
            System.err.println("[server] fatal: " + e.getMessage());
        }
    }

    /** Broadcasts "SECURECHAT|<port>" to the LAN multicast group every 2 seconds. */
    private void startDiscoveryAnnouncer() {
        Thread t = new Thread(() -> {
            try (java.net.DatagramSocket ds = new java.net.DatagramSocket()) {
                byte[] payload = (Protocol.DISCOVERY_MAGIC + "|" + port)
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8);
                InetAddress group = InetAddress.getByName(Protocol.DISCOVERY_GROUP);
                java.net.DatagramPacket packet =
                        new java.net.DatagramPacket(payload, payload.length, group, Protocol.DISCOVERY_PORT);
                while (running) {
                    ds.send(packet);
                    Thread.sleep(2000);
                }
            } catch (Exception e) {
                System.err.println("[server] discovery announcer stopped: " + e.getMessage());
            }
        }, "discovery-announcer");
        t.setDaemon(true);
        t.start();
    }

    /** Registers a user after a successful LOGIN. Returns false when the name is taken. */
    boolean register(String username, ClientHandler handler) {
        return users.putIfAbsent(username, handler) == null;
    }

    void unregister(String username) {
        users.remove(username);
        groups.values().forEach(members -> members.remove(username));
        broadcastUserList();
        broadcastInfo(username + " left the chat");
    }

    void broadcastUserList() {
        sendToAll("USERS|" + Protocol.b64(String.join(",", users.keySet())));
    }

    void sendToAll(String line) {
        users.values().forEach(h -> h.send(line));
    }

    void broadcastInfo(String text) {
        sendToAll("INFO|" + Protocol.b64(text));
    }

    /** Sends one line to one user. Returns false when the user is not online. */
    boolean sendToUser(String username, String line) {
        ClientHandler h = users.get(username);
        if (h == null) return false;
        h.send(line);
        return true;
    }

    boolean createGroup(String name, Set<String> members) {
        if (groups.putIfAbsent(name, new CopyOnWriteArraySet<>(members)) != null) return false;
        String line = "GNEW|" + Protocol.b64(name) + "|" + Protocol.b64(String.join(",", members));
        for (String m : members) sendToUser(m, line);
        return true;
    }

    /** Sends a line to every member of a group. Returns false when the group does not exist. */
    boolean sendToGroup(String name, String line) {
        Set<String> members = groups.get(name);
        if (members == null) return false;
        for (String m : members) sendToUser(m, line);
        return true;
    }

    boolean isOnline(String username) {
        return users.containsKey(username);
    }

    /** Adds an online user to an existing group. Returns false when they are already a member. */
    boolean addToGroup(String name, String username) {
        Set<String> members = groups.get(name);
        if (members == null) return false;
        return members.add(username);
    }

    /** Sends a line to every member of a group. */
    void broadcastToGroup(String name, String line) {
        Set<String> members = groups.get(name);
        if (members == null) return;
        for (String m : members) sendToUser(m, line);
    }
}
