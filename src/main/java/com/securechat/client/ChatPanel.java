package com.securechat.client;

import com.securechat.common.Protocol;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * One conversation tab: the scrolling list of message rows, the bubbles and
 * the cards for voice messages, videos and files. The input bar itself lives
 * in {@link Composer}.
 */
class ChatPanel extends JPanel {
        final String title;
        final String subtitle;
        final String scope;
        final JPanel list = new JPanel();
        final Ui.ProgressLine progress = new Ui.ProgressLine();
        private final ClientGUI app;
        private final JScrollPane scroll;
        private final Composer composer;

        ChatPanel(ClientGUI app, String title, String subtitle, String scope) {
            super(new BorderLayout(0, 8));
            this.app = app;
            this.title = title;
            this.subtitle = subtitle;
            this.scope = scope;
            setOpaque(false);
            setBorder(new EmptyBorder(4, 8, 4, 8));

            list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
            list.setOpaque(false);
            list.setBorder(new EmptyBorder(10, 6, 10, 6));

            JPanel holder = new JPanel(new BorderLayout());
            holder.setOpaque(false);
            holder.add(list, BorderLayout.NORTH);

            scroll = new JScrollPane(holder);
            scroll.setBorder(null);
            scroll.setOpaque(false);
            scroll.getViewport().setOpaque(false);
            scroll.getVerticalScrollBar().setUI(new Ui.ThinScroll());
            scroll.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
            scroll.getVerticalScrollBar().setUnitIncrement(18);
            add(scroll, BorderLayout.CENTER);
            composer = new Composer(this);
            add(composer, BorderLayout.SOUTH);
        }

        ClientGUI app() {
            return app;
        }

        void focusInput() {
            composer.focusInput();
        }

        void sendText(String text) {
            if (text == null || text.isEmpty() || app.client() == null) return;
            new Thread(() -> {
                if (scope.equals("ALL")) app.client().sendPublic(text);
                else if (scope.startsWith("#")) app.client().sendGroup(scope.substring(1), text);
                else app.client().sendPrivate(scope, text);
                if (!scope.equals("ALL")) app.ui(() -> addMessage(app.username(), text, true));
            }, "send").start();
        }

        void addMessage(String from, String text, boolean mine) {
            Ui.Round bubble = new Ui.Round(new BorderLayout(),
                    mine ? Theme.ACCENT : Theme.BUBBLE_OTHER, 16);
            if (!mine) bubble.setLine(Theme.BORDER);
            bubble.setBorder(new EmptyBorder(9, 13, 9, 13));
            JLabel l = new JLabel(html(text));
            l.setFont(Theme.BODY);
            l.setForeground(mine ? Color.WHITE : Theme.TEXT);
            bubble.add(l, BorderLayout.CENTER);
            addRow(row(from, bubble, mine));
        }

        void addSystem(String text) {
            JLabel l = new JLabel(text);
            l.setFont(Theme.SMALL);
            l.setForeground(Theme.FAINT);
            l.setHorizontalAlignment(SwingConstants.CENTER);
            JPanel row = new JPanel(new BorderLayout());
            row.setOpaque(false);
            row.setBorder(new EmptyBorder(6, 0, 6, 0));
            row.add(l, BorderLayout.CENTER);
            addRow(row);
        }

        // ----- media bubbles -----

        void addVoice(String from, File wav, boolean mine) {
            String dur = MediaFiles.duration(wav);
            JComponent content = mediaContent("Voice message",
                    (dur.isEmpty() ? "" : dur + "  -  ") + MediaFiles.size(wav.length()),
                    Icons::mic, Theme.ACCENT, new String[]{"Play", "Save"}, new Runnable[]{
                            () -> {
                                try {
                                    AudioPlayer.play(wav);
                                } catch (Throwable ex) {
                                    addSystem("Cannot play audio: " + ex.getMessage());
                                }
                            },
                            () -> app.saveAs(wav, wav.getName())
                    }, wav);
            addRow(row(from, mediaBubble(content, mine), mine));
        }

        void addVideo(String from, File video, String filename, boolean mine) {
            String name = filename == null ? video.getName() : filename;
            JComponent content = mediaContent(name, MediaFiles.size(video.length()),
                    Icons::video, new Color(0x22C55E), new String[]{"Play", "Save"}, new Runnable[]{
                            () -> {
                                try {
                                    VideoPlayer.open(video);
                                } catch (Throwable ex) {
                                    addSystem("Cannot open video: " + ex.getMessage());
                                }
                            },
                            () -> app.saveAs(video, name)
                    }, video);
            addRow(row(from, mediaBubble(content, mine), mine));
        }

        JComponent mediaContent(String heading, String meta,
                                        Ui.Painter icon,
                                        Color iconColor, String[] labels, Runnable[] actions, File file) {
            return mediaContent(iconChip(icon, iconColor, 38), heading, meta, labels, actions, file);
        }

        JComponent mediaContent(JComponent leading, String heading, String meta,
                                        String[] labels, Runnable[] actions, File file) {
            JPanel content = new JPanel(new BorderLayout(10, 0));
            content.setOpaque(false);
            content.add(leading, BorderLayout.WEST);

            JPanel text = new JPanel();
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            text.setOpaque(false);
            JLabel head = new JLabel(heading);
            head.setFont(Theme.BODY_BOLD);
            head.setForeground(Theme.TEXT);
            head.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel sub = new JLabel(meta);
            sub.setFont(Theme.SMALL);
            sub.setForeground(Theme.MUTED);
            sub.setAlignmentX(Component.LEFT_ALIGNMENT);
            text.add(head);
            text.add(Box.createVerticalStrut(2));
            text.add(sub);
            content.add(text, BorderLayout.CENTER);

            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            buttons.setOpaque(false);
            for (int i = 0; i < labels.length; i++) {
                Ui.Button b = new Ui.Button(labels[i], Ui.alpha(Theme.TEXT, 18),
                        Ui.alpha(Theme.TEXT, 32), Theme.TEXT, Color.WHITE, 10);
                b.setFont(Theme.TINY);
                b.setBorder(new EmptyBorder(6, 12, 6, 12));
                if (i == 0) b.withIcon(Icons::play, 11);
                else b.withIcon(Icons::save, 11);
                Runnable action = actions[i];
                b.addActionListener(e -> action.run());
                buttons.add(b);
            }
            content.add(buttons, BorderLayout.EAST);
            return content;
        }

        JComponent iconChip(Ui.Painter icon,
                                    Color color, int size) {
            return new JComponent() {
                @Override
                public Dimension getPreferredSize() {
                    return new Dimension(size, size);
                }

                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    Ui.aa(g2);
                    g2.setColor(Ui.alpha(color, 46));
                    g2.fillRoundRect(0, 0, size, size, 12, 12);
                    Graphics2D ig = (Graphics2D) g2.create();
                    ig.translate((size - 18) / 2f, (size - 18) / 2f);
                    icon.paint(ig, 18, color);
                    ig.dispose();
                    g2.dispose();
                }
            };
        }

        /** A plain file, image or anything else: a card that stays in the chat with Open and Save. */
        void addFile(String from, File file, String filename, boolean mine) {
            String name = filename == null ? file.getName() : filename;
            JComponent leading = MediaFiles.isImage(name)
                    ? imageThumb(file, 64) : iconChip(Icons::clip, Theme.ACCENT, 38);
            JComponent content = mediaContent(leading, name, MediaFiles.size(file.length()),
                    new String[]{"Open", "Save"}, new Runnable[]{
                            () -> openFile(file),
                            () -> app.saveAs(file, name)
                    }, file);
            addRow(row(from, mediaBubble(content, mine), mine));
        }

        void openFile(File file) {
            try {
                VideoPlayer.open(file);
            } catch (Throwable ex) {
                addSystem("Cannot open " + file.getName() + ": " + ex.getMessage());
            }
        }

        /** Small square preview of an image; clicking it opens the picture. */
        JComponent imageThumb(File file, int size) {
            java.awt.image.BufferedImage loaded = null;
            try {
                loaded = javax.imageio.ImageIO.read(file);
            } catch (Exception ignored) {
            }
            final java.awt.image.BufferedImage pic = loaded;
            JComponent thumb = new JComponent() {
                @Override
                public Dimension getPreferredSize() {
                    return new Dimension(size, size);
                }

                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    Ui.aa(g2);
                    java.awt.geom.RoundRectangle2D shape = new java.awt.geom.RoundRectangle2D.Float(
                            0, 0, size, size, 12, 12);
                    g2.setClip(shape);
                    if (pic != null) {
                        double scale = Math.max(size / (double) pic.getWidth(),
                                size / (double) pic.getHeight());
                        int w = (int) Math.round(pic.getWidth() * scale);
                        int h = (int) Math.round(pic.getHeight() * scale);
                        g2.drawImage(pic, (size - w) / 2, (size - h) / 2, w, h, null);
                    } else {
                        g2.setColor(Theme.SURFACE_3);
                        g2.fillRoundRect(0, 0, size, size, 12, 12);
                    }
                    g2.setClip(null);
                    g2.setColor(Theme.BORDER);
                    g2.draw(shape);
                    g2.dispose();
                }
            };
            thumb.setToolTipText("Click to open " + file.getName());
            thumb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            thumb.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    openFile(file);
                }
            });
            return thumb;
        }

        Ui.Round mediaBubble(JComponent content, boolean mine) {
            Ui.Round bubble = new Ui.Round(new BorderLayout(),
                    mine ? Ui.alpha(Theme.ACCENT, 46) : Theme.BUBBLE_OTHER, 16);
            bubble.setLine(mine ? Ui.alpha(Theme.ACCENT, 120) : Theme.BORDER);
            bubble.setBorder(new EmptyBorder(10, 12, 10, 12));
            bubble.add(content, BorderLayout.CENTER);
            return bubble;
        }

        JPanel row(String from, JComponent bubble, boolean mine) {
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            row.setBorder(new EmptyBorder(4, 6, 4, 6));

            JPanel col = new JPanel();
            col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
            col.setOpaque(false);

            JPanel meta = new JPanel(new FlowLayout(mine ? FlowLayout.RIGHT : FlowLayout.LEFT, 6, 0));
            meta.setOpaque(false);
            JLabel who = new JLabel(mine ? "You" : from);
            who.setFont(Theme.BODY_BOLD);
            who.setForeground(mine ? Theme.MUTED : Theme.nameColor(from));
            JLabel when = new JLabel(stamp());
            when.setFont(Theme.SMALL);
            when.setForeground(Theme.FAINT);
            meta.add(who);
            meta.add(when);
            meta.setAlignmentX(mine ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT);
            bubble.setAlignmentX(mine ? Component.RIGHT_ALIGNMENT : Component.LEFT_ALIGNMENT);
            col.add(meta);
            col.add(Box.createVerticalStrut(3));
            col.add(bubble);

            if (mine) {
                row.add(col, BorderLayout.EAST);
            } else {
                JPanel wrap = new JPanel(new BorderLayout(8, 0));
                wrap.setOpaque(false);
                wrap.add(new Ui.Avatar(from, 34), BorderLayout.WEST);
                wrap.add(col, BorderLayout.CENTER);
                row.add(wrap, BorderLayout.WEST);
            }
            return row;
        }

        void addRow(JComponent row) {
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            JPanel wrap = new JPanel(new BorderLayout());
            wrap.setOpaque(false);
            wrap.add(row, BorderLayout.CENTER);
            list.add(wrap);
            list.revalidate();
            list.repaint();
            SwingUtilities.invokeLater(() -> {
                JScrollBar bar = scroll.getVerticalScrollBar();
                bar.setValue(bar.getMaximum());
            });
        }

        // ----- sending files -----

    // ------------------------------------------------------------- helpers

    static String stamp() {
        return new SimpleDateFormat("h:mm a", java.util.Locale.ENGLISH).format(new Date());
    }

    static String html(String line) {
        return "<html><div style='width:" + wrapWidth(line) + "px'>" + escape(line) + "</div></html>";
    }

    /** Bubble text wraps at 430px, but short lines keep a narrow bubble. */
    static int wrapWidth(String line) {
        int widest = 0;
        for (String part : line.split("\n")) {
            widest = Math.max(widest, part.length());
        }
        return Math.min(430, Math.max(70, widest * 8 + 8));
    }

    static String escape(String s) {
        StringBuilder b = new StringBuilder(s.length() + 16);
        for (char ch : s.toCharArray()) {
            switch (ch) {
                case '&' -> b.append("&amp;");
                case '<' -> b.append("&lt;");
                case '>' -> b.append("&gt;");
                case '"' -> b.append("&quot;");
                case '\n' -> b.append("<br>");
                default -> b.append(ch);
            }
        }
        return b.toString();
    }
}
