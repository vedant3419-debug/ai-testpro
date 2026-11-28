package com.aitestpro.backend.dto.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public class AiGenerateRequest {

    @NotBlank
    @Size(max = 20000)
    private String requirementText;

    /**
     * POSITIVE, NEGATIVE, BOUNDARY, EDGE, SECURITY.
     * Optional — when omitted, the server auto-selects a balanced batch.
     */
    private List<@NotBlank String> types;

    public String getRequirementText() {
        return requirementText;
    }

    public void setRequirementText(String requirementText) {
        this.requirementText = requirementText;
    }

    public List<String> getTypes() {
        return types;
    }

    public void setTypes(List<String> types) {
        this.types = types;
    }
}
