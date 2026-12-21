package com.securechat.client;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import java.io.File;

/**
 * Plays WAV voice messages straight from the chat with javax.sound.sampled.
 * One clip plays at a time; starting another stops the previous one.
 */
public final class AudioPlayer {

    private static Clip current;

    private AudioPlayer() {}

    public static synchronized void play(File wav) throws Exception {
        stop();
        AudioInputStream ais = AudioSystem.getAudioInputStream(wav);
        Clip clip = AudioSystem.getClip();
        clip.open(ais);
        ais.close();
        current = clip;
        clip.addLineListener(event -> {
            if (event.getType() == LineEvent.Type.STOP) clip.close();
        });
        clip.start();
    }

    public static synchronized void stop() {
        if (current != null) {
            try {
                current.stop();
                current.close();
            } catch (Exception ignored) {
            }
            current = null;
        }
    }
}
