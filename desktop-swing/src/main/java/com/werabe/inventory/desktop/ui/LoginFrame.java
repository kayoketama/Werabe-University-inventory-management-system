package com.werabe.inventory.desktop.ui;

import com.werabe.inventory.desktop.service.ServiceRegistry;
import com.werabe.inventory.desktop.util.SwingWorkerHelper;
import com.werabe.inventory.desktop.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;

/**
 * Institutional authentication frame connecting to /api/auth/login
 * and establishing an in-memory JWT Bearer session.
 */
public class LoginFrame extends JFrame {

    private final ServiceRegistry services;
    private final JTextField usernameField = UiTheme.textField(24);
    private final JPasswordField passwordField = UiTheme.passwordField(24);
    private final JButton loginButton = UiTheme.primaryButton("Sign In");
    private final JLabel errorLabel = new JLabel(" ");

    public LoginFrame(ServiceRegistry services) {
        this.services = services;
        setTitle("WERABE UNIVERSITY — Inventory Management System (Sign In)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(500, 560);
        setMinimumSize(new Dimension(460, 520));
        setLocationRelativeTo(null);
        setResizable(false);

        ImageIcon windowIcon = UiTheme.loadUniversityLogo(64, 64);
        if (windowIcon != null) {
            setIconImage(windowIcon.getImage());
        }

        initLayout();
    }

    private void initLayout() {
        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(UiTheme.BG_CANVAS);
        root.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JPanel card = new JPanel();
        card.setBackground(Color.WHITE);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(4, 0, 0, 0, UiTheme.NAVY),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(UiTheme.BORDER, 1),
                        BorderFactory.createEmptyBorder(24, 28, 24, 28)
                )
        ));
        card.setPreferredSize(new Dimension(420, 465));

        ImageIcon logo = UiTheme.loadUniversityLogo(72, 72);
        if (logo != null) {
            JLabel logoLabel = new JLabel(logo, SwingConstants.CENTER);
            logoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            card.add(logoLabel);
            card.add(Box.createVerticalStrut(10));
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

        card.add(Box.createVerticalStrut(6));
        JLabel apiLabel = new JLabel("API: " + services.getConfig().getApiBaseUrl());
        apiLabel.setFont(UiTheme.FONT_SMALL);
        apiLabel.setForeground(UiTheme.TEXT_MUTED);
        apiLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(apiLabel);

        card.add(Box.createVerticalStrut(20));

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setAlignmentX(Component.CENTER_ALIGNMENT);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(4, 0, 4, 0);

        JLabel userLbl = new JLabel("Username");
        userLbl.setFont(UiTheme.FONT_BODY_BOLD);
        gbc.gridy = 0;
        form.add(userLbl, gbc);

        gbc.gridy = 1;
        form.add(usernameField, gbc);

        JLabel pwdLbl = new JLabel("Password");
        pwdLbl.setFont(UiTheme.FONT_BODY_BOLD);
        gbc.gridy = 2;
        gbc.insets = new Insets(10, 0, 4, 0);
        form.add(pwdLbl, gbc);

        gbc.gridy = 3;
        gbc.insets = new Insets(4, 0, 4, 0);
        form.add(passwordField, gbc);

        card.add(form);
        card.add(Box.createVerticalStrut(10));

        errorLabel.setFont(UiTheme.FONT_SMALL);
        errorLabel.setForeground(UiTheme.DANGER);
        errorLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(errorLabel);

        card.add(Box.createVerticalStrut(10));
        loginButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        loginButton.addActionListener(e -> performLogin());
        card.add(loginButton);

        card.add(Box.createVerticalStrut(14));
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

    private void performLogin() {
        String username = usernameField.getText().trim();
        char[] pwdChars = passwordField.getPassword();
        String password = new String(pwdChars);

        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Please enter both username and password.");
            Arrays.fill(pwdChars, '\0');
            return;
        }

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
