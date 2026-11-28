package com.aitestpro.backend.dto.bug;

import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.UserRole;

public class BugPersonResponse {

    private final Long id;
    private final String displayName;
    private final UserRole role;

    public BugPersonResponse(Long id, String displayName, UserRole role) {
        this.id = id;
        this.displayName = displayName;
        this.role = role;
    }

    public static BugPersonResponse from(User user) {
        if (user == null) {
            return null;
        }
        String name = user.getFullName();
        if (name == null || name.isBlank()) {
            name = user.getUsername();
        }
        return new BugPersonResponse(user.getId(), name, user.getRole());
    }

    public Long getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public UserRole getRole() {
        return role;
    }
}
