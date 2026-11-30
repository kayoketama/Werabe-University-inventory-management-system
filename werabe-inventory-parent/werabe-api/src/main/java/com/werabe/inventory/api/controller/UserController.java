package com.werabe.inventory.api.controller;

import com.werabe.inventory.api.dto.common.OperationResponse;
import com.werabe.inventory.api.dto.user.PasswordChangeRequest;
import com.werabe.inventory.api.dto.user.UserCreateRequest;
import com.werabe.inventory.api.dto.user.UserResponse;
import com.werabe.inventory.api.dto.user.UserUpdateRequest;
import com.werabe.inventory.api.service.UserApiService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserApiService userApiService;

    public UserController(UserApiService userApiService) {
        this.userApiService = userApiService;
    }

    @GetMapping
    public List<UserResponse> getUsers() throws SQLException {
        return userApiService.getUsers();
    }

    @GetMapping("/{id}")
    public UserResponse getUser(@PathVariable int id) throws SQLException {
        return userApiService.getUser(id);
    }

    @PostMapping
    public ResponseEntity<OperationResponse> createUser(@RequestBody UserCreateRequest request) throws SQLException {
        return ResponseEntity.status(HttpStatus.CREATED).body(userApiService.createUser(request));
    }

    @PutMapping("/{id}")
    public OperationResponse updateUser(@PathVariable int id,
                                        @RequestBody UserUpdateRequest request) throws SQLException {
        return userApiService.updateUser(id, request);
    }

    @PatchMapping("/{id}/password")
    public OperationResponse changePassword(@PathVariable int id,
                                            @RequestBody PasswordChangeRequest request) throws SQLException {
        return userApiService.changePassword(id, request);
    }
}
