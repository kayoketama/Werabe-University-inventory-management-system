package com.werabe.inventory.desktop.ui;

import com.werabe.inventory.desktop.api.ApiClient.HealthStatus;
import com.werabe.inventory.desktop.config.AppConfig;
import com.werabe.inventory.desktop.service.ServiceRegistry;
import com.werabe.inventory.desktop.util.SwingWorkerHelper;
import com.werabe.inventory.desktop.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Institutional authentication frame connecting to /api/auth/login
 * and establishing an in-memory JWT Bearer session.
 * Includes a local/production server URL selector and live health tester.
 */
public class LoginFrame extends JFrame {

    private final ServiceRegistry services;
    private final JComboBox<String> serverUrlCombo = new JComboBox<>();
    private final JButton testConnBtn = UiTheme.secondaryButton("Test");
    private final JLabel connectionStatusLabel = new JLabel(" ");
    private final JTextField usernameField = UiTheme.textField(24);
    private final JPasswordField passwordField = UiTheme.passwordField(24);
    private final JButton loginButton = UiTheme.primaryButton("Sign In");
    private final JLabel errorLabel = new JLabel(" ");

    public LoginFrame(ServiceRegistry services) {
        this.services = services;
        setTitle("WERABE UNIVERSITY — Inventory Management System (Sign In)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(520, 640);
        setMinimumSize(new Dimension(480, 590));
        setLocationRelativeTo(null);
        setResizable(false);

        ImageIcon windowIcon = UiTheme.loadUniversityLogo(64, 64);
        if (windowIcon != null) {
            setIconImage(windowIcon.getImage());
        }

        initServerUrlOptions();
        initLayout();
        SwingUtilities.invokeLater(this::checkServerHealth);
    }

    private void initServerUrlOptions() {
        String current = services.getApiClient().getBaseUrl();
        Set<String> urls = new LinkedHashSet<>();
        if (current != null && !current.isBlank()) {
            urls.add(current);
        }
        urls.add(AppConfig.LOCAL_API_BASE_URL);
        urls.add(AppConfig.ALT_LOCAL_API_BASE_URL);
        urls.add(AppConfig.DEFAULT_API_BASE_URL);

        for (String url : urls) {
            serverUrlCombo.addItem(url);
        }
        serverUrlCombo.setEditable(true);
        serverUrlCombo.setSelectedItem(current);
        UiTheme.styleComboBox(serverUrlCombo);
        serverUrlCombo.addActionListener(e -> {
            if ("comboBoxChanged".equals(e.getActionCommand())) {
                Object selected = serverUrlCombo.getSelectedItem();
                if (selected != null && !selected.toString().isBlank()) {
                    checkServerHealth();
                }
            }
        });
    }

    private void initLayout() {
        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(UiTheme.BG_CANVAS);
        root.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel card = new JPanel();
        card.setBackground(Color.WHITE);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(4, 0, 0, 0, UiTheme.NAVY),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(UiTheme.BORDER, 1),
                        BorderFactory.createEmptyBorder(22, 26, 22, 26)
                )
        ));
        card.setPreferredSize(new Dimension(448, 548));

        ImageIcon logo = UiTheme.loadUniversityLogo(68, 68);
        if (logo != null) {
            JLabel logoLabel = new JLabel(logo, SwingConstants.CENTER);
            logoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            card.add(logoLabel);
            card.add(Box.createVerticalStrut(8));
        }

        JLabel uniLabel = new JLabel("WERABE UNIVERSITY");
        uniLabel.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 20));
        uniLabel.setForeground(UiTheme.NAVY);
        uniLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(uniLabel);

        JLabel sysLabel = new JLabel("Inventory Management System");
        sysLabel.setFont(UiTheme.FONT_SUBTITLE);
        sysLabel.setForeground(UiTheme.OCHRE);
        sysLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(sysLabel);

        card.add(Box.createVerticalStrut(14));

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setAlignmentX(Component.CENTER_ALIGNMENT);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(3, 0, 3, 0);

        JLabel serverLbl = new JLabel("API Server (Local PC or Cloud)");
        serverLbl.setFont(UiTheme.FONT_BODY_BOLD);
        gbc.gridy = 0;
        form.add(serverLbl, gbc);

        JPanel serverRow = new JPanel(new BorderLayout(8, 0));
        serverRow.setOpaque(false);
        serverRow.add(serverUrlCombo, BorderLayout.CENTER);
        testConnBtn.setPreferredSize(new Dimension(74, 34));
        testConnBtn.addActionListener(e -> checkServerHealth());
        serverRow.add(testConnBtn, BorderLayout.EAST);
        gbc.gridy = 1;
        form.add(serverRow, gbc);

        connectionStatusLabel.setFont(UiTheme.FONT_SMALL);
        connectionStatusLabel.setForeground(UiTheme.TEXT_MUTED);
        gbc.gridy = 2;
        gbc.insets = new Insets(2, 0, 8, 0);
        form.add(connectionStatusLabel, gbc);

        JLabel userLbl = new JLabel("Username");
        userLbl.setFont(UiTheme.FONT_BODY_BOLD);
        gbc.gridy = 3;
        gbc.insets = new Insets(4, 0, 3, 0);
        form.add(userLbl, gbc);

        gbc.gridy = 4;
        form.add(usernameField, gbc);

        JLabel pwdLbl = new JLabel("Password");
        pwdLbl.setFont(UiTheme.FONT_BODY_BOLD);
        gbc.gridy = 5;
        gbc.insets = new Insets(8, 0, 3, 0);
        form.add(pwdLbl, gbc);

        gbc.gridy = 6;
        gbc.insets = new Insets(3, 0, 3, 0);
        form.add(passwordField, gbc);

        card.add(form);
        card.add(Box.createVerticalStrut(8));

        errorLabel.setFont(UiTheme.FONT_SMALL);
        errorLabel.setForeground(UiTheme.DANGER);
        errorLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(errorLabel);

        card.add(Box.createVerticalStrut(8));
        loginButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        loginButton.addActionListener(e -> performLogin());
        card.add(loginButton);

        card.add(Box.createVerticalStrut(12));
        JLabel footer = new JLabel("Desktop Client • Connects securely via Spring Boot REST API");
        footer.setFont(UiTheme.FONT_SMALL);
        footer.setForeground(UiTheme.TEXT_MUTED);
        footer.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(footer);

        root.add(card);
        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(root, BorderLayout.CENTER);
        getRootPane().setDefaultButton(loginButton);
    }

    private String readSelectedServerUrl() {
        Object editorVal = serverUrlCombo.isEditable()
                ? serverUrlCombo.getEditor().getItem()
                : serverUrlCombo.getSelectedItem();
        String raw = editorVal != null ? editorVal.toString() : services.getApiClient().getBaseUrl();
        return AppConfig.normalizeBaseUrl(raw);
    }

    private void applySelectedServerUrl() {
        String url = readSelectedServerUrl();
        services.getApiClient().setBaseUrl(url);
        AppConfig.savePreferredBaseUrl(url);
    }

    private void checkServerHealth() {
        applySelectedServerUrl();
        testConnBtn.setEnabled(false);
        connectionStatusLabel.setForeground(UiTheme.TEXT_MUTED);
        connectionStatusLabel.setText("Checking connection to " + services.getApiClient().getBaseUrl() + "...");

        SwingWorkerHelper.execute(
                this,
                () -> services.getApiClient().checkServerHealth(),
                (HealthStatus status) -> {
                    testConnBtn.setEnabled(true);
                    if (status.apiUp() && status.dbUp()) {
                        connectionStatusLabel.setForeground(UiTheme.SUCCESS);
                    } else if (status.apiUp()) {
                        connectionStatusLabel.setForeground(UiTheme.WARNING);
                    } else {
                        connectionStatusLabel.setForeground(UiTheme.DANGER);
                    }
                    connectionStatusLabel.setText(status.summary());
                },
                err -> {
                    testConnBtn.setEnabled(true);
                    connectionStatusLabel.setForeground(UiTheme.DANGER);
                    connectionStatusLabel.setText(err);
                }
        );
    }

    private void performLogin() {
        String username = usernameField.getText().trim();
        char[] pwdChars = passwordField.getPassword();
        String password = new String(pwdChars);

        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Please enter both username and password.");
            Arrays.fill(pwdChars, '\0');
            return;
        }

        applySelectedServerUrl();
        errorLabel.setText("Signing in...");
        errorLabel.setForeground(UiTheme.TEXT_MUTED);
        loginButton.setEnabled(false);

        SwingWorkerHelper.execute(
                this,
                () -> {
                    try {
                        return services.getAuthService().login(username, password);
                    } finally {
                        Arrays.fill(pwdChars, '\0');
                    }
                },
                session -> {
                    passwordField.setText("");
                    loginButton.setEnabled(true);
                    dispose();
                    MainFrame mainFrame = new MainFrame(services);
                    mainFrame.setVisible(true);
                },
                err -> {
                    passwordField.setText("");
                    loginButton.setEnabled(true);
                    errorLabel.setForeground(UiTheme.DANGER);
                    errorLabel.setText(err);
                }
        );
    }
}
