package gui;

import client.ChatClient;
import client.MessageListener;
import util.ChatLogger;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Main chat window shown after successful login.
 * OOP concepts : Inheritance (extends JFrame), Interface (MessageListener)
 */
public class ChatWindow extends JFrame implements MessageListener {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int THUMB_W = 260;
    private static final int THUMB_H = 195;

    private final ChatClient   client;
    private final String       myUsername;
    private       String       selectedUser = null;
    private final List<String> pendingHistory = new ArrayList<>();
    private final ChatLogger   chatLogger;

    private final DefaultListModel<String> userListModel = new DefaultListModel<>();
    private final JList<String>            userList;
    private final JPanel                   chatPanel2;
    private final JScrollPane              chatScroll;
    private final JTextField               inputField;
    private final JButton                  sendBtn;
    private final JButton                  photoBtn;
    private final JLabel                   chatWithLabel;
    private final JLabel                   statusBar;

    public ChatWindow(ChatClient client, String myUsername) {
        super("ChatApp - " + myUsername);
        this.client     = client;
        this.myUsername = myUsername;
        this.chatLogger = new ChatLogger();
        client.setListener(this);

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(820, 580);
        setMinimumSize(new Dimension(640, 440));
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                int c = JOptionPane.showConfirmDialog(ChatWindow.this,
                        "Are you sure you want to exit?", "Confirm Exit", JOptionPane.YES_NO_OPTION);
                if (c == JOptionPane.YES_OPTION) { client.disconnect(); System.exit(0); }
            }
        });

        setLayout(new BorderLayout(5, 5));

        // ── Header ──────────────────────────────────────────────────────────
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(22, 55, 130));
        header.setBorder(new EmptyBorder(9, 14, 9, 14));
        JLabel titleLbl = new JLabel("ChatApp", SwingConstants.LEFT);
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 19));
        titleLbl.setForeground(Color.WHITE);
        JLabel userLbl = new JLabel("Logged in as:  " + myUsername, SwingConstants.RIGHT);
        userLbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
        userLbl.setForeground(new Color(195, 215, 255));
        header.add(titleLbl, BorderLayout.WEST);
        header.add(userLbl,  BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // ── Left – user list ─────────────────────────────────────────────────
        userList = new JList<>(userListModel);
        userList.setFont(new Font("SansSerif", Font.PLAIN, 13));
        userList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        userList.setFixedCellHeight(32);
        userList.setCellRenderer(new UserCellRenderer());
        JScrollPane userScroll = new JScrollPane(userList);
        userScroll.setPreferredSize(new Dimension(165, 0));
        TitledBorder tb = BorderFactory.createTitledBorder(" All Users ");
        tb.setTitleFont(new Font("SansSerif", Font.BOLD, 12));
        userScroll.setBorder(tb);
        add(userScroll, BorderLayout.WEST);

        // ── Centre – chat panel ──────────────────────────────────────────────
        JPanel chatOuter = new JPanel(new BorderLayout(4, 4));
        chatOuter.setBorder(new EmptyBorder(6, 4, 6, 8));

        chatWithLabel = new JLabel("  Select a user to start chatting", SwingConstants.LEFT);
        chatWithLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        chatWithLabel.setForeground(new Color(22, 55, 130));
        chatWithLabel.setBorder(new EmptyBorder(3, 4, 5, 0));
        chatOuter.add(chatWithLabel, BorderLayout.NORTH);

        chatPanel2 = new JPanel();
        chatPanel2.setLayout(new BoxLayout(chatPanel2, BoxLayout.Y_AXIS));
        chatPanel2.setBackground(new Color(250, 250, 255));
        chatPanel2.setBorder(new EmptyBorder(6, 6, 6, 6));

        chatScroll = new JScrollPane(chatPanel2,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        chatOuter.add(chatScroll, BorderLayout.CENTER);

        // ── Input row ────────────────────────────────────────────────────────
        JPanel inputRow = new JPanel(new BorderLayout(6, 0));

        inputField = new JTextField();
        inputField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        inputField.setEnabled(false);
        inputField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(150, 150, 190)),
                new EmptyBorder(5, 7, 5, 7)));

        sendBtn  = makeActionButton("Send",     new Color(20,  80, 190));
        photoBtn = makeActionButton("📷 Photo", new Color( 0, 120, 120));
        sendBtn.setPreferredSize(new Dimension(85, 36));
        photoBtn.setPreferredSize(new Dimension(105, 36));
        sendBtn.setEnabled(false);
        photoBtn.setEnabled(false);

        JPanel rightBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        rightBtns.setOpaque(false);
        rightBtns.add(photoBtn);
        rightBtns.add(sendBtn);

        inputRow.add(inputField, BorderLayout.CENTER);
        inputRow.add(rightBtns,  BorderLayout.EAST);
        chatOuter.add(inputRow,  BorderLayout.SOUTH);
        add(chatOuter, BorderLayout.CENTER);

        // ── Status bar ───────────────────────────────────────────────────────
        statusBar = new JLabel("  Ready", SwingConstants.LEFT);
        statusBar.setFont(new Font("SansSerif", Font.ITALIC, 11));
        statusBar.setForeground(Color.GRAY);
        statusBar.setBorder(new EmptyBorder(2, 8, 2, 8));
        add(statusBar, BorderLayout.SOUTH);

        // ── Events ───────────────────────────────────────────────────────────
        sendBtn.addActionListener(e -> sendMessage());
        inputField.addActionListener(e -> sendMessage());
        photoBtn.addActionListener(e -> sendPhoto());
        userList.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) onUserSelected(); });

        setVisible(true);
        client.requestUsers();
    }

    // ── Button factory ───────────────────────────────────────────────────────

    /**
     * Builds a button that renders its solid background colour on every
     * platform. Uses a custom paintComponent so the Windows/GTK L&Fs cannot
     * override the colour, plus BasicButtonUI so text/icon still renders.
     */
    private JButton makeActionButton(String label, Color bg) {
        JButton btn = new JButton(label) {
            @Override protected void paintComponent(Graphics g) {
                Color fill;
                if (!isEnabled())              fill = new Color(160, 160, 160);
                else if (getModel().isPressed()) fill = bg.darker();
                else if (getModel().isRollover()) fill = bg.brighter();
                else                             fill = bg;

                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
                super.paintComponent(g);
            }
            @Override protected void paintBorder(Graphics g) {}
        };
        btn.setUI(new BasicButtonUI());
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    // ── User selection ───────────────────────────────────────────────────────

    private void onUserSelected() {
        String picked = userList.getSelectedValue();
        if (picked == null || picked.equals(myUsername)) return;
        selectedUser = picked;
        chatWithLabel.setText("  Chat with: " + selectedUser);
        chatPanel2.removeAll();
        chatPanel2.revalidate();
        chatPanel2.repaint();
        inputField.setEnabled(true);
        sendBtn.setEnabled(true);
        photoBtn.setEnabled(true);
        inputField.requestFocus();
        setStatus("Loading history with " + selectedUser + "...");
        client.requestHistory(selectedUser);
    }

    private void sendMessage() {
        if (selectedUser == null) {
            JOptionPane.showMessageDialog(this, "Select a user from the list first.",
                    "No Recipient", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String text = inputField.getText().trim();
        if (text.isEmpty()) return;
        client.sendMessage(selectedUser, text);
        chatLogger.logMessage(myUsername, selectedUser, text);
        inputField.setText("");
        inputField.requestFocus();
    }

    // ── Photo sending ────────────────────────────────────────────────────────

    private void sendPhoto() {
        if (selectedUser == null) {
            JOptionPane.showMessageDialog(this, "Select a user from the list first.",
                    "No Recipient", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose a photo to send");
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.addChoosableFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "Image files (JPG, PNG, GIF, BMP)", "jpg", "jpeg", "png", "gif", "bmp"));

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File imageFile = chooser.getSelectedFile();
        BufferedImage img;
        try { img = ImageIO.read(imageFile); }
        catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not read image: " + ex.getMessage(),
                    "Image Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (img == null) {
            JOptionPane.showMessageDialog(this, "Unsupported or corrupted image file.",
                    "Image Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (!showPreviewDialog(imageFile.getName(), img)) return;

        appendImage("You", img, imageFile.getName());
        client.sendImage(selectedUser, imageFile);
        setStatus("Photo sent to " + selectedUser);
    }

    private boolean showPreviewDialog(String fileName, BufferedImage img) {
        JDialog dlg = new JDialog(this, "Preview – " + fileName, true);
        dlg.setLayout(new BorderLayout(8, 8));
        dlg.getRootPane().setBorder(new EmptyBorder(12, 12, 12, 12));

        JLabel imgLbl = new JLabel(scaledIcon(img, 400, 300), SwingConstants.CENTER);
        dlg.add(imgLbl, BorderLayout.CENTER);

        JLabel info = new JLabel("Send \"" + fileName + "\" to " + selectedUser + "?",
                SwingConstants.CENTER);
        info.setFont(new Font("SansSerif", Font.PLAIN, 12));
        dlg.add(info, BorderLayout.NORTH);

        final boolean[] confirmed = {false};
        JButton sendIt = makeActionButton("Send",   new Color(20, 80, 190));
        JButton cancel = makeActionButton("Cancel", new Color(160, 50, 50));
        sendIt.setPreferredSize(new Dimension(90, 34));
        cancel.setPreferredSize(new Dimension(90, 34));
        sendIt.addActionListener(e -> { confirmed[0] = true; dlg.dispose(); });
        cancel.addActionListener(e -> dlg.dispose());

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        btns.add(sendIt); btns.add(cancel);
        dlg.add(btns, BorderLayout.SOUTH);

        dlg.pack();
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
        return confirmed[0];
    }

    private void appendImage(String sender, BufferedImage img, String fileName) {
        String time = LocalDateTime.now().format(TIME_FMT);

        JLabel header = new JLabel(String.format("[%s] %s sent a photo: %s", time, sender, fileName));
        header.setFont(new Font("Monospaced", Font.BOLD, 12));
        header.setForeground(new Color(60, 60, 120));
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.setBorder(new EmptyBorder(6, 0, 2, 0));

        JLabel imgLbl = new JLabel(scaledIcon(img, THUMB_W, THUMB_H));
        imgLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        imgLbl.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(180, 180, 210), 1),
                new EmptyBorder(3, 3, 3, 3)));
        imgLbl.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        imgLbl.setToolTipText("Click to view full size");
        imgLbl.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { showFullImage(sender, img, fileName); }
        });

        chatPanel2.add(header);
        chatPanel2.add(imgLbl);
        chatPanel2.add(Box.createVerticalStrut(4));
        chatPanel2.revalidate();
        scrollToBottom();
    }

    private void showFullImage(String sender, BufferedImage img, String fileName) {
        JDialog dlg = new JDialog(this, sender + " – " + fileName, false);
        JScrollPane sp = new JScrollPane(new JLabel(new ImageIcon(img)));
        sp.setPreferredSize(new Dimension(
                Math.min(img.getWidth() + 30, 900),
                Math.min(img.getHeight() + 30, 700)));
        dlg.add(sp);
        dlg.pack();
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private ImageIcon scaledIcon(BufferedImage src, int maxW, int maxH) {
        double scale = Math.min((double) maxW / src.getWidth(), (double) maxH / src.getHeight());
        int w = Math.max(1, (int)(src.getWidth()  * scale));
        int h = Math.max(1, (int)(src.getHeight() * scale));
        return new ImageIcon(src.getScaledInstance(w, h, Image.SCALE_SMOOTH));
    }

    private void appendTextMessage(String sender, String content) {
        String time = LocalDateTime.now().format(TIME_FMT);
        JLabel lbl = new JLabel(String.format("[%s] %s: %s", time, sender, content));
        lbl.setFont(new Font("Monospaced", Font.PLAIN, 13));
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        lbl.setBorder(new EmptyBorder(2, 0, 2, 0));
        chatPanel2.add(lbl);
        chatPanel2.revalidate();
        scrollToBottom();
    }

    private void scrollToBottom() {
        SwingUtilities.invokeLater(() -> {
            JScrollBar sb = chatScroll.getVerticalScrollBar();
            sb.setValue(sb.getMaximum());
        });
    }

    // ── MessageListener ──────────────────────────────────────────────────────

    @Override public void onMessageReceived(String sender, String content, String time) {
        SwingUtilities.invokeLater(() -> {
            if (sender.equals(selectedUser)) {
                appendTextMessage(sender, content);
                chatLogger.logMessage(sender, myUsername, content);
            } else {
                setStatus("New message from " + sender + "!");
            }
        });
    }

    @Override public void onMessageSent(String receiver, String content) {
        SwingUtilities.invokeLater(() -> {
            if (receiver.equals(selectedUser)) appendTextMessage("You", content);
        });
    }

    @Override public void onImageReceived(String sender, BufferedImage img, String fileName) {
        SwingUtilities.invokeLater(() -> {
            if (sender.equals(selectedUser) || sender.equals("You")) {
                appendImage(sender, img, fileName);
            } else {
                setStatus("📷 Photo received from " + sender + "!");
            }
        });
    }

    @Override public void onUsersUpdated(String[] users) {
        SwingUtilities.invokeLater(() -> {
            userListModel.clear();
            for (String u : users) userListModel.addElement(u);
            setStatus("Users loaded (" + users.length + " registered).");
        });
    }

    @Override public void onHistoryLine(String sender, String content, String time) {
        pendingHistory.add(String.format("[%s] %s: %s",
                time, sender.equals(myUsername) ? "You" : sender, content));
    }

    @Override public void onHistoryEnd() {
        SwingUtilities.invokeLater(() -> {
            chatPanel2.removeAll();
            if (pendingHistory.isEmpty()) {
                addSeparatorLabel("No previous messages. Start chatting!");
            } else {
                addSeparatorLabel("── Chat History ──");
                for (String line : pendingHistory) {
                    JLabel lbl = new JLabel(line);
                    lbl.setFont(new Font("Monospaced", Font.PLAIN, 12));
                    lbl.setForeground(Color.GRAY);
                    lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
                    chatPanel2.add(lbl);
                }
                addSeparatorLabel("── Live Chat ──");
            }
            pendingHistory.clear();
            chatPanel2.revalidate();
            chatPanel2.repaint();
            scrollToBottom();
            setStatus("Chatting with " + selectedUser);
        });
    }

    private void addSeparatorLabel(String text) {
        JLabel lbl = new JLabel(text, SwingConstants.CENTER);
        lbl.setFont(new Font("SansSerif", Font.ITALIC, 11));
        lbl.setForeground(new Color(150, 150, 160));
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        lbl.setBorder(new EmptyBorder(4, 0, 4, 0));
        chatPanel2.add(lbl);
    }

    @Override public void onConnectionError(String errorMsg) {
        SwingUtilities.invokeLater(() ->
                JOptionPane.showMessageDialog(ChatWindow.this,
                        "Connection error: " + errorMsg, "Network Error", JOptionPane.ERROR_MESSAGE));
    }

    @Override public void onLoginSuccess(String u)  {}
    @Override public void onLoginFail(String r)     {}
    @Override public void onRegisterSuccess()       {}
    @Override public void onRegisterFail(String r)  {}

    private void setStatus(String text) { statusBar.setText("  " + text); }

    // ── Cell renderer ────────────────────────────────────────────────────────

    private class UserCellRenderer extends DefaultListCellRenderer {
        @Override public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean isSelected, boolean cellHasFocus) {
            JLabel lbl = (JLabel) super.getListCellRendererComponent(
                    list, value, index, isSelected, cellHasFocus);
            String uname = (String) value;
            if (uname.equals(myUsername)) {
                lbl.setText("[You] " + uname);
                lbl.setFont(lbl.getFont().deriveFont(Font.BOLD | Font.ITALIC));
                if (!isSelected) lbl.setForeground(new Color(22, 55, 130));
            } else {
                lbl.setText("  " + uname);
                lbl.setFont(lbl.getFont().deriveFont(Font.PLAIN));
            }
            return lbl;
        }
    }
}