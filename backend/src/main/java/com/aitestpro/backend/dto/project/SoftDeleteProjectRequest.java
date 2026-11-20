package com.aitestpro.backend.dto.project;

import jakarta.validation.constraints.NotNull;

public class SoftDeleteProjectRequest {

    @NotNull
    private Long deletedByUserId;

    public Long getDeletedByUserId() {
        return deletedByUserId;
    }

    public void setDeletedByUserId(Long deletedByUserId) {
        this.deletedByUserId = deletedByUserId;
    }
}
