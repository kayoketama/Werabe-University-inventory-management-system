package com.werabe.inventory.api.controller;

import com.werabe.inventory.api.dto.auth.LoginRequest;
import com.werabe.inventory.api.dto.auth.LoginResponse;
import com.werabe.inventory.api.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) throws SQLException {
        return ResponseEntity.ok(authService.login(request));
    }
}
