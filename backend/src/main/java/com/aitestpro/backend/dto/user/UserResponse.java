package com.aitestpro.backend.dto.user;

import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.UserRole;

import java.time.Instant;

public class UserResponse {

    private final Long id;
    private final String username;
    private final String email;
    private final String fullName;
    private final UserRole role;
    private final boolean active;
    private final boolean loggedIn;
    private final Instant createdAt;
    private final Instant updatedAt;

    private UserResponse(
            Long id,
            String username,
            String email,
            String fullName,
            UserRole role,
            boolean active,
            boolean loggedIn,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
        this.active = active;
        this.loggedIn = loggedIn;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static UserResponse from(User user) {
        return from(user, false);
    }

    public static UserResponse from(User user, boolean loggedIn) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.isActive(),
                loggedIn,
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }

    public Long getId() {
        return id;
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

    public boolean isActive() {
        return active;
    }

    public boolean isLoggedIn() {
        return loggedIn;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
