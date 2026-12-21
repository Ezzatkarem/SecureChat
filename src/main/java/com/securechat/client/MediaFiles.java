package com.securechat.client;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Where voice messages and videos are kept while the app runs, plus a few
 * small formatting helpers used by the chat bubbles.
 *
 * Files live under the system temp folder: <temp>/securechat-media.
 */
public final class MediaFiles {

    private static final AtomicInteger COUNTER = new AtomicInteger();

    private MediaFiles() {}

    public static Path folder() throws IOException {
        Path dir = Path.of(System.getProperty("java.io.tmpdir"), "securechat-media");
        Files.createDirectories(dir);
        return dir;
    }

    /** A new empty path for a recording made on this machine. */
    public static File newVoiceFile() throws IOException {
        return new File(folder().toFile(), "voice-" + System.currentTimeMillis() + ".wav");
    }

    /** A new path for a received file, keeping its name but never overwriting. */
    public static File newReceivedFile(String filename) throws IOException {
        String clean = new File(filename == null ? "media" : filename).getName()
                .replaceAll("[^A-Za-z0-9._-]", "_");
        if (clean.isEmpty()) clean = "media";
        return new File(folder().toFile(), COUNTER.incrementAndGet() + "-" + clean);
    }

    public static void write(File file, byte[] data) throws IOException {
        Files.write(file.toPath(), data);
    }

    /** True for the image types the chat can preview. */
    public static boolean isImage(String name) {
        if (name == null) return false;
        String n = name.toLowerCase();
        return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg")
                || n.endsWith(".gif") || n.endsWith(".bmp") || n.endsWith(".webp");
    }

    /** "820 B", "14.2 KB", "3.4 MB" */
    public static String size(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }

    /** "0:07" read from the WAV header, or "" when it cannot be read. */
    public static String duration(File wav) {
        try (AudioInputStream ais = AudioSystem.getAudioInputStream(wav)) {
            float rate = ais.getFormat().getFrameRate();
            if (rate <= 0) return "";
            long seconds = Math.round(ais.getFrameLength() / rate);
            return String.format("%d:%02d", seconds / 60, seconds % 60);
        } catch (Exception e) {
            return "";
        }
    }

    /** "0:07" from a millisecond count. */
    public static String clock(long millis) {
        long seconds = millis / 1000;
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}
