package com.aitestpro.backend.domain;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.domain.enums.BugPriority;
import com.aitestpro.backend.domain.enums.BugSeverity;
import com.aitestpro.backend.domain.enums.BugStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Defect linked to a project, optionally a failed test_run_result and/or a test case.
 * Status transitions are encapsulated; bug status is independent of test case execution status.
 */
@Entity
@Table(name = "bugs")
public class Bug extends BaseEntity {

    @Column(name = "public_id", nullable = false, unique = true, length = 20, updatable = false)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "test_run_result_id", unique = true)
    private TestRunResult testRunResult;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "test_case_id")
    private TestCase testCase;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_bug_id")
    private Bug parentBug;

    /** Original bug when this ticket is marked {@link BugStatus#DUPLICATE}. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "duplicate_of_bug_id")
    private Bug duplicateOf;

    @Column(nullable = false, length = 250)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "steps_to_reproduce", columnDefinition = "TEXT")
    private String stepsToReproduce;

    @Column(name = "expected_result", columnDefinition = "TEXT")
    private String expectedResult;

    @Column(name = "actual_result", columnDefinition = "TEXT")
    private String actualResult;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BugSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private BugPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private BugStatus status = BugStatus.OPEN;

    @Column(name = "screenshot_path", length = 500)
    private String screenshotPath;

    @Column(name = "environment_notes", length = 500)
    private String environmentNotes;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reported_by_user_id", nullable = false)
    private User reportedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_developer_user_id")
    private User assignedDeveloper;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_tester_user_id")
    private User assignedTester;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "bug_cc_users",
            joinColumns = @JoinColumn(name = "bug_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id")
    )
    private Set<User> ccUsers = new LinkedHashSet<>();

    @OneToMany(mappedBy = "bug")
    @OrderBy("createdAt ASC, id ASC")
    private List<BugRetest> retests = new ArrayList<>();

    @OneToMany(mappedBy = "bug")
    @OrderBy("createdAt ASC, id ASC")
    private List<BugComment> comments = new ArrayList<>();

    @OneToMany(mappedBy = "bug")
    @OrderBy("createdAt ASC, id ASC")
    private List<BugAttachment> attachments = new ArrayList<>();

    @OneToMany(mappedBy = "fromBug")
    @OrderBy("createdAt ASC, id ASC")
    private List<BugLink> outgoingLinks = new ArrayList<>();

    @OneToMany(mappedBy = "bug")
    @OrderBy("createdAt ASC, id ASC")
    private List<BugHistoryEntry> history = new ArrayList<>();

    @OneToMany(mappedBy = "parentBug")
    @OrderBy("createdAt ASC, id ASC")
    private List<Bug> subtasks = new ArrayList<>();

    protected Bug() {
    }

    /**
     * Bug from a failed test-run result (legacy / Test Runs path).
     */
    public Bug(
            Project project,
            TestRunResult testRunResult,
            String title,
            String description,
            BugSeverity severity,
            BugPriority priority,
            String environmentNotes,
            User createdBy
    ) {
        this(project, testRunResult, testRunResult != null ? testRunResult.getTestCase() : null,
                null, title, description, null, null, null, severity, priority, environmentNotes, createdBy);
    }

    /**
     * Full constructor used by create-from-test-case and subtask flows.
     */
    public Bug(
            Project project,
            TestRunResult testRunResult,
            TestCase testCase,
            Bug parentBug,
            String title,
            String description,
            String stepsToReproduce,
            String expectedResult,
            String actualResult,
            BugSeverity severity,
            BugPriority priority,
            String environmentNotes,
            User reporter
    ) {
        if (project == null) {
            throw new BusinessException("Project is required.");
        }
        if (reporter == null) {
            throw new BusinessException("Reporter is required.");
        }
        if (severity == null) {
            throw new BusinessException("Severity is required.");
        }
        if (priority == null) {
            throw new BusinessException("Priority is required.");
        }
        this.project = project;
        this.testRunResult = testRunResult;
        this.testCase = testCase;
        this.parentBug = parentBug;
        this.title = title;
        this.description = description;
        this.stepsToReproduce = stepsToReproduce;
        this.expectedResult = expectedResult;
        this.actualResult = actualResult;
        this.severity = severity;
        this.priority = priority;
        this.environmentNotes = environmentNotes;
        this.createdBy = reporter;
        this.reportedBy = reporter;
        this.status = BugStatus.OPEN;
    }

    public String getPublicId() {
        return publicId;
    }

    /**
     * Assigns the display Bug ID once. Immutable after set.
     */
    public void assignPublicId(String publicId) {
        if (this.publicId != null) {
            throw new BusinessException("Bug public ID cannot be changed.");
        }
        if (publicId == null || publicId.isBlank()) {
            throw new BusinessException("Bug public ID is required.");
        }
        this.publicId = publicId.trim();
    }

    public Project getProject() {
        return project;
    }

    public TestRunResult getTestRunResult() {
        return testRunResult;
    }

    public TestCase getTestCase() {
        return testCase;
    }

    public void setTestCase(TestCase testCase) {
        this.testCase = testCase;
    }

    public Bug getParentBug() {
        return parentBug;
    }

    public void setParentBug(Bug parentBug) {
        this.parentBug = parentBug;
    }

    public Bug getDuplicateOf() {
        return duplicateOf;
    }

    public void setDuplicateOf(Bug duplicateOf) {
        this.duplicateOf = duplicateOf;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStepsToReproduce() {
        return stepsToReproduce;
    }

    public void setStepsToReproduce(String stepsToReproduce) {
        this.stepsToReproduce = stepsToReproduce;
    }

    public String getExpectedResult() {
        return expectedResult;
    }

    public void setExpectedResult(String expectedResult) {
        this.expectedResult = expectedResult;
    }

    public String getActualResult() {
        return actualResult;
    }

    public void setActualResult(String actualResult) {
        this.actualResult = actualResult;
    }

    public BugSeverity getSeverity() {
        return severity;
    }

    public void setSeverity(BugSeverity severity) {
        if (severity == null) {
            throw new BusinessException("Severity is required.");
        }
        this.severity = severity;
    }

    public BugPriority getPriority() {
        return priority;
    }

    public void setPriority(BugPriority priority) {
        if (priority == null) {
            throw new BusinessException("Priority is required.");
        }
        this.priority = priority;
    }

    public BugStatus getStatus() {
        return status;
    }

    public String getScreenshotPath() {
        return screenshotPath;
    }

    public void setScreenshotPath(String screenshotPath) {
        this.screenshotPath = screenshotPath;
    }

    public String getEnvironmentNotes() {
        return environmentNotes;
    }

    public void setEnvironmentNotes(String environmentNotes) {
        this.environmentNotes = environmentNotes;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public User getReportedBy() {
        return reportedBy;
    }

    public User getAssignedDeveloper() {
        return assignedDeveloper;
    }

    public void setAssignedDeveloper(User assignedDeveloper) {
        this.assignedDeveloper = assignedDeveloper;
    }

    public User getAssignedTester() {
        return assignedTester;
    }

    public void setAssignedTester(User assignedTester) {
        this.assignedTester = assignedTester;
    }

    public Set<User> getCcUsers() {
        return ccUsers;
    }

    public void setCcUsers(Set<User> ccUsers) {
        this.ccUsers.clear();
        if (ccUsers != null) {
            this.ccUsers.addAll(ccUsers);
        }
    }

    public List<BugRetest> getRetests() {
        return retests;
    }

    public List<BugComment> getComments() {
        return comments;
    }

    public List<BugAttachment> getAttachments() {
        return attachments;
    }

    public List<BugLink> getOutgoingLinks() {
        return outgoingLinks;
    }

    public List<BugHistoryEntry> getHistory() {
        return history;
    }

    public List<Bug> getSubtasks() {
        return subtasks;
    }

    public void markInProgress() {
        transitionTo(BugStatus.IN_PROGRESS);
    }

    public void markReadyForRetest() {
        transitionTo(BugStatus.READY_FOR_RETEST);
    }

    /** @deprecated Prefer {@link #markReadyForRetest()}. */
    public void markResolved() {
        markReadyForRetest();
    }

    public void close() {
        if (status != BugStatus.READY_FOR_RETEST
                && status != BugStatus.RESOLVED
                && status != BugStatus.OPEN
                && status != BugStatus.IN_PROGRESS
                && status != BugStatus.DUPLICATE) {
            throw new BusinessException("Only open, in-progress, ready-for-retest, or duplicate bugs can be closed.");
        }
        this.status = BugStatus.CLOSED;
    }

    public void reopen() {
        if (status != BugStatus.CLOSED
                && status != BugStatus.READY_FOR_RETEST
                && status != BugStatus.RESOLVED
                && status != BugStatus.DUPLICATE) {
            throw new BusinessException("Only closed, ready-for-retest, or duplicate bugs can be reopened.");
        }
        this.status = BugStatus.OPEN;
        this.duplicateOf = null;
    }

    /**
     * Marks this bug as a duplicate of {@code original}. Both must be non-null and distinct.
     */
    public void markDuplicate(Bug original) {
        if (original == null) {
            throw new BusinessException("Original bug ID is required when status is Duplicate.");
        }
        if (original == this
                || (getId() != null && getId().equals(original.getId()))
                || (publicId != null && publicId.equals(original.getPublicId()))) {
            throw new BusinessException("A bug cannot be marked as a duplicate of itself.");
        }
        if (status == BugStatus.CLOSED) {
            throw new BusinessException("Closed bugs must be reopened before other status changes.");
        }
        this.duplicateOf = original;
        this.status = BugStatus.DUPLICATE;
    }

    /**
     * Reporter-driven status change. Bug status is independent of test-case Passed/Failed/Skipped.
     */
    public void applyTicketStatus(BugStatus next) {
        if (next == null) {
            throw new BusinessException("Status is required.");
        }
        if (next == BugStatus.DUPLICATE) {
            throw new BusinessException("Use markDuplicate with the original Bug ID for Duplicate status.");
        }
        BugStatus target = next == BugStatus.RESOLVED ? BugStatus.READY_FOR_RETEST : next;
        if (target == status) {
            return;
        }
        if (status == BugStatus.CLOSED && target != BugStatus.OPEN) {
            throw new BusinessException("Closed bugs must be reopened before other status changes.");
        }
        if (target != BugStatus.DUPLICATE) {
            this.duplicateOf = null;
        }
        this.status = target;
    }

    private void transitionTo(BugStatus next) {
        if (status == BugStatus.CLOSED) {
            throw new BusinessException("Closed bugs must be reopened before other status changes.");
        }
        this.status = next;
    }
}
