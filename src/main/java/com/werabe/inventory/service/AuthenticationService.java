package com.werabe.inventory.service;

import com.werabe.inventory.config.DatabaseConnection;
import com.werabe.inventory.config.DatabaseInitializer;
import com.werabe.inventory.config.SessionManager;
import com.werabe.inventory.dao.UserDAO;
import com.werabe.inventory.model.User;
import com.werabe.inventory.util.PasswordUtil;
import com.werabe.inventory.util.ValidationUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class AuthenticationService {

    private final UserDAO userDAO = new UserDAO();
    private final AuditService auditService = new AuditService();

    public User login(String username, String password) throws SQLException {
        if (ValidationUtil.isBlank(username) || ValidationUtil.isBlank(password)) {
            throw new IllegalArgumentException("Please complete all required fields.");
        }

        Optional<User> userOpt = userDAO.findByUsername(username.trim());
        if (userOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid username or password.");
        }

        User user = userOpt.get();
        if (!"Active".equalsIgnoreCase(user.getStatus())) {
            throw new IllegalStateException("This user account is currently " + user.getStatus() + ".");
        }

        if (!PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid username or password.");
        }

        Set<String> perms = userDAO.findPermissionsByUserId(user.getUserId());
        userDAO.updateLastLogin(user.getUserId());
        SessionManager.startSession(user, perms);
        auditService.log("LOGIN", "User", String.valueOf(user.getUserId()),
                user.getFullName() + " signed in with role " + user.getRoleName());
        return user;
    }

    public void logout() {
        User current = SessionManager.getCurrentUser();
        if (current != null) {
            auditService.log("LOGOUT", "User", String.valueOf(current.getUserId()),
                    current.getFullName() + " signed out.");
        }
        SessionManager.clearSession();
    }

    public List<User> getAllUsers() throws SQLException {
        return userDAO.findAll();
    }

    public void createUser(User user, String rawPassword, String roleName) throws SQLException {
        if (ValidationUtil.isBlank(user.getUsername()) || ValidationUtil.isBlank(user.getFullName())
                || ValidationUtil.isBlank(rawPassword) || !ValidationUtil.isValidEmail(user.getEmail())) {
            throw new IllegalArgumentException("Please complete all required fields with a valid email address.");
        }
        if (userDAO.existsByUsername(user.getUsername().trim())) {
            throw new IllegalArgumentException("Username already exists. Please choose another username.");
        }
        user.setUsername(user.getUsername().trim());
        user.setPasswordHash(PasswordUtil.hashPassword(rawPassword));
        int newId = userDAO.createUser(user, roleName);
        auditService.log("CREATE_USER", "User", String.valueOf(newId),
                "Created user " + user.getUsername() + " (" + roleName + ")");
    }

    public void updateUser(User user, String roleName) throws SQLException {
        if (ValidationUtil.isBlank(user.getFullName()) || !ValidationUtil.isValidEmail(user.getEmail())) {
            throw new IllegalArgumentException("Please provide a valid full name and email address.");
        }
        userDAO.updateUser(user, roleName);
        auditService.log("UPDATE_USER", "User", String.valueOf(user.getUserId()),
                "Updated user " + user.getUsername() + " role/status");
    }

    public void changePassword(int userId, String newRawPassword) throws SQLException {
        if (ValidationUtil.isBlank(newRawPassword) || newRawPassword.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters long.");
        }
        userDAO.updatePasswordHash(userId, PasswordUtil.hashPassword(newRawPassword));
        auditService.log("PASSWORD_CHANGE", "User", String.valueOf(userId), "Updated account password.");
    }

    /**
     * Returns true only when the database is reachable and contains zero ADMIN accounts.
     */
    public boolean isAdminSetupRequired() throws SQLException {
        return userDAO.countAdministrators() == 0;
    }

    /**
     * One-time initial administrator setup. Atomically verifies that no ADMIN account
     * exists before creating one with a BCrypt password hash.
     */
    public boolean setupInitialAdmin(String username, String fullName, String email, String rawPassword) throws SQLException {
        if (ValidationUtil.isBlank(username) || ValidationUtil.isBlank(fullName) || !ValidationUtil.isValidEmail(email)) {
            throw new IllegalArgumentException("Please enter a valid username, full name, and email address.");
        }
        if (ValidationUtil.isBlank(rawPassword) || rawPassword.length() < 8) {
            throw new IllegalArgumentException("Administrator password must be at least 8 characters long.");
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            boolean created = DatabaseInitializer.ensureInitialAdminIfNoneExists(conn, username, fullName, email, rawPassword);
            if (created) {
                auditService.log("INIT_ADMIN", "User", username.trim(),
                        "Created initial administrator account during first-run setup.");
            }
            return created;
        }
    }
}
