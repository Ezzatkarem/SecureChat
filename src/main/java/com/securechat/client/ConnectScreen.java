package com.securechat.client;

import com.securechat.common.Protocol;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * The connect card: server address, port and username, the LAN discovery
 * button and the Connect button. It only collects the values; the window
 * ({@link ClientGUI}) does the actual connection.
 */
class ConnectScreen extends JPanel {

    /** Called when the user presses Connect with valid values. */
    interface Handler {
        void connect(String host, int port, String user);
    }

    private final Handler handler;
    private final Ui.Placeholder hostField = new Ui.Placeholder();
    private final Ui.Placeholder portField = new Ui.Placeholder();
    private final Ui.Placeholder userField = new Ui.Placeholder();
    private final JLabel status = new JLabel(" ");

    ConnectScreen(Handler handler) {
        super(new GridBagLayout());
        this.handler = handler;

        Ui.Round card = new Ui.Round(new GridBagLayout(), Theme.SURFACE, 26);
        card.setLine(Theme.BORDER);
        card.setBorder(new EmptyBorder(30, 34, 30, 34));
        card.setPreferredSize(new Dimension(430, 480));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brand.setOpaque(false);
        brand.add(Ui.logoMark(40));
        JLabel name = new JLabel("SecureChat");
        name.setFont(Theme.H1);
        name.setForeground(Theme.TEXT);
        brand.add(name);
        card.add(brand, c);

        JLabel sub = new JLabel("Encrypted LAN chat - IT431 project");
        sub.setFont(Theme.SMALL);
        sub.setForeground(Theme.MUTED);
        c.gridy = 1;
        c.insets = new Insets(6, 2, 22, 0);
        card.add(sub, c);

        hostField.setHint("127.0.0.1");
        hostField.setText("127.0.0.1");
        portField.setHint("5555");
        portField.setText(String.valueOf(Protocol.DEFAULT_PORT));
        userField.setHint("your name");

        c.insets = new Insets(0, 0, 12, 0);
        c.gridy = 2;
        card.add(field("Server address", hostField), c);
        c.gridy = 3;
        card.add(field("Port", portField), c);
        c.gridy = 4;
        card.add(field("Username", userField), c);

        Ui.Button find = new Ui.Button("Find server on LAN", Theme.SURFACE_3, Theme.BORDER,
                Theme.TEXT, Color.WHITE, 12);
        Ui.Button connect = new Ui.Button("Connect", Theme.ACCENT, Theme.ACCENT_HOVER,
                Color.WHITE, Color.WHITE, 12);
        connect.setFont(Theme.H2);

        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
        buttons.setOpaque(false);
        buttons.add(find);
        buttons.add(connect);
        c.gridy = 5;
        c.insets = new Insets(10, 0, 14, 0);
        card.add(buttons, c);

        status.setFont(Theme.SMALL);
        status.setForeground(Theme.MUTED);
        c.gridy = 6;
        c.insets = new Insets(0, 2, 0, 0);
        card.add(status, c);

        find.addActionListener(e -> discover());
        connect.addActionListener(e -> submit());
        userField.addActionListener(e -> submit());

        add(card);
    }

    /** Shows a message under the buttons; red for errors, grey for progress. */
    void setStatus(String text, boolean error) {
        status.setForeground(error ? Theme.REC : Theme.MUTED);
        status.setText(text);
    }

    void focusUsername() {
        userField.requestFocusInWindow();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Ui.aa(g2);
        g2.setColor(Theme.BG);
        g2.fillRect(0, 0, getWidth(), getHeight());
        RadialGradientPaint paint = new RadialGradientPaint(
                new Point(getWidth() / 2, (int) (getHeight() * 0.34)),
                Math.max(getWidth(), getHeight()) * 0.62f,
                new float[]{0f, 1f},
                new Color[]{Ui.alpha(Theme.ACCENT, 70), Ui.alpha(Theme.ACCENT, 0)});
        g2.setPaint(paint);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
    }

    private JPanel field(String label, JTextField input) {
        JPanel box = new JPanel(new BorderLayout(0, 6));
        box.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setFont(Theme.TINY);
        l.setForeground(Theme.MUTED);
        box.add(l, BorderLayout.NORTH);
        Ui.Round wrap = new Ui.Round(new BorderLayout(), Theme.SURFACE_2, 12);
        wrap.setLine(Theme.BORDER);
        wrap.setBorder(new EmptyBorder(2, 6, 2, 6));
        wrap.add(input, BorderLayout.CENTER);
        box.add(wrap, BorderLayout.CENTER);
        return box;
    }

    private void discover() {
        setStatus("Searching the network...", false);
        new Thread(() -> {
            Discovery.Found found = Discovery.findServer(4000);
            SwingUtilities.invokeLater(() -> {
                if (found != null) {
                    hostField.setText(found.host());
                    portField.setText(String.valueOf(found.port()));
                    setStatus("Found server at " + found.host() + ":" + found.port(), false);
                } else {
                    setStatus("No server found. Type the address manually.", false);
                }
            });
        }, "discovery").start();
    }

    private void submit() {
        String host = hostField.getText().trim();
        String user = userField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            setStatus("Port must be a number.", true);
            return;
        }
        if (host.isEmpty() || user.isEmpty()) {
            setStatus("Server and username are required.", true);
            return;
        }
        setStatus("Connecting with TLS...", false);
        handler.connect(host, port, user);
    }
}
