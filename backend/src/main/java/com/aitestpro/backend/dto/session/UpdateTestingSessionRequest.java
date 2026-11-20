package com.aitestpro.backend.dto.session;

import com.aitestpro.backend.domain.enums.BrowserType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UpdateTestingSessionRequest {

    @NotBlank
    @Size(max = 150)
    private String name;

    @NotBlank
    @Size(max = 500)
    private String websiteUrl;

    @Size(max = 500)
    private String startPage;

    @NotNull
    private BrowserType browser;

    @NotBlank
    @Size(max = 10000)
    private String instructions;

    @NotBlank
    @Size(max = 10000)
    private String authorizedScope;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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
}
