package com.securechat.client;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;

/**
 * Records microphone audio into a WAV file (16 kHz, 16 bit, mono PCM) using
 * javax.sound.sampled, which ships with the JDK - no extra library needed.
 *
 * Usage: start(), then stop() which returns the finished .wav file.
 */
public class VoiceRecorder {

    public static final AudioFormat FORMAT = new AudioFormat(16000f, 16, 1, true, false);

    private TargetDataLine line;
    private ByteArrayOutputStream buffer;
    private Thread reader;
    private volatile boolean recording;
    private long startedAt;

    public boolean isRecording() {
        return recording;
    }

    /** Opens the microphone and starts capturing. Throws when there is no usable mic. */
    public void start() throws LineUnavailableException {
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, FORMAT);
        if (!AudioSystem.isLineSupported(info)) {
            throw new LineUnavailableException("no microphone that supports 16 kHz mono");
        }
        line = (TargetDataLine) AudioSystem.getLine(info);
        line.open(FORMAT);
        line.start();
        buffer = new ByteArrayOutputStream();
        startedAt = System.currentTimeMillis();
        recording = true;
        reader = new Thread(() -> {
            byte[] chunk = new byte[4096];
            while (recording) {
                int n = line.read(chunk, 0, chunk.length);
                if (n > 0) buffer.write(chunk, 0, n);
            }
        }, "voice-recorder");
        reader.setDaemon(true);
        reader.start();
    }

    /** Milliseconds captured so far. */
    public long elapsedMillis() {
        return recording ? System.currentTimeMillis() - startedAt : 0;
    }

    /** Stops the microphone and writes the recording to a WAV file. */
    public File stop() throws IOException {
        recording = false;
        try {
            line.stop();
            line.close();
        } catch (Exception ignored) {
        }
        try {
            if (reader != null) reader.join(1000);
        } catch (InterruptedException ignored) {
        }
        byte[] pcm = buffer == null ? new byte[0] : buffer.toByteArray();
        AudioInputStream ais = new AudioInputStream(new ByteArrayInputStream(pcm),
                FORMAT, pcm.length / FORMAT.getFrameSize());
        File out = MediaFiles.newVoiceFile();
        AudioSystem.write(ais, AudioFileFormat.Type.WAVE, out);
        return out;
    }
}
