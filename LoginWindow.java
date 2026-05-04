package gui;

import client.ChatClient;
import client.MessageListener;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;

/**
 * Login & Registration window - first screen the user sees.
 * OOP concepts : Inheritance (extends JFrame), Interface (MessageListener)
 */
public class LoginWindow extends JFrame implements MessageListener {

    private final JTextField     usernameField;
    private final JPasswordField passwordField;
    private final JButton        loginBtn;
    private final JButton        registerBtn;
    private final JLabel         statusLabel;
    private final ChatClient     client;

    public LoginWindow() {
        super("ChatApp - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(420, 310);
        setLocationRelativeTo(null);
        setResizable(false);

        client = new ChatClient();
        client.setListener(this);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(25, 35, 20, 35));
        mainPanel.setBackground(new Color(240, 244, 255));

        JLabel titleLabel = new JLabel("ChatApp", SwingConstants.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 28));
        titleLabel.setForeground(new Color(50, 80, 170));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(new Color(240, 244, 255));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(7, 6, 7, 6);
        gbc.fill   = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        JLabel uLbl = new JLabel("Username:");
        uLbl.setFont(new Font("SansSerif", Font.PLAIN, 14));
        formPanel.add(uLbl, gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        usernameField = new JTextField(18);
        usernameField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        formPanel.add(usernameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        JLabel pLbl = new JLabel("Password:");
        pLbl.setFont(new Font("SansSerif", Font.PLAIN, 14));
        formPanel.add(pLbl, gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        passwordField = new JPasswordField(18);
        passwordField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        formPanel.add(passwordField, gbc);

        mainPanel.add(formPanel, BorderLayout.CENTER);

        JPanel southPanel = new JPanel(new BorderLayout(5, 8));
        southPanel.setBackground(new Color(240, 244, 255));

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        btnPanel.setBackground(new Color(240, 244, 255));
        loginBtn    = makeButton("Login",    new Color(25, 75, 160));
        registerBtn = makeButton("Register", new Color(20, 130, 50));
        btnPanel.add(loginBtn);
        btnPanel.add(registerBtn);

        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setFont(new Font("SansSerif", Font.ITALIC, 12));
        statusLabel.setForeground(Color.RED);

        southPanel.add(btnPanel,    BorderLayout.NORTH);
        southPanel.add(statusLabel, BorderLayout.SOUTH);
        mainPanel.add(southPanel,   BorderLayout.SOUTH);

        add(mainPanel);

        loginBtn.addActionListener(e -> performLogin());
        registerBtn.addActionListener(e -> performRegister());
        passwordField.addActionListener(e -> performLogin());

        if (!client.connect()) {
            setStatus("Cannot connect to server. Start ChatServer first!", Color.RED);
            loginBtn.setEnabled(false);
            registerBtn.setEnabled(false);
        }

        setVisible(true);
    }

    private void performLogin() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();
        if (username.isEmpty() || password.isEmpty()) {
            setStatus("Please enter username and password.", Color.ORANGE); return;
        }
        setStatus("Logging in...", Color.GRAY);
        setBusy(true);
        client.login(username, password);
    }

    private void performRegister() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();
        if (username.isEmpty() || password.isEmpty()) {
            setStatus("Please enter username and password.", Color.ORANGE); return;
        }
        if (username.length() < 3) {
            setStatus("Username must be at least 3 characters.", Color.ORANGE); return;
        }
        if (password.length() < 4) {
            setStatus("Password must be at least 4 characters.", Color.ORANGE); return;
        }
        setStatus("Registering...", Color.GRAY);
        setBusy(true);
        client.register(username, password);
    }

    @Override
    public void onLoginSuccess(String username) {
        SwingUtilities.invokeLater(() -> {
            setStatus("Welcome, " + username + "!", new Color(0, 140, 0));
            new ChatWindow(client, username);
            dispose();
        });
    }

    @Override public void onLoginFail(String reason) {
        SwingUtilities.invokeLater(() -> { setStatus("Login failed: " + reason, Color.RED); setBusy(false); });
    }
    @Override public void onRegisterSuccess() {
        SwingUtilities.invokeLater(() -> { setStatus("Registered! Now click Login.", new Color(0, 140, 0)); setBusy(false); });
    }
    @Override public void onRegisterFail(String reason) {
        SwingUtilities.invokeLater(() -> { setStatus("Registration failed: " + reason, Color.RED); setBusy(false); });
    }
    @Override public void onMessageReceived(String s, String c, String t) {}
    @Override public void onMessageSent(String r, String c) {}
    @Override public void onUsersUpdated(String[] u) {}
    @Override public void onHistoryLine(String s, String c, String t) {}
    @Override public void onHistoryEnd() {}
    @Override public void onImageReceived(String sender, BufferedImage image, String fileName) {}
    @Override public void onConnectionError(String errorMsg) {
        SwingUtilities.invokeLater(() -> { setStatus(errorMsg, Color.RED); setBusy(false); });
    }

    private void setStatus(String text, Color color) { statusLabel.setText(text); statusLabel.setForeground(color); }
    private void setBusy(boolean busy) { loginBtn.setEnabled(!busy); registerBtn.setEnabled(!busy); }

    /**
     * Creates a button that actually shows its background colour on every
     * platform, including Windows with the native (non-Metal) Look & Feel.
     *
     * Root cause: Windows/GTK L&Fs ignore setBackground() on JButton.
     * Fix: swap the button's UI delegate to BasicButtonUI, then paint the
     * filled background ourselves via a custom painter so we keep full
     * control of colours, hover tint, and pressed state.
     */
    private JButton makeButton(String label, Color bg) {
        JButton btn = new JButton(label) {
            @Override
            protected void paintComponent(Graphics g) {
                // Determine shade based on model state
                Color fill;
                if (!isEnabled()) {
                    fill = bg.darker().darker();
                } else if (getModel().isPressed()) {
                    fill = bg.darker();
                } else if (getModel().isRollover()) {
                    fill = bg.brighter();
                } else {
                    fill = bg;
                }

                // Rounded-rectangle fill
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();

                // Let BasicButtonUI paint the text/icon on top
                super.paintComponent(g);
            }

            @Override
            protected void paintBorder(Graphics g) {
                // No border — our rounded rect is the whole button
            }
        };

        // Use BasicButtonUI so the L&F doesn't interfere with our custom paint
        btn.setUI(new BasicButtonUI());

        btn.setContentAreaFilled(false);  // we do our own fill
        btn.setOpaque(false);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("SansSerif", Font.BOLD, 14));
        btn.setFocusPainted(false);
        btn.setPreferredSize(new Dimension(120, 38));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    public static void main(String[] args) {
        // Do NOT set the system L&F — it fights with custom button colours.
        // Using cross-platform (Metal/Nimbus) L&F guarantees our colours show.
        try { UIManager.setLookAndFeel(new javax.swing.plaf.nimbus.NimbusLookAndFeel()); }
        catch (Exception e) {
            // Fall back to Metal if Nimbus unavailable — still respects colours
            try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); }
            catch (Exception ignored) {}
        }
        SwingUtilities.invokeLater(LoginWindow::new);
    }
}