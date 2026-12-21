package com.securechat.client;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * The top bar of the main window: the app mark, the room name and its
 * subtitle, the "Add member" button (group rooms only) and the signed-in
 * user chip on the right.
 */
class ChatHeader extends JPanel {

    private final JLabel roomTitle = new JLabel("Public room");
    private final JLabel roomSub = new JLabel("Everyone connected");
    private final JLabel meName = new JLabel(" ");
    private final Ui.Avatar meAvatar = new Ui.Avatar("?", 28);
    private final Ui.Button addMemberBtn;

    ChatHeader(Runnable onAddMember) {
        super(new BorderLayout(16, 0));
        setBackground(Theme.SURFACE);
        setBorder(new EmptyBorder(12, 18, 12, 18));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        left.add(Ui.logoMark(34));
        JLabel app = new JLabel("SecureChat");
        app.setFont(Theme.H2);
        app.setForeground(Theme.TEXT);
        left.add(app);
        add(left, BorderLayout.WEST);

        JPanel room = new JPanel();
        room.setLayout(new BoxLayout(room, BoxLayout.Y_AXIS));
        room.setOpaque(false);
        roomTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        roomTitle.setForeground(Theme.TEXT);
        roomSub.setFont(Theme.SMALL);
        roomSub.setForeground(Theme.MUTED);
        roomTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        roomSub.setAlignmentX(Component.LEFT_ALIGNMENT);
        room.add(roomTitle);
        room.add(Box.createVerticalStrut(2));
        room.add(roomSub);

        addMemberBtn = new Ui.Button("Add member", Theme.SURFACE_3, Theme.BORDER,
                Theme.TEXT, Color.WHITE, 12).withIcon(Icons::plus, 13);
        addMemberBtn.setBorder(new EmptyBorder(7, 12, 7, 14));
        addMemberBtn.setVisible(false);
        addMemberBtn.setToolTipText("Add an online user to this group");
        addMemberBtn.addActionListener(e -> onAddMember.run());

        JPanel roomWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        roomWrap.setOpaque(false);
        roomWrap.setBorder(new EmptyBorder(0, 14, 0, 0));
        roomWrap.add(room);
        roomWrap.add(addMemberBtn);
        add(roomWrap, BorderLayout.CENTER);

        JPanel me = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        me.setOpaque(false);
        meName.setFont(Theme.BODY_BOLD);
        meName.setForeground(Theme.TEXT);
        me.add(meName);
        me.add(meAvatar);
        add(me, BorderLayout.EAST);
    }

    void setRoom(String title, String sub) {
        roomTitle.setText(title);
        roomSub.setText(sub);
    }

    void setUser(String name) {
        meName.setText(name);
        meAvatar.setName(name);
    }

    void showAddMember(boolean visible) {
        addMemberBtn.setVisible(visible);
    }
}
