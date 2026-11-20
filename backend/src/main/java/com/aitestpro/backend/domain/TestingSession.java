package com.aitestpro.backend.domain;

import com.aitestpro.backend.domain.enums.ApplicationType;
import com.aitestpro.backend.domain.enums.BrowserType;
import com.aitestpro.backend.domain.enums.TestingSessionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "testing_sessions")
public class TestingSession extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "application_type", nullable = false, length = 30)
    private ApplicationType applicationType = ApplicationType.WEBSITE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TestingSessionStatus status = TestingSessionStatus.DRAFT;

    @Column(name = "website_url", nullable = false, length = 500)
    private String websiteUrl;

    @Column(name = "start_page", length = 500)
    private String startPage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private BrowserType browser = BrowserType.CHROME;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String instructions;

    @Column(name = "authorized_scope", nullable = false, columnDefinition = "TEXT")
    private String authorizedScope;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;

    protected TestingSession() {
    }

    public TestingSession(
            Project project,
            String name,
            ApplicationType applicationType,
            String websiteUrl,
            String startPage,
            BrowserType browser,
            String instructions,
            String authorizedScope,
            User createdBy
    ) {
        this.project = project;
        this.name = name;
        this.applicationType = applicationType;
        this.websiteUrl = websiteUrl;
        this.startPage = startPage;
        this.browser = browser;
        this.instructions = instructions;
        this.authorizedScope = authorizedScope;
        this.createdBy = createdBy;
        this.status = TestingSessionStatus.DRAFT;
    }

    public Project getProject() {
        return project;
    }

    public void setProject(Project project) {
        this.project = project;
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

    public TestingSessionStatus getStatus() {
        return status;
    }

    public void setStatus(TestingSessionStatus status) {
        this.status = status;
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

    public User getCreatedBy() {
        return createdBy;
    }
}
