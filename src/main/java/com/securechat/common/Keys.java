package com.securechat.common;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * Finds the TLS key material for the runnable jars.
 *
 * Each jar carries its own keystore as a resource. On first run the file is
 * unpacked into ~/.securechat (or, if that is not writable, the folder the
 * jar was started from), so the app needs no key-generation step and does not
 * depend on the current working directory.
 */
public final class Keys {

    public static final String PASSWORD = "securechat";
    private static final String SERVER_RESOURCE = "/keys/server.jks";
    private static final String CLIENT_RESOURCE = "/keys/client.jks";

    private Keys() {}

    /** Folder that holds the key material for this user. */
    public static Path folder() {
        Path home = Paths.get(System.getProperty("user.home", "."), ".securechat");
        try {
            Files.createDirectories(home);
            if (Files.isWritable(home)) return home;
        } catch (Exception ignored) {
            // fall through to the working directory
        }
        return Paths.get(".").toAbsolutePath();
    }

    public static Path serverKeyStore() {
        return ensure(SERVER_RESOURCE, "server.jks");
    }

    public static Path clientTrustStore() {
        return ensure(CLIENT_RESOURCE, "client.jks");
    }

    private static Path ensure(String resource, String fileName) {
        Path target = folder().resolve(fileName);
        if (Files.exists(target)) return target;
        try (InputStream in = Keys.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException(resource + " is missing from the jar");
            Path tmp = folder().resolve(fileName + ".part");
            Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            throw new IllegalStateException("could not prepare " + fileName + ": " + e.getMessage(), e);
        }
        return target;
    }

    /** Points the JSSE default context at the server keystore. Call before any socket. */
    public static void useServer() {
        // an explicit -Djavax.net.ssl.keyStore (the batch scripts pass one) wins
        if (System.getProperty("javax.net.ssl.keyStore") != null) return;
        Path store = serverKeyStore();
        System.setProperty("javax.net.ssl.keyStore", store.toString());
        System.setProperty("javax.net.ssl.keyStorePassword", PASSWORD);
        System.setProperty("javax.net.ssl.keyStoreType", "JKS");
    }

    /** Points the JSSE default context at the client truststore. Call before any socket. */
    public static void useClient() {
        if (System.getProperty("javax.net.ssl.trustStore") != null) return;
        Path store = clientTrustStore();
        System.setProperty("javax.net.ssl.trustStore", store.toString());
        System.setProperty("javax.net.ssl.trustStorePassword", PASSWORD);
        System.setProperty("javax.net.ssl.trustStoreType", "JKS");
    }
}
