package com.aitestpro.backend.dto.project;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class PermanentDeleteProjectRequest {

    @NotNull
    private Long confirmedByUserId;

    @NotBlank
    private String confirmName;

    private boolean confirmCascade = false;

    public Long getConfirmedByUserId() {
        return confirmedByUserId;
    }

    public void setConfirmedByUserId(Long confirmedByUserId) {
        this.confirmedByUserId = confirmedByUserId;
    }

    public String getConfirmName() {
        return confirmName;
    }

    public void setConfirmName(String confirmName) {
        this.confirmName = confirmName;
    }

    public boolean isConfirmCascade() {
        return confirmCascade;
    }

    public void setConfirmCascade(boolean confirmCascade) {
        this.confirmCascade = confirmCascade;
    }
}
