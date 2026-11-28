package com.aitestpro.backend.dto.auth;

import com.aitestpro.backend.domain.enums.UserRole;

import java.time.Instant;

public class AuthResponse {

    private final String token;
    private final Instant expiresAt;
    private final Long userId;
    private final String username;
    private final String email;
    private final String fullName;
    private final UserRole role;

    public AuthResponse(
            String token,
            Instant expiresAt,
            Long userId,
            String username,
            String email,
            String fullName,
            UserRole role
    ) {
        this.token = token;
        this.expiresAt = expiresAt;
        this.userId = userId;
        this.username = username;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
    }

    public String getToken() {
        return token;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public UserRole getRole() {
        return role;
    }
}
