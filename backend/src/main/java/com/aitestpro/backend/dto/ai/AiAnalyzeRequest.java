package com.aitestpro.backend.dto.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AiAnalyzeRequest {

    @NotBlank
    @Size(max = 20000)
    private String requirementText;

    public String getRequirementText() {
        return requirementText;
    }

    public void setRequirementText(String requirementText) {
        this.requirementText = requirementText;
    }
}
