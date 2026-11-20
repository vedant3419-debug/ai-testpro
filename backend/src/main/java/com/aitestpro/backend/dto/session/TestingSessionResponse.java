package com.aitestpro.backend.dto.session;

import com.aitestpro.backend.domain.TestingSession;
import com.aitestpro.backend.domain.enums.ApplicationType;
import com.aitestpro.backend.domain.enums.BrowserType;
import com.aitestpro.backend.domain.enums.TestingSessionStatus;

import java.time.Instant;

public class TestingSessionResponse {

    private final Long id;
    private final Long projectId;
    private final String projectName;
    private final String name;
    private final ApplicationType applicationType;
    private final TestingSessionStatus status;
    private final String websiteUrl;
    private final String startPage;
    private final String effectiveStartUrl;
    private final BrowserType browser;
    private final String instructions;
    private final String authorizedScope;
    private final Long createdByUserId;
    private final String createdByUsername;
    private final Instant createdAt;
    private final Instant updatedAt;

    public TestingSessionResponse(
            Long id,
            Long projectId,
            String projectName,
            String name,
            ApplicationType applicationType,
            TestingSessionStatus status,
            String websiteUrl,
            String startPage,
            String effectiveStartUrl,
            BrowserType browser,
            String instructions,
            String authorizedScope,
            Long createdByUserId,
            String createdByUsername,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.projectId = projectId;
        this.projectName = projectName;
        this.name = name;
        this.applicationType = applicationType;
        this.status = status;
        this.websiteUrl = websiteUrl;
        this.startPage = startPage;
        this.effectiveStartUrl = effectiveStartUrl;
        this.browser = browser;
        this.instructions = instructions;
        this.authorizedScope = authorizedScope;
        this.createdByUserId = createdByUserId;
        this.createdByUsername = createdByUsername;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static TestingSessionResponse from(TestingSession session) {
        return new TestingSessionResponse(
                session.getId(),
                session.getProject().getId(),
                session.getProject().getName(),
                session.getName(),
                session.getApplicationType(),
                session.getStatus(),
                session.getWebsiteUrl(),
                session.getStartPage(),
                resolveEffectiveStartUrl(session.getWebsiteUrl(), session.getStartPage()),
                session.getBrowser(),
                session.getInstructions(),
                session.getAuthorizedScope(),
                session.getCreatedBy().getId(),
                session.getCreatedBy().getUsername(),
                session.getCreatedAt(),
                session.getUpdatedAt()
        );
    }

    private static String resolveEffectiveStartUrl(String websiteUrl, String startPage) {
        if (websiteUrl == null || websiteUrl.isBlank()) {
            return "";
        }
        String base = websiteUrl.trim();
        if (startPage == null || startPage.isBlank()) {
            return base;
        }
        String page = startPage.trim();
        if (page.startsWith("http://") || page.startsWith("https://")) {
            return page;
        }
        if (base.endsWith("/") && page.startsWith("/")) {
            return base.substring(0, base.length() - 1) + page;
        }
        if (!base.endsWith("/") && !page.startsWith("/")) {
            return base + "/" + page;
        }
        return base + page;
    }

    public Long getId() {
        return id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public String getProjectName() {
        return projectName;
    }

    public String getName() {
        return name;
    }

    public ApplicationType getApplicationType() {
        return applicationType;
    }

    public TestingSessionStatus getStatus() {
        return status;
    }

    public String getWebsiteUrl() {
        return websiteUrl;
    }

    public String getStartPage() {
        return startPage;
    }

    public String getEffectiveStartUrl() {
        return effectiveStartUrl;
    }

    public BrowserType getBrowser() {
        return browser;
    }

    public String getInstructions() {
        return instructions;
    }

    public String getAuthorizedScope() {
        return authorizedScope;
    }

    public Long getCreatedByUserId() {
        return createdByUserId;
    }

    public String getCreatedByUsername() {
        return createdByUsername;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
