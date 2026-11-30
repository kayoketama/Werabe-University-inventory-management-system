package com.werabe.inventory.api.service;

import com.werabe.inventory.api.dto.auth.LoginRequest;
import com.werabe.inventory.api.dto.auth.LoginResponse;
import com.werabe.inventory.api.security.JwtService;
import com.werabe.inventory.model.User;
import com.werabe.inventory.service.AuthenticationService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.Set;

/**
 * API-layer authentication orchestration. Password verification remains in
 * the framework-neutral core AuthenticationService.
 */
@Service
public class AuthService {

    private final AuthenticationService authenticationService;
    private final JwtService jwtService;

    public AuthService(AuthenticationService authenticationService,
                       JwtService jwtService) {
        this.authenticationService = authenticationService;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) throws SQLException {
        String username = request == null ? null : request.username();
        String password = request == null ? null : request.password();

        AuthenticationService.AuthenticationResult result;
        try {
            result = authenticationService.authenticate(username, password);
        } catch (IllegalArgumentException | IllegalStateException ignored) {
            // Deliberately generic: do not reveal whether the username exists,
            // whether the password is wrong, or whether the account is inactive.
            throw new BadCredentialsException("Invalid credentials");
        }

        User user = result.user();
        Set<String> roles = rolesFrom(user);

        String token = jwtService.generateToken(
                user.getUserId(),
                user.getUsername(),
                roles,
                result.permissions()
        );

        return new LoginResponse(
                token,
                user.getUserId(),
                user.getUsername(),
                roles,
                result.permissions()
        );
    }

    private Set<String> rolesFrom(User user) {
        String roleName = user.getRoleName();
        if (roleName == null || roleName.isBlank()) {
            return Set.of();
        }
        return Set.of(roleName.trim().toUpperCase());
    }
}
