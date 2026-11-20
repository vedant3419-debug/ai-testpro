package com.aitestpro.backend.dto.session;

import com.aitestpro.backend.domain.enums.ApplicationType;
import com.aitestpro.backend.domain.enums.BrowserType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CreateTestingSessionRequest {

    @NotNull
    private Long projectId;

    @NotBlank
    @Size(max = 150)
    private String name;

    /** Phase B: WEBSITE only. Other types rejected until later phases. */
    @NotNull
    private ApplicationType applicationType = ApplicationType.WEBSITE;

    @NotBlank
    @Size(max = 500)
    private String websiteUrl;

    @Size(max = 500)
    private String startPage;

    @NotNull
    private BrowserType browser = BrowserType.CHROME;

    @NotBlank
    @Size(max = 10000)
    private String instructions;

    @NotBlank
    @Size(max = 10000)
    private String authorizedScope;

    @NotNull
    private Long createdByUserId;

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

    public ApplicationType getApplicationType() {
        return applicationType;
    }

    public void setApplicationType(ApplicationType applicationType) {
        this.applicationType = applicationType;
    }

    public String getWebsiteUrl() {
        return websiteUrl;
    }

    public void setWebsiteUrl(String websiteUrl) {
        this.websiteUrl = websiteUrl;
    }

    public String getStartPage() {
        return startPage;
    }

    public void setStartPage(String startPage) {
        this.startPage = startPage;
    }

    public BrowserType getBrowser() {
        return browser;
    }

    public void setBrowser(BrowserType browser) {
        this.browser = browser;
    }

    public String getInstructions() {
        return instructions;
    }

    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }

    public String getAuthorizedScope() {
        return authorizedScope;
    }

    public void setAuthorizedScope(String authorizedScope) {
        this.authorizedScope = authorizedScope;
    }

    public Long getCreatedByUserId() {
        return createdByUserId;
    }

    public void setCreatedByUserId(Long createdByUserId) {
        this.createdByUserId = createdByUserId;
    }
}
