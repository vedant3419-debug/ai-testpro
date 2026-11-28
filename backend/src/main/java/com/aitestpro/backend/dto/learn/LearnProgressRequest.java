package com.aitestpro.backend.dto.learn;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class LearnProgressRequest {

    /** STARTED when opening/watching; COMPLETED when the learner finishes the lecture. */
    @NotBlank
    @Pattern(regexp = "STARTED|COMPLETED", message = "status must be STARTED or COMPLETED")
    private String status;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
