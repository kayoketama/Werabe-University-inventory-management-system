package com.werabe.inventory.api.service;

import com.werabe.inventory.api.dto.common.OperationResponse;
import com.werabe.inventory.api.dto.user.PasswordChangeRequest;
import com.werabe.inventory.api.dto.user.UserCreateRequest;
import com.werabe.inventory.api.dto.user.UserResponse;
import com.werabe.inventory.api.dto.user.UserUpdateRequest;
import com.werabe.inventory.api.exception.BusinessConflictException;
import com.werabe.inventory.api.exception.ResourceNotFoundException;
import com.werabe.inventory.api.mapper.ApiDtoMapper;
import com.werabe.inventory.api.validation.ApiInputValidator;
import com.werabe.inventory.dao.RoleDAO;
import com.werabe.inventory.dao.UserDAO;
import com.werabe.inventory.model.User;
import com.werabe.inventory.service.AuthenticationService;
import com.werabe.inventory.util.ValidationUtil;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;
import java.util.Set;

/**
 * API facade over the existing AuthenticationService and UserDAO operations.
 */
@Service
public class UserApiService {

    private static final Set<String> ALLOWED_STATUSES = Set.of("Active", "Inactive", "Locked");
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final AuthenticationService authenticationService;
    private final UserDAO userDAO;
    private final RoleDAO roleDAO;
    private final ApiReferenceValidator references;
    private final AdminAccessGuard adminAccess;

    public UserApiService(AuthenticationService authenticationService,
                          UserDAO userDAO,
                          RoleDAO roleDAO,
                          ApiReferenceValidator references,
                          AdminAccessGuard adminAccess) {
        this.authenticationService = authenticationService;
        this.userDAO = userDAO;
        this.roleDAO = roleDAO;
        this.references = references;
        this.adminAccess = adminAccess;
    }

    public List<UserResponse> getUsers() throws SQLException {
        adminAccess.requireUserAdmin();
        return ApiDtoMapper.toUserResponses(authenticationService.getAllUsers());
    }

    public UserResponse getUser(int userId) throws SQLException {
        adminAccess.requireUserAdmin();
        ApiInputValidator.requirePositiveId(userId, "userId");
        return authenticationService.getAllUsers().stream()
                .filter(user -> user.getUserId() == userId)
                .findFirst()
                .map(user -> ApiDtoMapper.toUserResponse(List.of(user)))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    public OperationResponse createUser(UserCreateRequest request) throws SQLException {
        adminAccess.requireUserAdmin();
        requireBody(request);

        String username = requireTrimmed(request.username(), "username", 60);
        String password = requirePassword(request.password());
        String fullName = requireTrimmed(request.fullName(), "fullName", 120);
        String email = requireEmail(request.email());
        String phone = requireOptionalText(request.phone(), "phone", 30);
        Integer departmentId = requireOptionalDepartment(request.departmentId());
        String status = requireStatus(request.status(), true);
        String roleName = requireRoleName(request.roleName());

        requireUsernameAvailable(username);
        requireEmailAvailable(email, null);
        requireRole(roleName);
        requireDepartment(departmentId);

        User user = new User();
        user.setUsername(username);
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPhone(phone);
        user.setDepartmentId(departmentId);
        user.setStatus(status);

        try {
            authenticationService.createUser(user, password, roleName);
        } catch (IllegalArgumentException exception) {
            if (exception.getMessage() != null && exception.getMessage().startsWith("Username already exists")) {
                throw new BusinessConflictException("Username already exists");
            }
            throw exception;
        }
        return new OperationResponse("USER_CREATED", "User created");
    }

    public OperationResponse updateUser(int userId, UserUpdateRequest request) throws SQLException {
        adminAccess.requireUserAdmin();
        ApiInputValidator.requirePositiveId(userId, "userId");
        requireBody(request);

        String fullName = requireTrimmed(request.fullName(), "fullName", 120);
        String email = requireEmail(request.email());
        String phone = requireOptionalText(request.phone(), "phone", 30);
        Integer departmentId = requireOptionalDepartment(request.departmentId());
        String status = requireStatus(request.status(), false);
        String roleName = requireRoleName(request.roleName());

        requireUser(userId);
        requireEmailAvailable(email, userId);
        requireRole(roleName);
        requireDepartment(departmentId);

        User user = new User();
        user.setUserId(userId);
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPhone(phone);
        user.setDepartmentId(departmentId);
        user.setStatus(status);

        authenticationService.updateUser(user, roleName);
        return new OperationResponse("USER_UPDATED", "User updated");
    }

    public OperationResponse changePassword(int userId, PasswordChangeRequest request) throws SQLException {
        adminAccess.requireUserAdmin();
        ApiInputValidator.requirePositiveId(userId, "userId");
        requireBody(request);

        String newPassword = requirePassword(request.newPassword(), "newPassword");
        requireUser(userId);
        authenticationService.changePassword(userId, newPassword);
        return new OperationResponse("PASSWORD_CHANGED", "Password changed");
    }

    private void requireUser(int userId) throws SQLException {
        boolean exists = authenticationService.getAllUsers().stream()
                .anyMatch(user -> user.getUserId() == userId);
        if (!exists) {
            throw new ResourceNotFoundException("User not found");
        }
    }

    private void requireUsernameAvailable(String username) throws SQLException {
        if (userDAO.existsByUsername(username)) {
            throw new BusinessConflictException("Username already exists");
        }
    }

    private void requireEmailAvailable(String email, Integer excludeUserId) throws SQLException {
        boolean exists = authenticationService.getAllUsers().stream()
                .filter(user -> excludeUserId == null || user.getUserId() != excludeUserId)
                .anyMatch(user -> email.equalsIgnoreCase(user.getEmail()));
        if (exists) {
            throw new BusinessConflictException("Email already exists");
        }
    }

    private void requireRole(String roleName) throws SQLException {
        if (roleDAO.findByName(roleName).isEmpty()) {
            throw new ResourceNotFoundException("Role not found");
        }
    }

    private void requireDepartment(Integer departmentId) throws SQLException {
        if (departmentId != null) {
            references.requireDepartment(departmentId);
        }
    }

    private static String requirePassword(String value) {
        return requirePassword(value, "password");
    }

    private static String requirePassword(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        if (value.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(fieldName + " must be at least 8 characters");
        }
        return value;
    }

    private static String requireTrimmed(String value, String fieldName, int maxLength) {
        String text = ApiInputValidator.requireText(value, fieldName);
        requireMaxLength(text, maxLength, fieldName);
        return text;
    }

    private static String requireEmail(String value) {
        String email = ApiInputValidator.requireText(value, "email");
        requireMaxLength(email, 120, "email");
        if (!ValidationUtil.isValidEmail(email)) {
            throw new IllegalArgumentException("email must be valid");
        }
        return email;
    }

    private static String requireOptionalText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String text = value.trim();
        requireMaxLength(text, maxLength, fieldName);
        return text;
    }

    private static Integer requireOptionalDepartment(Integer value) {
        if (value == null) {
            return null;
        }
        return ApiInputValidator.requirePositiveId(value, "departmentId");
    }

    private static String requireStatus(String value, boolean allowDefault) {
        if (value == null || value.isBlank()) {
            if (allowDefault) {
                return "Active";
            }
            throw new IllegalArgumentException("status is required");
        }
        String status = value.trim();
        if (!ALLOWED_STATUSES.contains(status)) {
            throw new IllegalArgumentException("status must be Active, Inactive, or Locked");
        }
        return status;
    }

    private static String requireRoleName(String value) {
        String roleName = ApiInputValidator.requireText(value, "roleName");
        requireMaxLength(roleName, 50, "roleName");
        return roleName;
    }

    private static void requireMaxLength(String value, int maxLength, String fieldName) {
        if (value.length() > maxLength) {
            throw new IllegalArgumentException(fieldName + " is too long");
        }
    }

    private static void requireBody(Object request) {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }
    }
}
