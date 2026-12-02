package com.aitestpro.backend.dto.bug;

import com.aitestpro.backend.domain.Bug;
import com.aitestpro.backend.domain.BugAttachment;
import com.aitestpro.backend.domain.BugComment;
import com.aitestpro.backend.domain.BugHistoryEntry;
import com.aitestpro.backend.domain.BugLink;
import com.aitestpro.backend.domain.BugRetest;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.BugPriority;
import com.aitestpro.backend.domain.enums.BugSeverity;
import com.aitestpro.backend.domain.enums.BugStatus;
import com.aitestpro.backend.domain.enums.ResultStatus;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class BugResponse {

    private final Long id;
    private final String publicId;
    private final Long projectId;
    private final Long testRunResultId;
    private final Long testRunId;
    private final Long testCaseId;
    private final Long parentBugId;
    private final String parentPublicId;
    private final Long duplicateOfBugId;
    private final String duplicateOfPublicId;
    private final String caseTitle;
    private final String steps;
    private final String expectedResult;
    private final String failedActualResult;
    private final String title;
    private final String description;
    private final String stepsToReproduce;
    private final String ticketExpectedResult;
    private final String ticketActualResult;
    private final BugSeverity severity;
    private final BugPriority priority;
    private final BugStatus status;
    private final String environmentNotes;
    private final String screenshotPath;
    private final Instant createdAt;
    private final BugPersonResponse reportedBy;
    private final boolean editableByCurrentUser;
    private final BugPersonResponse assignedDeveloper;
    private final BugPersonResponse assignedTester;
    private final List<BugPersonResponse> cc;
    private final List<BugCommentResponse> comments;
    private final List<BugHistoryResponse> history;
    private final List<BugAttachmentResponse> attachments;
    private final List<BugLinkResponse> links;
    private final List<BugSummaryResponse> subtasks;
    private final List<RetestResponse> retests;

    public BugResponse(
            Long id,
            String publicId,
            Long projectId,
            Long testRunResultId,
            Long testRunId,
            Long testCaseId,
            Long parentBugId,
            String parentPublicId,
            Long duplicateOfBugId,
            String duplicateOfPublicId,
            String caseTitle,
            String steps,
            String expectedResult,
            String failedActualResult,
            String title,
            String description,
            String stepsToReproduce,
            String ticketExpectedResult,
            String ticketActualResult,
            BugSeverity severity,
            BugPriority priority,
            BugStatus status,
            String environmentNotes,
            String screenshotPath,
            Instant createdAt,
            BugPersonResponse reportedBy,
            boolean editableByCurrentUser,
            BugPersonResponse assignedDeveloper,
            BugPersonResponse assignedTester,
            List<BugPersonResponse> cc,
            List<BugCommentResponse> comments,
            List<BugHistoryResponse> history,
            List<BugAttachmentResponse> attachments,
            List<BugLinkResponse> links,
            List<BugSummaryResponse> subtasks,
            List<RetestResponse> retests
    ) {
        this.id = id;
        this.publicId = publicId;
        this.projectId = projectId;
        this.testRunResultId = testRunResultId;
        this.testRunId = testRunId;
        this.testCaseId = testCaseId;
        this.parentBugId = parentBugId;
        this.parentPublicId = parentPublicId;
        this.duplicateOfBugId = duplicateOfBugId;
        this.duplicateOfPublicId = duplicateOfPublicId;
        this.caseTitle = caseTitle;
        this.steps = steps;
        this.expectedResult = expectedResult;
        this.failedActualResult = failedActualResult;
        this.title = title;
        this.description = description;
        this.stepsToReproduce = stepsToReproduce;
        this.ticketExpectedResult = ticketExpectedResult;
        this.ticketActualResult = ticketActualResult;
        this.severity = severity;
        this.priority = priority;
        this.status = status;
        this.environmentNotes = environmentNotes;
        this.screenshotPath = screenshotPath;
        this.createdAt = createdAt;
        this.reportedBy = reportedBy;
        this.editableByCurrentUser = editableByCurrentUser;
        this.assignedDeveloper = assignedDeveloper;
        this.assignedTester = assignedTester;
        this.cc = cc == null ? List.of() : List.copyOf(cc);
        this.comments = comments == null ? List.of() : List.copyOf(comments);
        this.history = history == null ? List.of() : List.copyOf(history);
        this.attachments = attachments == null ? List.of() : List.copyOf(attachments);
        this.links = links == null ? List.of() : List.copyOf(links);
        this.subtasks = subtasks == null ? List.of() : List.copyOf(subtasks);
        this.retests = retests == null ? List.of() : List.copyOf(retests);
    }

    public static BugResponse from(
            Bug bug,
            List<BugRetest> retests,
            List<BugComment> comments,
            List<BugHistoryEntry> history,
            List<BugAttachment> attachments,
            List<BugLink> links,
            List<Bug> subtasks,
            Long currentUserId
    ) {
        return from(bug, retests, comments, history, attachments, links, subtasks, currentUserId, null);
    }

    public static BugResponse from(
            Bug bug,
            List<BugRetest> retests,
            List<BugComment> comments,
            List<BugHistoryEntry> history,
            List<BugAttachment> attachments,
            List<BugLink> links,
            List<Bug> subtasks,
            Long currentUserId,
            Boolean editableOverride
    ) {
        var result = bug.getTestRunResult();
        var linkedCase = bug.getTestCase();
        if (linkedCase == null && result != null) {
            linkedCase = result.getTestCase();
        }

        List<RetestResponse> mappedRetests = new ArrayList<>();
        if (retests != null) {
            for (BugRetest retest : retests) {
                mappedRetests.add(RetestResponse.from(retest));
            }
        }
        List<BugCommentResponse> mappedComments = BugCommentResponse.treeFrom(comments, currentUserId);
        List<BugHistoryResponse> mappedHistory = new ArrayList<>();
        if (history != null) {
            for (BugHistoryEntry entry : history) {
                mappedHistory.add(BugHistoryResponse.from(entry));
            }
        }
        List<BugAttachmentResponse> mappedAttachments = new ArrayList<>();
        if (attachments != null) {
            for (BugAttachment attachment : attachments) {
                mappedAttachments.add(BugAttachmentResponse.from(attachment));
            }
        }
        List<BugLinkResponse> mappedLinks = new ArrayList<>();
        if (links != null) {
            for (BugLink link : links) {
                mappedLinks.add(BugLinkResponse.from(link));
            }
        }
        List<BugSummaryResponse> mappedSubtasks = new ArrayList<>();
        if (subtasks != null) {
            for (Bug child : subtasks) {
                mappedSubtasks.add(BugSummaryResponse.from(child));
            }
        }
        List<BugPersonResponse> cc = bug.getCcUsers().stream()
                .sorted(Comparator.comparing(User::getFullName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(User::getId))
                .map(BugPersonResponse::from)
                .toList();

        Long reporterId = bug.getReportedBy() != null ? bug.getReportedBy().getId() : null;
        boolean editable = editableOverride != null
                ? editableOverride
                : currentUserId != null && currentUserId.equals(reporterId);

        String caseTitle = linkedCase != null ? linkedCase.getTitle() : null;
        String caseSteps = linkedCase != null ? linkedCase.getSteps() : null;
        String caseExpected = linkedCase != null ? linkedCase.getExpectedResult() : null;
        String failedActual = result != null ? result.getActualResult() : null;

        return new BugResponse(
                bug.getId(),
                bug.getPublicId(),
                bug.getProject().getId(),
                result != null ? result.getId() : null,
                result != null ? result.getTestRun().getId() : null,
                linkedCase != null ? linkedCase.getId() : null,
                bug.getParentBug() != null ? bug.getParentBug().getId() : null,
                bug.getParentBug() != null ? bug.getParentBug().getPublicId() : null,
                bug.getDuplicateOf() != null ? bug.getDuplicateOf().getId() : null,
                bug.getDuplicateOf() != null ? bug.getDuplicateOf().getPublicId() : null,
                caseTitle,
                caseSteps,
                caseExpected,
                failedActual,
                bug.getTitle(),
                bug.getDescription(),
                bug.getStepsToReproduce(),
                bug.getExpectedResult(),
                bug.getActualResult(),
                bug.getSeverity(),
                bug.getPriority(),
                bug.getStatus(),
                bug.getEnvironmentNotes(),
                bug.getScreenshotPath(),
                bug.getCreatedAt(),
                BugPersonResponse.from(bug.getReportedBy()),
                editable,
                BugPersonResponse.from(bug.getAssignedDeveloper()),
                BugPersonResponse.from(bug.getAssignedTester()),
                cc,
                mappedComments,
                mappedHistory,
                mappedAttachments,
                mappedLinks,
                mappedSubtasks,
                mappedRetests
        );
    }

    public Long getId() {
        return id;
    }

    public String getPublicId() {
        return publicId;
    }

    public Long getProjectId() {
        return projectId;
    }

    public Long getTestRunResultId() {
        return testRunResultId;
    }

    public Long getTestRunId() {
        return testRunId;
    }

    public Long getTestCaseId() {
        return testCaseId;
    }

    public Long getParentBugId() {
        return parentBugId;
    }

    public String getParentPublicId() {
        return parentPublicId;
    }

    public Long getDuplicateOfBugId() {
        return duplicateOfBugId;
    }

    public String getDuplicateOfPublicId() {
        return duplicateOfPublicId;
    }

    public String getCaseTitle() {
        return caseTitle;
    }

    public String getSteps() {
        return steps;
    }

    public String getExpectedResult() {
        return expectedResult;
    }

    public String getFailedActualResult() {
        return failedActualResult;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getStepsToReproduce() {
        return stepsToReproduce;
    }

    public String getTicketExpectedResult() {
        return ticketExpectedResult;
    }

    public String getTicketActualResult() {
        return ticketActualResult;
    }

    public BugSeverity getSeverity() {
        return severity;
    }

    public BugPriority getPriority() {
        return priority;
    }

    public BugStatus getStatus() {
        return status;
    }

    public String getEnvironmentNotes() {
        return environmentNotes;
    }

    public String getScreenshotPath() {
        return screenshotPath;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public BugPersonResponse getReportedBy() {
        return reportedBy;
    }

    public boolean isEditableByCurrentUser() {
        return editableByCurrentUser;
    }

    public BugPersonResponse getAssignedDeveloper() {
        return assignedDeveloper;
    }

    public BugPersonResponse getAssignedTester() {
        return assignedTester;
    }

    public List<BugPersonResponse> getCc() {
        return cc;
    }

    public List<BugCommentResponse> getComments() {
        return comments;
    }

    public List<BugHistoryResponse> getHistory() {
        return history;
    }

    public List<BugAttachmentResponse> getAttachments() {
        return attachments;
    }

    public List<BugLinkResponse> getLinks() {
        return links;
    }

    public List<BugSummaryResponse> getSubtasks() {
        return subtasks;
    }

    public List<RetestResponse> getRetests() {
        return retests;
    }

    public record RetestResponse(
            Long id,
            String buildVersion,
            String actualResult,
            ResultStatus outcome,
            String notes,
            Instant createdAt
    ) {
        public static RetestResponse from(BugRetest retest) {
            return new RetestResponse(
                    retest.getId(),
                    retest.getBuildVersion(),
                    retest.getActualResult(),
                    retest.getOutcome(),
                    retest.getNotes(),
                    retest.getCreatedAt()
            );
        }
    }
}
