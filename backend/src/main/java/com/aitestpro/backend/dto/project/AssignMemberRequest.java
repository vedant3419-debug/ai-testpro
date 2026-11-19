package com.aitestpro.backend.dto.project;

import jakarta.validation.constraints.NotNull;

public class AssignMemberRequest {

    @NotNull
    private Long userId;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }
}
