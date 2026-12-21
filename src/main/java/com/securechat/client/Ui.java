package com.securechat.client;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;


/** Small hand-drawn Swing widgets that give the app its modern look. */
public final class Ui {

    private Ui() {}

    /** Draws an icon of the given size in the given colour, with the origin at 0,0. */
    public interface Painter {
        void paint(Graphics2D g, int size, Color color);
    }

    public static void aa(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    public static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    /** A panel that paints a rounded rectangle behind its children. */
    public static class Round extends JPanel {
        private final int radius;
        private Color fill;
        private Color line;

        public Round(LayoutManager layout, Color fill, int radius) {
            super(layout);
            this.fill = fill;
            this.radius = radius;
            setOpaque(false);
        }

        public Round setFill(Color c) {
            fill = c;
            repaint();
            return this;
        }

        public Round setLine(Color c) {
            line = c;
            repaint();
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            aa(g2);
            if (fill != null) {
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            }
            if (line != null) {
                g2.setColor(line);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Rounded button with an optional vector icon. */
    public static class Button extends JButton {
        private Color base;
        private Color hover;
        private Color fg;
        private Color fgHover;
        private final int radius;
        private Painter icon;
        private int iconSize;

        public Button(String text, Color base, Color hover, Color fg, Color fgHover, int radius) {
            super(text);
            this.base = base;
            this.hover = hover;
            this.fg = fg;
            this.fgHover = fgHover;
            this.radius = radius;
            setForeground(fg);
            setFont(Theme.BODY_BOLD);
            setBorder(new EmptyBorder(9, 16, 9, 16));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { repaint(); }
                @Override public void mouseExited(MouseEvent e) { repaint(); }
            });
        }

        public Button setPalette(Color base, Color hover, Color fg, Color fgHover) {
            this.base = base;
            this.hover = hover;
            this.fg = fg;
            this.fgHover = fgHover;
            repaint();
            return this;
        }

        public Button withIcon(Painter painter, int size) {
            this.icon = painter;
            this.iconSize = size;
            setBorder(new EmptyBorder(8, 12, 8, 14));
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            aa(g2);
            boolean hot = getModel().isRollover();
            g2.setColor(hot ? hover : base);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            Color text = hot ? fgHover : fg;
            g2.setColor(text);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            String label = getText() == null ? "" : getText();
            int tw = label.isEmpty() ? 0 : fm.stringWidth(label);
            int gap = icon != null && !label.isEmpty() ? 7 : 0;
            int total = tw + (icon == null ? 0 : iconSize) + gap;
            int x = (getWidth() - total) / 2;
            int cy = getHeight() / 2;
            if (icon != null) {
                Graphics2D ig = (Graphics2D) g2.create();
                ig.translate(x, cy - iconSize / 2);
                icon.paint(ig, iconSize, text);
                ig.dispose();
                x += iconSize + gap;
            }
            if (!label.isEmpty()) {
                g2.drawString(label, x, cy + (fm.getAscent() - fm.getDescent()) / 2);
            }
            g2.dispose();
        }
    }

    /** Square icon-only button with a hover wash. */
    public static class IconButton extends JButton {
        private final Painter painter;
        private final int diameter;
        private final int iconSize;
        private Color fill;
        private Color iconColor;

        public IconButton(String tip, int diameter, int iconSize,
                          Painter painter, Color fill, Color iconColor) {
            this.diameter = diameter;
            this.iconSize = iconSize;
            this.painter = painter;
            this.fill = fill;
            this.iconColor = iconColor;
            setToolTipText(tip);
            setPreferredSize(new Dimension(diameter, diameter));
            setMinimumSize(new Dimension(diameter, diameter));
            setMaximumSize(new Dimension(diameter, diameter));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { repaint(); }
                @Override public void mouseExited(MouseEvent e) { repaint(); }
            });
        }

        public void setColors(Color fill, Color iconColor) {
            this.fill = fill;
            this.iconColor = iconColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            aa(g2);
            boolean hot = getModel().isRollover();
            Color bg = fill;
            if (hot && bg == null) bg = Ui.alpha(Theme.TEXT, 20);
            if (hot && bg != null) bg = new Color(Math.min(255, bg.getRed() + 14),
                    Math.min(255, bg.getGreen() + 14), Math.min(255, bg.getBlue() + 14), bg.getAlpha());
            if (bg != null) {
                g2.setColor(bg);
                g2.fillOval(0, 0, diameter, diameter);
            }
            Graphics2D ig = (Graphics2D) g2.create();
            ig.translate((diameter - iconSize) / 2f, (diameter - iconSize) / 2f);
            painter.paint(ig, iconSize, iconColor);
            ig.dispose();
            g2.dispose();
        }
    }

    /** Rounded-square avatar with the user's initials. */
    public static class Avatar extends JComponent {
        private String name;
        private final int size;

        public Avatar(String name, int size) {
            this.name = name;
            this.size = size;
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
            setMaximumSize(new Dimension(size, size));
        }

        public void setName(String name) {
            this.name = name;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            aa(g2);
            Color c = Theme.nameColor(name);
            g2.setColor(alpha(c, 46));
            g2.fillRoundRect(0, 0, size, size, size / 3, size / 3);
            g2.setColor(c);
            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(10, size / 3)));
            String ini = Theme.initials(name);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(ini, (size - fm.stringWidth(ini)) / 2f,
                    (size - fm.getHeight()) / 2f + fm.getAscent());
            g2.dispose();
        }
    }

    /** Slim rounded scrollbar. */
    public static class ThinScroll extends BasicScrollBarUI {
        @Override protected void configureScrollBarColors() {
            thumbColor = new Color(0x3A4552);
            trackColor = new Color(0, 0, 0, 0);
        }

        @Override protected JButton createDecreaseButton(int orientation) { return zero(); }
        @Override protected JButton createIncreaseButton(int orientation) { return zero(); }

        private JButton zero() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }

        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            // transparent track
        }

        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            Graphics2D g2 = (Graphics2D) g.create();
            aa(g2);
            g2.setColor(thumbColor);
            int w = 6;
            g2.fillRoundRect(r.x + (r.width - w) / 2, r.y + 2, w, Math.max(8, r.height - 4), w, w);
            g2.dispose();
        }
    }

    /** Text field that shows a placeholder while empty and unfocused. */
    public static class Placeholder extends JTextField {
        private String hint = "";

        public Placeholder() {
            setOpaque(false);
            setBorder(new EmptyBorder(6, 8, 6, 8));
            setForeground(Theme.TEXT);
            setCaretColor(Theme.ACCENT_HOVER);
            setFont(Theme.BODY);
            setSelectionColor(Theme.ACCENT);
            setSelectedTextColor(Color.WHITE);
        }

        public void setHint(String hint) {
            this.hint = hint;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty() && hint != null && !hint.isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                aa(g2);
                g2.setColor(Theme.FAINT);
                g2.setFont(getFont());
                Insets in = getInsets();
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(hint, in.left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        }
    }

    /** Thin progress line used under the message box while a file uploads. */
    public static class ProgressLine extends JComponent {
        private int value;
        private boolean active;

        public ProgressLine() {
            setPreferredSize(new Dimension(10, 4));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 4));
            setOpaque(false);
        }

        public void setProgress(int value, boolean active) {
            this.value = Math.max(0, Math.min(100, value));
            this.active = active;
            setVisible(active);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (!active) return;
            Graphics2D g2 = (Graphics2D) g.create();
            aa(g2);
            g2.setColor(Theme.SURFACE_3);
            g2.fillRoundRect(0, 0, getWidth(), 4, 4, 4);
            g2.setColor(Theme.ACCENT);
            g2.fillRoundRect(0, 0, Math.max(4, getWidth() * value / 100), 4, 4, 4);
            g2.dispose();
        }
    }

    /** The small rounded app mark: a violet tile with "SC". */
    public static JComponent logoMark(int size) {
        return new JComponent() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(size, size);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                aa(g2);
                GradientPaint grad = new GradientPaint(0, 0, Theme.ACCENT_HOVER, size, size, Theme.ACCENT);
                g2.setPaint(grad);
                g2.fillRoundRect(0, 0, size, size, size / 3, size / 3);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(11, size / 3)));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString("SC", (size - fm.stringWidth("SC")) / 2f,
                        (size - fm.getHeight()) / 2f + fm.getAscent());
                g2.dispose();
            }
        };
    }

    /** Small rounded tag, e.g. "you" or the online count. */
    public static class Chip extends JLabel {
        private final Color bg;

        public Chip(String text, Color bg, Color fg) {
            super(text);
            this.bg = bg;
            setForeground(fg);
            setFont(Theme.TINY);
            setBorder(new EmptyBorder(2, 7, 2, 7));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            aa(g2);
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
