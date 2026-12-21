package com.securechat.client;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The SecureChat window. It owns the connection, the open rooms and the
 * wiring between the pieces: {@link ConnectScreen}, {@link ChatHeader},
 * {@link Sidebar}, and one {@link ChatPanel} (with its {@link Composer})
 * per conversation.
 *
 * Run: java com.securechat.client.ClientGUI   (see scripts/run-client)
 */
public class ClientGUI extends JFrame implements ChatClient.Listener {

    private ChatClient client;
    private String username;
    private String currentScope = "ALL";
    private int onlineCount;

    private final Map<String, ChatPanel> panels = new LinkedHashMap<>();
    private final Map<String, JButton> tabButtons = new LinkedHashMap<>();
    /** group name -> members, used to offer only people who are not in it yet. */
    private final Map<String, Set<String>> groupMembers = new java.util.HashMap<>();

    private final CardLayout roomCards = new CardLayout();
    private final JPanel roomHolder = new JPanel(roomCards);
    private final JPanel tabStrip = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);

    private final ConnectScreen connectScreen;
    private final ChatHeader header;
    private final Sidebar sidebar;

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        try {
            com.securechat.common.Keys.useClient();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Cannot prepare the TLS truststore: " + e.getMessage());
            return;
        }
        applyDialogTheme();
        SwingUtilities.invokeLater(() -> new ClientGUI().setVisible(true));
    }

    /** Dark colours for the stock dialogs (file chooser, prompts). */
    private static void applyDialogTheme() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
            UIManager.put("control", Theme.SURFACE);
            UIManager.put("info", Theme.SURFACE);
            UIManager.put("text", Theme.TEXT);
            UIManager.put("nimbusBase", Theme.BG);
            UIManager.put("nimbusBlueGrey", Theme.SURFACE_3);
            UIManager.put("nimbusLightBackground", Theme.SURFACE_2);
            UIManager.put("nimbusSelectionBackground", Theme.ACCENT);
            UIManager.put("nimbusFocus", Theme.ACCENT);
            UIManager.put("textForeground", Theme.TEXT);
            UIManager.put("textBackground", Theme.SURFACE_2);
            UIManager.put("OptionPane.background", Theme.SURFACE);
            UIManager.put("Panel.background", Theme.SURFACE);
            UIManager.put("TabbedPane.background", Theme.SURFACE);
        } catch (Exception ignored) {
        }
    }

    public ClientGUI() {
        super("SecureChat");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 600));
        setSize(1040, 680);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG);

        connectScreen = new ConnectScreen(this::connect);
        header = new ChatHeader(this::addMemberDialog);
        sidebar = new Sidebar(new Sidebar.Handler() {
            @Override
            public void message(String user) {
                if (!user.equals(username)) openPrivateTab(user);
            }

            @Override
            public void newGroup() {
                newGroupDialog();
            }
        });

        root.add(connectScreen, "connect");
        root.add(buildChatScreen(), "chat");
        add(root);
        cards.show(root, "connect");
        SwingUtilities.invokeLater(connectScreen::focusUsername);
    }

    // ------------------------------------------------------------- the shell

    private JPanel buildChatScreen() {
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(Theme.BG);
        main.add(header, BorderLayout.NORTH);
        main.add(sidebar, BorderLayout.WEST);

        JPanel centre = new JPanel(new BorderLayout());
        centre.setBackground(Theme.BG);
        tabStrip.setBackground(Theme.BG);
        tabStrip.setBorder(new EmptyBorder(10, 14, 6, 14));
        centre.add(tabStrip, BorderLayout.NORTH);

        roomHolder.setBackground(Theme.BG);
        roomHolder.setBorder(new EmptyBorder(0, 6, 10, 6));
        centre.add(roomHolder, BorderLayout.CENTER);
        main.add(centre, BorderLayout.CENTER);
        return main;
    }

    /** One pill tab per room; the selected one is accent coloured. */
    private void refreshTabs() {
        tabStrip.removeAll();
        tabButtons.clear();
        for (Map.Entry<String, ChatPanel> e : panels.entrySet()) {
            String scope = e.getKey();
            ChatPanel panel = e.getValue();
            Ui.Button tab = new Ui.Button(panel.title, Theme.SURFACE, Theme.SURFACE_3,
                    Theme.MUTED, Theme.TEXT, 14);
            tab.setBorder(new EmptyBorder(7, 14, 7, 14));
            tab.setFont(Theme.BODY_BOLD);
            tab.addActionListener(ev -> selectRoom(scope));
            tabButtons.put(scope, tab);
            tabStrip.add(tab);
        }
        styleTabs();
        tabStrip.revalidate();
        tabStrip.repaint();
    }

    private void styleTabs() {
        for (Map.Entry<String, JButton> e : tabButtons.entrySet()) {
            JButton b = e.getValue();
            boolean active = e.getKey().equals(currentScope);
            if (b instanceof Ui.Button) {
                Ui.Button pill = (Ui.Button) b;
                if (active) pill.setPalette(Theme.ACCENT, Theme.ACCENT_HOVER, Color.WHITE, Color.WHITE);
                else pill.setPalette(Theme.SURFACE, Theme.SURFACE_3, Theme.MUTED, Theme.TEXT);
            }
        }
    }

    private void selectRoom(String scope) {
        ChatPanel p = panels.get(scope);
        if (p == null) return;
        currentScope = scope;
        roomCards.show(roomHolder, scope);
        header.setRoom(p.title, subtitleFor(p));
        header.showAddMember(scope.startsWith("#"));
        styleTabs();
        SwingUtilities.invokeLater(p::focusInput);
    }

    private String subtitleFor(ChatPanel panel) {
        if (panel.scope.equals("ALL")) {
            return onlineCount + (onlineCount == 1 ? " person online" : " people online");
        }
        return panel.subtitle;
    }

    // ----------------------------------------------------------------- rooms

    private void addRoom(String scope, String title, String subtitle) {
        if (panels.containsKey(scope)) return;
        ChatPanel p = new ChatPanel(this, title, subtitle, scope);
        panels.put(scope, p);
        roomHolder.add(p, scope);
        refreshTabs();
    }

    private void openPrivateTab(String target) {
        if (!panels.containsKey(target)) addRoom(target, target, "Private conversation");
        selectRoom(target);
    }

    /** Adds one of the online users to the group that is currently open. */
    private void addMemberDialog() {
        if (!currentScope.startsWith("#") || client == null) return;
        String group = currentScope.substring(1);
        ChatPanel panel = panels.get(currentScope);
        Set<String> members = groupMembers.computeIfAbsent(group, k -> new HashSet<>());
        List<String> candidates = new ArrayList<>();
        for (String u : sidebar.users()) {
            if (!u.equals(username) && !members.contains(u)) candidates.add(u);
        }
        if (candidates.isEmpty()) {
            if (panel != null) panel.addSystem("Everyone online is already in this group.");
            return;
        }
        Object[] options = candidates.toArray();
        String pick = (String) JOptionPane.showInputDialog(this,
                "Add to " + group + ":", "Add member",
                JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
        if (pick == null) return;
        client.addToGroup(group, pick);
        members.add(pick);
        if (panel != null) panel.addSystem("Adding " + pick + " to the group...");
    }

    private void newGroupDialog() {
        String name = JOptionPane.showInputDialog(this, "Group name:", "New group",
                JOptionPane.PLAIN_MESSAGE);
        if (name == null || name.trim().isEmpty()) return;
        List<String> members = new ArrayList<>();
        for (String u : sidebar.users()) {
            if (!u.equals(username)
                    && JOptionPane.showConfirmDialog(this, "Add " + u + "?",
                    "Group members", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                members.add(u);
            }
        }
        client.createGroup(name.trim(), members);
    }

    // --------------------------------------------------------- the connection

    private void connect(String host, int port, String user) {
        client = new ChatClient(host, port, this);
        new Thread(() -> {
            try {
                client.connect(user);
            } catch (Exception e) {
                SwingUtilities.invokeLater(() ->
                        connectScreen.setStatus("Connection failed: " + e.getMessage(), true));
            }
        }, "connect").start();
    }

    // ----------------------------------------------------- ChatClient events

    @Override
    public void onLoginOk(String user) {
        username = user;
        ui(() -> {
            header.setUser(user);
            addRoom("ALL", "Public room", "Everyone connected");
            selectRoom("ALL");
            cards.show(root, "chat");
            setTitle("SecureChat - " + user);
        });
    }

    @Override
    public void onError(String text) {
        ui(() -> {
            if (username == null) {
                connectScreen.setStatus(text, true);
            } else {
                ChatPanel p = panels.get(currentScope);
                if (p != null) p.addSystem(text);
            }
        });
    }

    @Override
    public void onUsers(List<String> users) {
        ui(() -> {
            onlineCount = users.size();
            sidebar.setUsers(users, username);
            ChatPanel p = panels.get(currentScope);
            if (p != null) header.setRoom(p.title, subtitleFor(p));
        });
    }

    @Override
    public void onPublicMessage(String from, String text) {
        ui(() -> {
            ChatPanel p = panels.get("ALL");
            if (p != null) p.addMessage(from, text, from.equals(username));
        });
    }

    @Override
    public void onPrivateMessage(String from, String text) {
        ui(() -> {
            openPrivateTab(from);
            panels.get(from).addMessage(from, text, false);
        });
    }

    @Override
    public void onGroupMessage(String group, String from, String text) {
        ui(() -> {
            String scope = "#" + group;
            if (!panels.containsKey(scope)) addRoom(scope, group, "Group room");
            panels.get(scope).addMessage(from, text, from.equals(username));
        });
    }

    @Override
    public void onGroupNew(String group, List<String> members) {
        ui(() -> {
            groupMembers.put(group, new HashSet<>(members));
            String scope = "#" + group;
            boolean fresh = !panels.containsKey(scope);
            if (fresh) addRoom(scope, group, "Group room");
            panels.get(scope).addSystem((fresh ? "Group created with " : "You were added to the group: ")
                    + String.join(", ", members));
            if (fresh) selectRoom(scope);
        });
    }

    @Override
    public void onGroupInfo(String group, String text) {
        ui(() -> {
            ChatPanel p = panels.get("#" + group);
            if (p != null) p.addSystem(text);
        });
    }

    @Override
    public void onInfo(String text) {
        ui(() -> {
            ChatPanel p = panels.get("ALL");
            if (p != null) p.addSystem(text);
        });
    }

    @Override
    public void onFileStart(String from, String scope, String filename, String kind, long size) {
        ui(() -> {
            ChatPanel p = panelFor(from, scope);
            String what = kind.equals("voice") ? "a voice message"
                    : kind.equals("video") ? "a video (" + filename + ")"
                    : "a file: " + filename;
            p.addSystem(from + " is sending " + what + " (" + MediaFiles.size(size) + ")");
            p.progress.setProgress(0, true);
        });
    }

    @Override
    public void onFileProgress(String filename, long received, long total) {
        ui(() -> panels.values().forEach(p -> {
            if (p.progress.isVisible() && total > 0) {
                p.progress.setProgress((int) (received * 100 / total), true);
            }
        }));
    }

    @Override
    public void onFileDone(String from, String scope, String filename, String kind, byte[] data) {
        if (from.equals(username)) {
            ui(() -> panels.values().forEach(p -> p.progress.setProgress(0, false)));
            return;
        }
        File saved = null;
        try {
            saved = MediaFiles.newReceivedFile(filename);
            MediaFiles.write(saved, data);
        } catch (Exception ignored) {
        }
        final File file = saved;
        ui(() -> {
            ChatPanel p = panelFor(from, scope);
            p.progress.setProgress(0, false);
            if (kind.equals("voice") && file != null) {
                p.addVoice(from, file, false);
            } else if (kind.equals("video") && file != null) {
                p.addVideo(from, file, filename, false);
            } else if (file != null) {
                p.addFile(from, file, filename, false);
            } else {
                p.addSystem("Could not store " + filename);
            }
        });
    }

    @Override
    public void onSendProgress(String filename, long sent, long total) {
        ui(() -> {
            ChatPanel p = panels.get(currentScope);
            if (p != null && total > 0) p.progress.setProgress((int) (sent * 100 / total), true);
        });
    }

    @Override
    public void onDisconnected() {
        ui(() -> {
            JOptionPane.showMessageDialog(this, "Disconnected from server.");
            System.exit(0);
        });
    }

    // ------------------------------------------------------------- helpers

    private ChatPanel panelFor(String from, String scope) {
        if (scope != null && scope.startsWith("#")) {
            if (!panels.containsKey(scope)) addRoom(scope, scope.substring(1), "Group room");
            return panels.get(scope);
        }
        if (scope != null && !scope.equalsIgnoreCase("ALL")) {
            openPrivateTab(from);
            return panels.get(from);
        }
        return panels.get("ALL");
    }

    /** Asks where to put a copy of a received file, then copies it there. */
    void saveAs(File source, String suggestedName) {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(suggestedName));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            Files.copy(source.toPath(), chooser.getSelectedFile().toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            ChatPanel p = panels.get(currentScope);
            if (p != null) p.addSystem("Saved " + chooser.getSelectedFile().getName());
        } catch (Exception e) {
            ChatPanel p = panels.get(currentScope);
            if (p != null) p.addSystem("Save failed: " + e.getMessage());
        }
    }

    ChatClient client() {
        return client;
    }

    String username() {
        return username;
    }

    void ui(Runnable r) {
        SwingUtilities.invokeLater(r);
    }
}
