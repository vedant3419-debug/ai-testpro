package com.aitestpro.backend.dto.bug;

import com.aitestpro.backend.domain.enums.ResultStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CreateRetestRequest {

    @NotBlank
    @Size(max = 80)
    private String buildVersion;

    @NotBlank
    @Size(max = 20000)
    private String actualResult;

    @NotNull
    private ResultStatus outcome;

    @Size(max = 1000)
    private String notes;

    public String getBuildVersion() {
        return buildVersion;
    }

    public void setBuildVersion(String buildVersion) {
        this.buildVersion = buildVersion;
    }

    public String getActualResult() {
        return actualResult;
    }

    public void setActualResult(String actualResult) {
        this.actualResult = actualResult;
    }

    public ResultStatus getOutcome() {
        return outcome;
    }

    public void setOutcome(ResultStatus outcome) {
        this.outcome = outcome;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
