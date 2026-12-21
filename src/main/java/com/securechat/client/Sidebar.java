package com.securechat.client;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * The left column: the ONLINE header with a live count, one row per connected
 * user (avatar, name, green dot, "you" tag) and the Message / New group
 * buttons underneath.
 */
class Sidebar extends JPanel {

    /** What the sidebar asks the window to do. */
    interface Handler {
        void message(String user);

        void newGroup();
    }

    private final Handler handler;
    private final DefaultListModel<String> usersModel = new DefaultListModel<>();
    private final JList<String> userList = new JList<>(usersModel);
    private final Ui.Chip onlineChip = new Ui.Chip("0", Ui.alpha(Theme.ONLINE, 46), Theme.ONLINE);
    private String me = "";

    Sidebar(Handler handler) {
        super(new BorderLayout());
        this.handler = handler;
        setBackground(Theme.SURFACE);
        setPreferredSize(new Dimension(230, 0));
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setBorder(new EmptyBorder(16, 18, 10, 18));
        JLabel title = new JLabel("ONLINE");
        title.setFont(Theme.TINY);
        title.setForeground(Theme.MUTED);
        head.add(title, BorderLayout.WEST);
        head.add(onlineChip, BorderLayout.EAST);
        add(head, BorderLayout.NORTH);

        userList.setOpaque(false);
        userList.setCellRenderer(new UserCell());
        userList.setFixedCellHeight(48);
        userList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        userList.setBorder(new EmptyBorder(0, 8, 0, 8));
        userList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && selectedUser() != null) {
                    Sidebar.this.handler.message(selectedUser());
                }
            }
        });
        JScrollPane scroll = new JScrollPane(userList);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUI(new Ui.ThinScroll());
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        add(scroll, BorderLayout.CENTER);

        Ui.Button messageBtn = new Ui.Button("Message", Theme.ACCENT, Theme.ACCENT_HOVER,
                Color.WHITE, Color.WHITE, 12).withIcon(Icons::send, 14);
        Ui.Button groupBtn = new Ui.Button("New group", Theme.SURFACE_3, Theme.BORDER,
                Theme.TEXT, Theme.TEXT, 12).withIcon(Icons::plus, 14);
        messageBtn.addActionListener(e -> {
            String target = selectedUser();
            if (target != null) handler.message(target);
        });
        groupBtn.addActionListener(e -> handler.newGroup());

        JPanel bottom = new JPanel(new GridLayout(2, 1, 0, 8));
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(10, 14, 16, 14));
        bottom.add(messageBtn);
        bottom.add(groupBtn);
        add(bottom, BorderLayout.SOUTH);
    }

    /** Replaces the list; also remembers who "me" is for the "you" tag. */
    void setUsers(List<String> users, String me) {
        this.me = me;
        usersModel.clear();
        users.forEach(usersModel::addElement);
        onlineChip.setText(String.valueOf(users.size()));
    }

    List<String> users() {
        List<String> copy = new ArrayList<>();
        for (int i = 0; i < usersModel.size(); i++) copy.add(usersModel.get(i));
        return copy;
    }

    String selectedUser() {
        return userList.getSelectedValue();
    }

    /** One row of the list, painted by hand so it matches the rest of the app. */
    private class UserCell extends JComponent implements ListCellRenderer<String> {
        private String name = "";
        private boolean selected;

        UserCell() {
            setOpaque(false);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends String> list, String value,
                                                      int index, boolean isSelected, boolean cellHasFocus) {
            this.name = value;
            this.selected = isSelected;
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Ui.aa(g2);
            int w = getWidth(), h = getHeight();
            if (selected) {
                g2.setColor(Ui.alpha(Theme.ACCENT, 56));
                g2.fillRoundRect(4, 4, w - 8, h - 8, 12, 12);
            }
            int size = 30;
            Color c = Theme.nameColor(name);
            g2.setColor(Ui.alpha(c, 46));
            g2.fillRoundRect(14, (h - size) / 2, size, size, 10, 10);
            g2.setColor(c);
            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
            String ini = Theme.initials(name);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(ini, 14 + (size - fm.stringWidth(ini)) / 2f,
                    (h - fm.getHeight()) / 2f + fm.getAscent());

            g2.setColor(Theme.ONLINE);
            g2.fillOval(14 + size - 8, (h - size) / 2 + size - 8, 7, 7);

            g2.setFont(Theme.BODY_BOLD);
            g2.setColor(selected ? Color.WHITE : Theme.TEXT);
            String label = name == null ? "" : name;
            boolean mine = label.equals(me);
            int max = w - 60 - (mine ? 34 : 0);
            FontMetrics fm2 = g2.getFontMetrics();
            if (fm2.stringWidth(label) > max && max > 10) {
                while (label.length() > 1 && fm2.stringWidth(label + "...") > max) {
                    label = label.substring(0, label.length() - 1);
                }
                label = label + "...";
            }
            g2.drawString(label, 54, (h - fm2.getHeight()) / 2f + fm2.getAscent());
            if (mine) {
                g2.setFont(Theme.TINY);
                g2.setColor(Theme.FAINT);
                g2.drawString("you", w - 34,
                        (h - g2.getFontMetrics().getHeight()) / 2f + g2.getFontMetrics().getAscent());
            }
            g2.dispose();
        }
    }
}
