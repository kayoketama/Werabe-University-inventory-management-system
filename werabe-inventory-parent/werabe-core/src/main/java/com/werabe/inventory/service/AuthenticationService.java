package com.werabe.inventory.service;

import com.werabe.inventory.dao.UserDAO;
import com.werabe.inventory.model.User;
import com.werabe.inventory.util.PasswordUtil;
import com.werabe.inventory.util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class AuthenticationService {

    private final UserDAO userDAO;
    private final AuditService auditService;
    private final ActorProvider actorProvider;

    public AuthenticationService() {
        this(new UserDAO(), new AuditService(), ActorProvider.NO_ACTOR);
    }

    public AuthenticationService(UserDAO userDAO,
                                  AuditService auditService,
                                  ActorProvider actorProvider) {
        this.userDAO = userDAO;
        this.auditService = auditService;
        this.actorProvider = actorProvider;
    }

    /**
     * Authenticates without mutating any desktop session state.
     * Session lifecycle is handled by the calling adapter.
     */
    public AuthenticationResult authenticate(String username, String password) throws SQLException {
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
        auditService.log("LOGIN", "User", String.valueOf(user.getUserId()),
                user.getFullName() + " signed in with role " + user.getRoleName());
        return new AuthenticationResult(user, perms);
    }

    /**
     * Compatibility method for callers that previously used login().
     * It now performs authentication only.
     */
    public User login(String username, String password) throws SQLException {
        return authenticate(username, password).user();
    }

    /**
     * Records logout for the current actor. Session clearing is handled by
     * the calling adapter.
     */
    public void logout() {
        Integer userId = actorProvider.getCurrentUserId();
        if (userId != null) {
            auditService.log("LOGOUT", "User", String.valueOf(userId),
                    actorProvider.getCurrentUserDisplayName() + " signed out.");
        }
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

    public record AuthenticationResult(User user, Set<String> permissions) {}
}
