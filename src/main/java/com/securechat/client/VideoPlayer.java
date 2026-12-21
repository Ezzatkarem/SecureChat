package com.securechat.client;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;

/**
 * Plays a video received in the chat.
 *
 * A normal JDK has no video decoder of its own (JavaFX Media is a separate
 * download, not part of the JDK), so the video is handed to the system's
 * default player - Windows Media Player / Movies &amp; TV on Windows.
 * Everything else about the video (transfer, history, save) stays in the chat.
 */
public final class VideoPlayer {

    private VideoPlayer() {}

    public static void open(File video) throws IOException {
        if (desktopCanOpen()) {
            try {
                Desktop.getDesktop().open(video);
                return;
            } catch (Exception ignored) {
                // fall through to the Windows fallback
            }
        }
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler",
                    video.getAbsolutePath()).start();
            return;
        }
        throw new IOException("this system has no default video player");
    }

    private static boolean desktopCanOpen() {
        try {
            return Desktop.isDesktopSupported()
                    && Desktop.getDesktop().isSupported(Desktop.Action.OPEN);
        } catch (Throwable t) {
            return false;
        }
    }
}
