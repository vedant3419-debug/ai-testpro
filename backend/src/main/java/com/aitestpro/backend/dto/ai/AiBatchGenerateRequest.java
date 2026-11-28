package com.aitestpro.backend.dto.ai;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

public class AiBatchGenerateRequest {

    @NotBlank
    @Size(max = 20000)
    private String requirementText;

    /** Titles already shown — used to skip duplicates when adding more. */
    private List<String> existingTitles = new ArrayList<>();

    @Min(1)
    @Max(10)
    private int batchSize = 10;

    /**
     * Optional polarity filter for the sidebar Test Cases page:
     * {@code POSITIVE}, {@code NEGATIVE}, or {@code BOUNDARY}. Null/blank keeps mixed batches.
     */
    @Size(max = 20)
    private String caseType;

    public String getRequirementText() {
        return requirementText;
    }

    public void setRequirementText(String requirementText) {
        this.requirementText = requirementText;
    }

    public List<String> getExistingTitles() {
        return existingTitles;
    }

    public void setExistingTitles(List<String> existingTitles) {
        this.existingTitles = existingTitles == null ? new ArrayList<>() : existingTitles;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
    }

    public String getCaseType() {
        return caseType;
    }

    public void setCaseType(String caseType) {
        this.caseType = caseType;
    }
}
