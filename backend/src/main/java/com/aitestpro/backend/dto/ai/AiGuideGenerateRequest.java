package com.aitestpro.backend.dto.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AiGuideGenerateRequest {

    @NotBlank
    @Size(max = 20000)
    private String situationText;

    public String getSituationText() {
        return situationText;
    }

    public void setSituationText(String situationText) {
        this.situationText = situationText;
    }
}
