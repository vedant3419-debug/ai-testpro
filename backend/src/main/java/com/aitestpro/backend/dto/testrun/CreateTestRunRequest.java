package com.aitestpro.backend.dto.testrun;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

public class CreateTestRunRequest {

    @NotNull
    private Long projectId;

    @NotBlank
    @Size(max = 200)
    private String name;

    @Size(max = 80)
    private String buildVersion;

    @NotEmpty
    private List<Long> testCaseIds = new ArrayList<>();

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBuildVersion() {
        return buildVersion;
    }

    public void setBuildVersion(String buildVersion) {
        this.buildVersion = buildVersion;
    }

    public List<Long> getTestCaseIds() {
        return testCaseIds;
    }

    public void setTestCaseIds(List<Long> testCaseIds) {
        this.testCaseIds = testCaseIds == null ? new ArrayList<>() : testCaseIds;
    }
}
