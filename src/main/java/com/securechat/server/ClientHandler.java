package com.securechat.server;

import com.securechat.common.Protocol;

import javax.net.ssl.SSLSocket;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * One thread per connected client. Reads protocol lines from the TLS
 * socket and routes them: public messages, private messages, group
 * management and file transfers.
 */
public class ClientHandler implements Runnable {

    private final ChatServer server;
    private final SSLSocket socket;
    private PrintWriter out;
    private String username;

    /** Scope and media kind of the transfer currently being uploaded by this client. */
    private String pendingFileScope;
    private String pendingFileName;
    private String pendingFileKind;
    private long pendingFileSize;

    public ClientHandler(ChatServer server, SSLSocket socket) {
        this.server = server;
        this.socket = socket;
    }

    @Override
    public void run() {
        try {
            out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            String line;
            while ((line = in.readLine()) != null) {
                handle(line);
            }
        } catch (IOException e) {
            // client dropped
        } finally {
            if (username != null) {
                server.unregister(username);
                System.out.println("[server] " + username + " disconnected");
            }
            try { socket.close(); } catch (IOException ignored) {}
        }
    }

    public void send(String line) {
        if (out != null) out.println(line);
    }

    private void handle(String line) {
        String[] f = line.split("\\|", -1);
        try {
            switch (f[0]) {
                case "LOGIN" -> onLogin(f);
                case "MSG" -> onPublic(f);
                case "PRIV" -> onPrivate(f);
                case "GCREATE" -> onGroupCreate(f);
                case "GMSG" -> onGroupMessage(f);
                case "GADD" -> onGroupAdd(f);
                case "FILE" -> onFileStart(f);
                case "FCHUNK" -> onFileChunk(f);
                case "FEND" -> onFileEnd();
                case "LIST" -> send("USERS|" + Protocol.b64(
                        String.join(",", server.users.keySet())));
                case "LOGOUT" -> socket.close();
                default -> send("ERR|" + Protocol.b64("unknown command"));
            }
        } catch (Exception e) {
            send("ERR|" + Protocol.b64("bad request: " + e.getMessage()));
        }
    }

    private void onLogin(String[] f) {
        String name = Protocol.unb64(f[1]).trim();
        if (name.isEmpty() || name.contains(",")) {
            send("ERR|" + Protocol.b64("invalid username"));
            return;
        }
        if (!server.register(name, this)) {
            send("ERR|" + Protocol.b64("username already taken"));
            return;
        }
        username = name;
        send("OK|LOGIN|" + Protocol.b64(name));
        server.broadcastUserList();
        server.broadcastInfo(name + " joined the chat");
        System.out.println("[server] " + name + " logged in from "
                + socket.getRemoteSocketAddress());
    }

    private void onPublic(String[] f) {
        server.sendToAll("MSG|" + Protocol.b64(username) + "|" + f[1]);
    }

    private void onPrivate(String[] f) {
        String target = Protocol.unb64(f[1]);
        if (!server.sendToUser(target, "PRIV|" + Protocol.b64(username) + "|" + f[2])) {
            send("ERR|" + Protocol.b64("user not online: " + target));
        }
    }

    private void onGroupCreate(String[] f) {
        String name = Protocol.unb64(f[1]).trim();
        Set<String> members = new LinkedHashSet<>();
        if (f.length > 2 && !f[2].isEmpty()) {
            Arrays.stream(Protocol.unb64(f[2]).split(","))
                    .map(String::trim).filter(s -> !s.isEmpty()).forEach(members::add);
        }
        members.add(username);
        if (name.isEmpty() || name.contains(",") || name.contains("#")) {
            send("ERR|" + Protocol.b64("invalid group name"));
            return;
        }
        if (!server.createGroup(name, members)) {
            send("ERR|" + Protocol.b64("group already exists: " + name));
        }
    }

    private void onGroupMessage(String[] f) {
        String group = Protocol.unb64(f[1]);
        if (!server.sendToGroup(group,
                "GMSG|" + f[1] + "|" + Protocol.b64(username) + "|" + f[2])) {
            send("ERR|" + Protocol.b64("no such group: " + group));
        }
    }

    /** Adds an online user to a group this client belongs to. */
    private void onGroupAdd(String[] f) {
        String group = Protocol.unb64(f[1]);
        String target = Protocol.unb64(f[2]).trim();
        Set<String> members = server.groups.get(group);
        if (members == null) {
            send("ERR|" + Protocol.b64("no such group: " + group));
            return;
        }
        if (!members.contains(username)) {
            send("ERR|" + Protocol.b64("you are not a member of " + group));
            return;
        }
        if (!server.isOnline(target)) {
            send("ERR|" + Protocol.b64("user not online: " + target));
            return;
        }
        if (members.contains(target)) {
            send("ERR|" + Protocol.b64(target + " is already in the group"));
            return;
        }
        if (!server.addToGroup(group, target)) {
            send("ERR|" + Protocol.b64(target + " is already in the group"));
            return;
        }
        // the new member gets the group (and its current member list)
        server.sendToUser(target, "GNEW|" + Protocol.b64(group) + "|"
                + Protocol.b64(String.join(",", members)));
        String info = username + " added " + target + " to the group";
        server.broadcastToGroup(group, "GINFO|" + Protocol.b64(group) + "|" + Protocol.b64(info));
        System.out.println("[server] " + username + " added " + target + " to group " + group);
    }

    private void onFileStart(String[] f) {
        pendingFileScope = Protocol.unb64(f[1]);
        pendingFileName = Protocol.unb64(f[2]);
        pendingFileSize = Long.parseLong(f[3]);
        pendingFileKind = Protocol.kind(f.length > 4 ? f[4] : "");
        routeFile("FILE|" + Protocol.b64(username) + "|" + f[1] + "|" + f[2] + "|" + f[3]
                + "|" + pendingFileKind, true);
    }

    private void onFileChunk(String[] f) {
        if (pendingFileName != null) routeFile("FCHUNK|" + f[1], false);
    }

    private void onFileEnd() {
        if (pendingFileName != null) {
            routeFile("FEND|" + Protocol.b64(username) + "|" + Protocol.b64(pendingFileName), false);
            pendingFileName = null;
            pendingFileScope = null;
            pendingFileKind = null;
        }
    }

    /** Forwards a file line to the scope chosen at FILE start (ALL, user, or #group). */
    private void routeFile(String line, boolean validateScope) {
        String scope = pendingFileScope;
        if (scope == null) return;
        if (scope.equalsIgnoreCase("ALL")) {
            server.sendToAll(line);
        } else if (scope.startsWith("#")) {
            if (validateScope && server.groups.get(scope.substring(1)) == null) {
                send("ERR|" + Protocol.b64("no such group: " + scope.substring(1)));
                return;
            }
            server.sendToGroup(scope.substring(1), line);
        } else {
            if (validateScope && !server.isOnline(scope)) {
                send("ERR|" + Protocol.b64("user not online: " + scope));
                return;
            }
            server.sendToUser(scope, line);
            // echo progress to the sender as well so both ends show the bar
            send(line);
        }
    }
}
