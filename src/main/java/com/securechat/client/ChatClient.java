package com.securechat.client;

import com.securechat.common.Protocol;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Client-side connection and protocol layer. The Swing GUI (and the
 * headless test harness) drive the chat through this class; incoming
 * server lines are parsed and delivered through the Listener callbacks.
 *
 * Trust: uses the truststore named by the javax.net.ssl.trustStore
 * system property (scripts/run-client sets it), so only the course
 * server certificate is accepted.
 */
public class ChatClient {

    /** Callbacks for parsed server events. All run on the reader thread. */
    public interface Listener {
        default void onLoginOk(String username) {}
        default void onError(String text) {}
        default void onUsers(List<String> users) {}
        default void onPublicMessage(String from, String text) {}
        default void onPrivateMessage(String from, String text) {}
        default void onGroupMessage(String group, String from, String text) {}
        default void onGroupNew(String group, List<String> members) {}
        default void onGroupInfo(String group, String text) {}
        default void onInfo(String text) {}
        default void onFileStart(String from, String scope, String filename, String kind, long size) {}
        /** received bytes so far for the current incoming file. */
        default void onFileProgress(String filename, long received, long total) {}
        default void onFileDone(String from, String scope, String filename, String kind, byte[] data) {}
        /** upload progress echo for a file this client is sending. */
        default void onSendProgress(String filename, long sent, long total) {}
        default void onDisconnected() {}
    }

    private final String host;
    private final int port;
    private final Listener listener;
    private SSLSocket socket;
    private PrintWriter out;
    private Thread readerThread;
    private volatile boolean connected;
    private volatile String myName = "";

    // incoming file assembly state
    private String inFrom, inName, inScope, inKind;
    private long inSize, inReceived;
    private java.io.ByteArrayOutputStream inBuf;

    public ChatClient(String host, int port, Listener listener) {
        this.host = host;
        this.port = port;
        this.listener = listener;
    }

    public void connect(String username) throws IOException {
        myName = username;
        SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
        socket = (SSLSocket) factory.createSocket(host, port);
        socket.startHandshake(); // TLS handshake with certificate validation
        out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
        connected = true;
        BufferedReader in = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        readerThread = new Thread(() -> readLoop(in), "server-reader");
        readerThread.setDaemon(true);
        readerThread.start();
        send("LOGIN|" + Protocol.b64(username));
    }

    public boolean isConnected() {
        return connected;
    }

    private void readLoop(BufferedReader in) {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                dispatch(line);
            }
        } catch (IOException ignored) {
        } finally {
            connected = false;
            listener.onDisconnected();
        }
    }

    private void dispatch(String line) {
        String[] f = line.split("\\|", -1);
        switch (f[0]) {
            case "OK" -> listener.onLoginOk(Protocol.unb64(f[2]));
            case "ERR" -> listener.onError(Protocol.unb64(f[1]));
            case "USERS" -> {
                List<String> users = new ArrayList<>();
                if (f.length > 1 && !f[1].isEmpty()) {
                    for (String u : Protocol.unb64(f[1]).split(","))
                        if (!u.isEmpty()) users.add(u);
                }
                listener.onUsers(users);
            }
            case "MSG" -> listener.onPublicMessage(Protocol.unb64(f[1]), Protocol.unb64(f[2]));
            case "PRIV" -> listener.onPrivateMessage(Protocol.unb64(f[1]), Protocol.unb64(f[2]));
            case "GMSG" -> listener.onGroupMessage(Protocol.unb64(f[1]),
                    Protocol.unb64(f[2]), Protocol.unb64(f[3]));
            case "GNEW" -> {
                List<String> members = new ArrayList<>();
                for (String u : Protocol.unb64(f[2]).split(","))
                    if (!u.isEmpty()) members.add(u);
                listener.onGroupNew(Protocol.unb64(f[1]), members);
            }
            case "GINFO" -> listener.onGroupInfo(Protocol.unb64(f[1]), Protocol.unb64(f[2]));
            case "INFO" -> listener.onInfo(Protocol.unb64(f[1]));
            case "FILE" -> onFileLine(f);
            case "FCHUNK" -> {
                if (inBuf != null) {
                    byte[] chunk = Protocol.unb64bytes(f[1]);
                    inBuf.write(chunk, 0, chunk.length);
                    inReceived += chunk.length;
                    listener.onFileProgress(inName, inReceived, inSize);
                }
            }
            case "FEND" -> {
                if (inBuf != null) {
                    byte[] data = inBuf.toByteArray();
                    inBuf = null;
                    listener.onFileDone(inFrom, inScope, inName, inKind, data);
                }
            }
            default -> { /* ignore unknown lines */ }
        }
    }

    /**
     * FILE|from|scope|filename|size|kind
     * The sender also receives an echo of its own transfer (that is how the
     * upload progress bar is fed), so its bytes are never buffered again here.
     */
    private void onFileLine(String[] f) {
        inFrom = Protocol.unb64(f[1]);
        inScope = Protocol.unb64(f[2]);
        inName = Protocol.unb64(f[3]);
        inSize = Long.parseLong(f[4]);
        inKind = Protocol.kind(f.length > 5 ? f[5] : "");
        inReceived = 0;
        if (inFrom.equals(myName)) {
            inBuf = null; // our own upload: progress comes from onSendProgress
            return;
        }
        inBuf = new java.io.ByteArrayOutputStream();
        listener.onFileStart(inFrom, inScope, inName, inKind, inSize);
    }

    public synchronized void send(String line) {
        if (out != null) out.println(line);
    }

    public void sendPublic(String text) {
        send("MSG|" + Protocol.b64(text));
    }

    public void sendPrivate(String target, String text) {
        send("PRIV|" + Protocol.b64(target) + "|" + Protocol.b64(text));
    }

    public void createGroup(String name, List<String> members) {
        send("GCREATE|" + Protocol.b64(name) + "|" + Protocol.b64(String.join(",", members)));
    }

    /** Asks the server to add an online user to a group this client is in. */
    public void addToGroup(String group, String target) {
        send("GADD|" + Protocol.b64(group) + "|" + Protocol.b64(target));
    }

    public void sendGroup(String group, String text) {
        send("GMSG|" + Protocol.b64(group) + "|" + Protocol.b64(text));
    }

    /** Sends an ordinary file. */
    public void sendFile(String scope, File file) throws IOException {
        sendFile(scope, file, Protocol.KIND_FILE);
    }

    /**
     * Sends a file, voice message or video to scope "ALL", a username, or "#group".
     * Streams the file in 16 KB chunks so large files never sit in memory whole,
     * and reports upload progress through onSendProgress.
     */
    public void sendFile(String scope, File file, String kind) throws IOException {
        long total = file.length();
        send("FILE|" + Protocol.b64(scope) + "|" + Protocol.b64(file.getName()) + "|" + total
                + "|" + Protocol.kind(kind));
        byte[] buf = new byte[16 * 1024];
        long sentBytes = 0;
        try (var fis = Files.newInputStream(file.toPath())) {
            int n;
            while ((n = fis.read(buf)) != -1) {
                send("FCHUNK|" + Protocol.b64bytes(buf, n));
                sentBytes += n;
                listener.onSendProgress(file.getName(), sentBytes, total);
            }
        }
        send("FEND");
    }

    public void requestUsers() {
        send("LIST");
    }

    public void disconnect() {
        try {
            send("LOGOUT");
            if (socket != null) socket.close();
        } catch (IOException ignored) {}
        connected = false;
    }
}
