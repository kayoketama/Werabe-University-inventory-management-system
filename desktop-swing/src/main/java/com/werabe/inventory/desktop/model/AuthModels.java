package com.werabe.inventory.desktop.model;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.util.List;
import java.util.Set;

public final class AuthModels {

    private AuthModels() {}

    public static class LoginRequest {
        private String username;
        private String password;

        public LoginRequest() {}

        public LoginRequest(String username, String password) {
            this.username = username;
            this.password = password;
        }

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class LoginResponse {
        @JsonAlias({"accessToken", "jwt", "jwtToken"})
        private String token;
        private String tokenType;

        private UserDto user;

        // Flat response fallbacks supported by common Spring Boot AuthControllers
        @JsonAlias({"userId"})
        private Long id;
        private String username;
        private String fullName;
        private String email;
        private Long departmentId;
        private String departmentName;
        @JsonAlias({"roleName", "authority"})
        private String role;
        private List<String> roles;
        private Set<String> permissions;

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public String getTokenType() { return tokenType; }
        public void setTokenType(String tokenType) { this.tokenType = tokenType; }
        public UserDto getUser() { return user; }
        public void setUser(UserDto user) { this.user = user; }
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public Long getDepartmentId() { return departmentId; }
        public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
        public String getDepartmentName() { return departmentName; }
        public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public List<String> getRoles() { return roles; }
        public void setRoles(List<String> roles) { this.roles = roles; }
        public Set<String> getPermissions() { return permissions; }
        public void setPermissions(Set<String> permissions) { this.permissions = permissions; }
    }
}
