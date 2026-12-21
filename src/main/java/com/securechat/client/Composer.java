package com.securechat.client;

import com.securechat.common.Protocol;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;

/**
 * The input bar of a conversation: the rounded box with the file, microphone
 * and camera buttons, the text field, the send button, the transfer progress
 * line and the voice-recording controls.
 */
class Composer extends JPanel {

    private final ChatPanel panel;
    private final Ui.Placeholder input = new Ui.Placeholder();
    private final JLabel recLabel = new JLabel("");
    private Ui.IconButton micBtn;
    private VoiceRecorder recorder;
    private Timer recordTimer;

        Composer(ChatPanel panel) {
            super(new BorderLayout(0, 4));
            this.panel = panel;
            setOpaque(false);
            Ui.Round bar = new Ui.Round(new BorderLayout(6, 0), Theme.SURFACE_2, 20);
            bar.setLine(Theme.BORDER);
            bar.setBorder(new EmptyBorder(6, 8, 6, 8));

            Ui.IconButton clip = new Ui.IconButton("Send a file", 34, 18, Icons::clip, null, Theme.MUTED);
            micBtn = new Ui.IconButton("Record a voice message", 34, 18, Icons::mic, null, Theme.MUTED);
            Ui.IconButton video = new Ui.IconButton("Send a video", 34, 18, Icons::video, null, Theme.MUTED);
            Ui.IconButton send = new Ui.IconButton("Send", 36, 18, Icons::send, Theme.ACCENT, Color.WHITE);

            recLabel.setFont(Theme.TINY);
            recLabel.setForeground(Theme.REC);
            recLabel.setBorder(new EmptyBorder(0, 4, 0, 8));
            recLabel.setVisible(false);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 0));
            actions.setOpaque(false);
            actions.add(clip);
            actions.add(micBtn);
            actions.add(video);
            actions.add(recLabel);

            input.setHint("Write a message...");
            bar.add(actions, BorderLayout.WEST);
            bar.add(input, BorderLayout.CENTER);
            bar.add(send, BorderLayout.EAST);

            clip.addActionListener(e -> chooseFile());
            video.addActionListener(e -> chooseVideo());
            micBtn.addActionListener(e -> toggleRecording());
            send.addActionListener(e -> sendInput());
            input.addActionListener(e -> sendInput());

            add(bar, BorderLayout.NORTH);
            add(panel.progress, BorderLayout.SOUTH);
        }

        // ----- text -----


        private void sendInput() {
            String text = input.getText().trim();
            if (text.isEmpty()) return;
            input.setText("");
            panel.sendText(text);
        }

        void focusInput() {
            input.requestFocusInWindow();
        }
        private void chooseFile() {
            JFileChooser chooser = new JFileChooser();
            if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
            sendMedia(chooser.getSelectedFile(), Protocol.KIND_FILE);
        }

        private void chooseVideo() {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Choose a video");
            chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                    "Video files (mp4, m4v, mov, avi, mkv, webm, wmv, flv)",
                    "mp4", "m4v", "mov", "avi", "mkv", "webm", "wmv", "flv"));
            if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
            sendMedia(chooser.getSelectedFile(), Protocol.KIND_VIDEO);
        }

        void sendMedia(File file, String kind) {
            if (panel.app().client() == null) return;
            panel.progress.setProgress(0, true);
            String what = kind.equals(Protocol.KIND_VOICE) ? "voice message"
                    : kind.equals(Protocol.KIND_VIDEO) ? "video " + file.getName()
                    : "file " + file.getName();
            panel.addSystem("Sending " + what + " (" + MediaFiles.size(file.length()) + ")");
            new Thread(() -> {
                try {
                    panel.app().client().sendFile(panel.scope, file, kind);
                    panel.app().ui(() -> {
                        if (kind.equals(Protocol.KIND_VOICE)) panel.addVoice(panel.app().username(), file, true);
                        else if (kind.equals(Protocol.KIND_VIDEO)) panel.addVideo(panel.app().username(), file, file.getName(), true);
                        else panel.addFile(panel.app().username(), file, file.getName(), true);
                        panel.progress.setProgress(0, false);
                    });
                } catch (Exception e) {
                    panel.app().ui(() -> {
                        panel.addSystem("Send failed: " + e.getMessage());
                        panel.progress.setProgress(0, false);
                    });
                }
            }, "media-send").start();
        }

        // ----- voice recording -----

        private void toggleRecording() {
            if (recorder == null || !recorder.isRecording()) {
                recorder = new VoiceRecorder();
                try {
                    recorder.start();
                } catch (Exception e) {
                    recorder = null;
                    panel.addSystem("Cannot record: " + e.getMessage()
                            + ". Check that a microphone is connected and allowed for Java.");
                    return;
                }
                micBtn.setColors(Theme.REC, Color.WHITE);
                micBtn.setToolTipText("Stop recording");
                recLabel.setVisible(true);
                recLabel.setText("0:00");
                recordTimer = new Timer(300, e -> {
                    recLabel.setText(MediaFiles.clock(recorder.elapsedMillis()));
                    recLabel.repaint();
                });
                recordTimer.start();
                return;
            }
            if (recordTimer != null) recordTimer.stop();
            micBtn.setColors(null, Theme.MUTED);
            micBtn.setToolTipText("Record a voice message");
            recLabel.setVisible(false);
            micBtn.setEnabled(false);
            new Thread(() -> {
                File wav;
                try {
                    wav = recorder.stop();
                } catch (Exception e) {
                    recorder = null;
                    panel.app().ui(() -> {
                        panel.addSystem("Recording failed: " + e.getMessage());
                        micBtn.setEnabled(true);
                    });
                    return;
                }
                recorder = null;
                if (wav.length() <= 44) {
                    panel.app().ui(() -> {
                        panel.addSystem("Nothing was recorded.");
                        micBtn.setEnabled(true);
                    });
                    return;
                }
                panel.app().ui(() -> {
                    sendMedia(wav, Protocol.KIND_VOICE);
                    micBtn.setEnabled(true);
                });
            }, "voice-stop").start();
        }
}
