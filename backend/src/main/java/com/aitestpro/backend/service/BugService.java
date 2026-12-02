package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.common.ForbiddenException;
import com.aitestpro.backend.common.ResourceNotFoundException;
import com.aitestpro.backend.domain.Bug;
import com.aitestpro.backend.domain.BugAttachment;
import com.aitestpro.backend.domain.BugComment;
import com.aitestpro.backend.domain.BugCommentNotification;
import com.aitestpro.backend.domain.BugHistoryEntry;
import com.aitestpro.backend.domain.BugIdSequence;
import com.aitestpro.backend.domain.BugLink;
import com.aitestpro.backend.domain.BugRetest;
import com.aitestpro.backend.domain.Project;
import com.aitestpro.backend.domain.TestCase;
import com.aitestpro.backend.domain.TestRunResult;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.BugPriority;
import com.aitestpro.backend.domain.enums.BugSeverity;
import com.aitestpro.backend.domain.enums.BugStatus;
import com.aitestpro.backend.domain.enums.ResultStatus;
import com.aitestpro.backend.dto.bug.BugAttachmentResponse;
import com.aitestpro.backend.dto.bug.BugCommentNotificationResponse;
import com.aitestpro.backend.dto.bug.BugResponse;
import com.aitestpro.backend.dto.bug.BugSummaryResponse;
import com.aitestpro.backend.dto.bug.CreateBugCommentRequest;
import com.aitestpro.backend.dto.bug.CreateBugLinkRequest;
import com.aitestpro.backend.dto.bug.CreateBugRequest;
import com.aitestpro.backend.dto.bug.CreateRetestRequest;
import com.aitestpro.backend.dto.bug.CreateSubtaskRequest;
import com.aitestpro.backend.dto.bug.UpdateBugAssignmentsRequest;
import com.aitestpro.backend.dto.bug.UpdateBugRequest;
import com.aitestpro.backend.repository.BugAttachmentRepository;
import com.aitestpro.backend.repository.BugCommentNotificationRepository;
import com.aitestpro.backend.repository.BugCommentRepository;
import com.aitestpro.backend.repository.BugHistoryRepository;
import com.aitestpro.backend.repository.BugIdSequenceRepository;
import com.aitestpro.backend.repository.BugLinkRepository;
import com.aitestpro.backend.repository.BugRepository;
import com.aitestpro.backend.repository.BugRetestRepository;
import com.aitestpro.backend.repository.ProjectMemberRepository;
import com.aitestpro.backend.repository.TestCaseRepository;
import com.aitestpro.backend.repository.TestRunResultRepository;
import com.aitestpro.backend.service.report.RunReportDocument;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class BugService {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    private final BugRepository bugRepository;
    private final BugRetestRepository bugRetestRepository;
    private final BugCommentRepository bugCommentRepository;
    private final BugCommentNotificationRepository bugCommentNotificationRepository;
    private final BugIdSequenceRepository bugIdSequenceRepository;
    private final AppMailService appMailService;
    private final BugAttachmentRepository bugAttachmentRepository;
    private final BugLinkRepository bugLinkRepository;
    private final BugHistoryRepository bugHistoryRepository;
    private final TestRunResultRepository testRunResultRepository;
    private final TestCaseRepository testCaseRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectAccessService projectAccessService;
    private final UserService userService;
    private final Path attachmentsDir;

    public BugService(
            BugRepository bugRepository,
            BugRetestRepository bugRetestRepository,
            BugCommentRepository bugCommentRepository,
            BugCommentNotificationRepository bugCommentNotificationRepository,
            BugIdSequenceRepository bugIdSequenceRepository,
            BugAttachmentRepository bugAttachmentRepository,
            BugLinkRepository bugLinkRepository,
            BugHistoryRepository bugHistoryRepository,
            TestRunResultRepository testRunResultRepository,
            TestCaseRepository testCaseRepository,
            ProjectMemberRepository projectMemberRepository,
            ProjectAccessService projectAccessService,
            UserService userService,
            AppMailService appMailService,
            @Value("${aitestpro.bug-attachments-dir:${user.home}/.ai-testpro/bug-attachments}") String attachmentsDir
    ) {
        this.bugRepository = bugRepository;
        this.bugRetestRepository = bugRetestRepository;
        this.bugCommentRepository = bugCommentRepository;
        this.bugCommentNotificationRepository = bugCommentNotificationRepository;
        this.bugIdSequenceRepository = bugIdSequenceRepository;
        this.bugAttachmentRepository = bugAttachmentRepository;
        this.bugLinkRepository = bugLinkRepository;
        this.bugHistoryRepository = bugHistoryRepository;
        this.testRunResultRepository = testRunResultRepository;
        this.testCaseRepository = testCaseRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.projectAccessService = projectAccessService;
        this.userService = userService;
        this.appMailService = appMailService;
        this.attachmentsDir = Path.of(attachmentsDir);
    }

    public BugResponse create(CreateBugRequest request) {
        User user = projectAccessService.requireTester();
        if (request.getSeverity() == null) {
            throw new BusinessException("Severity is required.");
        }
        if (request.getPriority() == null) {
            throw new BusinessException("Priority is required.");
        }
        if (request.getTestRunResultId() == null && request.getTestCaseId() == null) {
            throw new BusinessException("Provide a test case or a failed test-run result.");
        }

        TestRunResult result = null;
        TestCase testCase = null;
        Project project;

        if (request.getTestRunResultId() != null) {
            result = testRunResultRepository.findDetailedById(request.getTestRunResultId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Run result not found: " + request.getTestRunResultId()));
            projectAccessService.requireProjectAccess(result.getTestRun().getProject().getId());
            if (result.getStatus() != ResultStatus.FAIL) {
                throw new BusinessException("Bugs can only be created from a failed result.");
            }
            var existing = bugRepository.findByTestRunResultId(result.getId());
            if (existing.isPresent()) {
                return get(existing.get().getId());
            }
            project = result.getTestRun().getProject();
            testCase = result.getTestCase();
            if (request.getTestCaseId() != null && !request.getTestCaseId().equals(testCase.getId())) {
                throw new BusinessException("testCaseId does not match the failed result's test case.");
            }
        } else {
            testCase = testCaseRepository.findById(request.getTestCaseId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Test case not found: " + request.getTestCaseId()));
            project = projectAccessService.requireProjectAccess(testCase.getProject().getId());
        }

        String steps = blankToNull(request.getStepsToReproduce());
        String expected = blankToNull(request.getExpectedResult());
        String actual = blankToNull(request.getActualResult());
        if (steps == null && testCase != null) {
            steps = testCase.getSteps();
        }
        if (expected == null && testCase != null) {
            expected = testCase.getExpectedResult();
        }
        if (actual == null && result != null) {
            actual = result.getActualResult();
        }

        Bug bug = new Bug(
                project,
                result,
                testCase,
                null,
                request.getTitle().trim(),
                blankToNull(request.getDescription()),
                steps,
                expected,
                actual,
                request.getSeverity(),
                request.getPriority(),
                blankToNull(request.getEnvironmentNotes()),
                user
        );
        bug.assignPublicId(allocatePublicId());
        bug.setScreenshotPath(blankToNull(request.getScreenshotPath()));
        Bug saved = bugRepository.save(bug);
        recordHistory(saved, user, "status", null, BugStatus.OPEN.name());
        return get(saved.getId());
    }

    public BugResponse update(Long id, UpdateBugRequest request) {
        Bug bug = requireReporterBug(id);
        User actor = projectAccessService.requireCurrentUser();
        if (request.getSeverity() == null) {
            throw new BusinessException("Severity is required.");
        }
        if (request.getPriority() == null) {
            throw new BusinessException("Priority is required.");
        }
        bug.setTitle(request.getTitle().trim());
        bug.setDescription(blankToNull(request.getDescription()));
        bug.setStepsToReproduce(blankToNull(request.getStepsToReproduce()));
        bug.setExpectedResult(blankToNull(request.getExpectedResult()));
        bug.setActualResult(blankToNull(request.getActualResult()));
        recordIfChanged(bug, actor, "severity",
                bug.getSeverity() == null ? null : bug.getSeverity().name(),
                request.getSeverity().name());
        bug.setSeverity(request.getSeverity());
        recordIfChanged(bug, actor, "priority",
                bug.getPriority() == null ? null : bug.getPriority().name(),
                request.getPriority().name());
        bug.setPriority(request.getPriority());
        bug.setEnvironmentNotes(blankToNull(request.getEnvironmentNotes()));
        bug.setScreenshotPath(blankToNull(request.getScreenshotPath()));
        return get(id);
    }

    public BugResponse updateAssignments(Long id, UpdateBugAssignmentsRequest request) {
        Bug bug = requireReporterBug(id);
        User actor = projectAccessService.requireCurrentUser();
        Project project = bug.getProject();

        User newDev = resolveProjectPerson(project, request.getAssignedDeveloperUserId());
        recordIfChanged(bug, actor, "assignedDeveloper",
                personLabel(bug.getAssignedDeveloper()), personLabel(newDev));
        bug.setAssignedDeveloper(newDev);

        User newTester = resolveProjectPerson(project, request.getAssignedTesterUserId());
        recordIfChanged(bug, actor, "assignedTester",
                personLabel(bug.getAssignedTester()), personLabel(newTester));
        bug.setAssignedTester(newTester);

        Set<User> cc = new LinkedHashSet<>();
        if (request.getCcUserIds() != null) {
            for (Long userId : request.getCcUserIds()) {
                if (userId == null) {
                    continue;
                }
                User person = resolveProjectPerson(project, userId);
                if (person != null) {
                    cc.add(person);
                }
            }
        }
        String oldCc = ccLabel(bug.getCcUsers());
        bug.setCcUsers(cc);
        recordIfChanged(bug, actor, "cc", oldCc, ccLabel(cc));
        return get(id);
    }

    public BugResponse addComment(Long bugId, CreateBugCommentRequest request) {
        Bug bug = requireAccessibleBug(bugId);
        User author = projectAccessService.requireCurrentUser();
        BugComment parent = null;
        if (request.getParentCommentId() != null) {
            parent = bugCommentRepository.findDetailedById(request.getParentCommentId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Parent comment not found: " + request.getParentCommentId()));
            if (!parent.getBug().getId().equals(bug.getId())) {
                throw new BusinessException("Parent comment does not belong to this bug.");
            }
        }
        BugComment comment = bugCommentRepository.save(
                new BugComment(bug, author, request.getBody(), parent));
        bug.getComments().add(comment);
        if (parent != null) {
            notifyParentAuthorOfReply(bug, parent, comment, author);
        }
        return get(bugId);
    }

    public BugResponse updateComment(Long bugId, Long commentId, CreateBugCommentRequest request) {
        Bug bug = requireAccessibleBug(bugId);
        User current = projectAccessService.requireCurrentUser();
        BugComment comment = bugCommentRepository.findDetailedById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found: " + commentId));
        if (!comment.getBug().getId().equals(bug.getId())) {
            throw new BusinessException("Comment does not belong to this bug.");
        }
        if (!current.getId().equals(comment.getAuthor().getId())) {
            throw new ForbiddenException("Only the comment author can edit this comment.");
        }
        // Replies keep their parent; body-only update (ignore parentCommentId on edit).
        comment.updateBody(request.getBody());
        return get(bugId);
    }

    public BugResponse deleteComment(Long bugId, Long commentId) {
        Bug bug = requireAccessibleBug(bugId);
        User current = projectAccessService.requireCurrentUser();
        BugComment comment = bugCommentRepository.findDetailedById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found: " + commentId));
        if (!comment.getBug().getId().equals(bug.getId())) {
            throw new BusinessException("Comment does not belong to this bug.");
        }
        if (!current.getId().equals(comment.getAuthor().getId())) {
            throw new ForbiddenException("Only the comment author can delete this comment.");
        }
        bug.getComments().removeIf(c -> c.getId().equals(commentId));
        bugCommentRepository.delete(comment);
        return get(bugId);
    }

    @Transactional(readOnly = true)
    public List<BugCommentNotificationResponse> listCommentNotifications(Long bugId) {
        User current = projectAccessService.requireCurrentUser();
        if (bugId != null) {
            requireAccessibleBug(bugId);
            return bugCommentNotificationRepository
                    .findDetailedByRecipientIdAndBugId(current.getId(), bugId)
                    .stream()
                    .map(BugCommentNotificationResponse::from)
                    .toList();
        }
        return bugCommentNotificationRepository.findDetailedByRecipientId(current.getId()).stream()
                .map(BugCommentNotificationResponse::from)
                .toList();
    }

    public BugCommentNotificationResponse markCommentNotificationRead(Long notificationId) {
        User current = projectAccessService.requireCurrentUser();
        BugCommentNotification notification = bugCommentNotificationRepository.findDetailedById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Notification not found: " + notificationId));
        if (!notification.getRecipient().getId().equals(current.getId())) {
            throw new ForbiddenException("You can only mark your own notifications as read.");
        }
        notification.markRead();
        return BugCommentNotificationResponse.from(notification);
    }

    public BugResponse createSubtask(Long parentId, CreateSubtaskRequest request) {
        Bug parent = requireReporterBug(parentId);
        User user = projectAccessService.requireCurrentUser();
        Bug child = new Bug(
                parent.getProject(),
                null,
                parent.getTestCase(),
                parent,
                request.getTitle().trim(),
                blankToNull(request.getDescription()),
                null,
                null,
                null,
                request.getSeverity(),
                request.getPriority(),
                null,
                user
        );
        child.assignPublicId(allocatePublicId());
        Bug saved = bugRepository.save(child);
        recordHistory(parent, user, "subtask", null, saved.getPublicId());
        recordHistory(saved, user, "status", null, BugStatus.OPEN.name());
        return get(saved.getId());
    }

    public BugResponse linkBug(Long fromId, CreateBugLinkRequest request) {
        Bug from = requireReporterBug(fromId);
        User actor = projectAccessService.requireCurrentUser();
        Bug to = requireAccessibleBug(request.getToBugId());
        if (!from.getProject().getId().equals(to.getProject().getId())) {
            throw new BusinessException("Linked bugs must belong to the same project.");
        }
        String type = request.getLinkType() == null || request.getLinkType().isBlank()
                ? BugLink.TYPE_RELATED
                : request.getLinkType().trim().toUpperCase();
        if (bugLinkRepository.findByFromBugIdAndToBugIdAndLinkType(from.getId(), to.getId(), type).isPresent()) {
            return get(fromId);
        }
        BugLink link = bugLinkRepository.save(new BugLink(from, to, type));
        from.getOutgoingLinks().add(link);
        recordHistory(from, actor, "link", null, to.getPublicId() + " (" + type + ")");
        return get(fromId);
    }

    public BugAttachmentResponse addAttachment(Long bugId, MultipartFile file) {
        Bug bug = requireReporterBug(bugId);
        User uploader = projectAccessService.requireCurrentUser();
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Choose a file to attach.");
        }
        String original = file.getOriginalFilename();
        if (original == null || original.isBlank()) {
            original = "attachment.bin";
        }
        original = Path.of(original).getFileName().toString();
        try {
            Path bugDir = attachmentsDir.resolve(String.valueOf(bugId));
            Files.createDirectories(bugDir);
            String storedName = UUID.randomUUID() + "_" + original;
            Path dest = bugDir.resolve(storedName);
            file.transferTo(dest);
            BugAttachment attachment = bugAttachmentRepository.save(
                    new BugAttachment(bug, original, dest.toAbsolutePath().toString(), uploader));
            recordHistory(bug, uploader, "attachment", null, original);
            return BugAttachmentResponse.from(attachment);
        } catch (IOException ex) {
            throw new BusinessException("Could not store attachment: " + ex.getMessage());
        }
    }

    public void deleteAttachment(Long bugId, Long attachmentId) {
        Bug bug = requireReporterBug(bugId);
        User actor = projectAccessService.requireCurrentUser();
        BugAttachment attachment = bugAttachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment not found: " + attachmentId));
        if (!attachment.getBug().getId().equals(bug.getId())) {
            throw new BusinessException("Attachment does not belong to this bug.");
        }
        String name = attachment.getFileName();
        try {
            Files.deleteIfExists(Path.of(attachment.getStoragePath()));
        } catch (IOException ignored) {
            // metadata still removed
        }
        bugAttachmentRepository.delete(attachment);
        recordHistory(bug, actor, "attachment", name, null);
    }

    @Transactional(readOnly = true)
    public List<BugResponse> listByProject(Long projectId, BugStatus status) {
        projectAccessService.requireProjectAccess(projectId);
        List<Bug> bugs = status == null
                ? bugRepository.findByProjectIdOrderByCreatedAtDesc(projectId)
                : bugRepository.findByProjectIdAndStatusOrderByCreatedAtDesc(projectId, status);
        return bugs.stream().map(b -> get(b.getId())).toList();
    }

    @Transactional(readOnly = true)
    public List<BugSummaryResponse> listByTestCase(Long testCaseId) {
        TestCase testCase = testCaseRepository.findById(testCaseId)
                .orElseThrow(() -> new ResourceNotFoundException("Test case not found: " + testCaseId));
        projectAccessService.requireProjectAccess(testCase.getProject().getId());
        return bugRepository.findByTestCaseIdOrderByCreatedAtDesc(testCaseId).stream()
                .map(BugSummaryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<Long, List<BugSummaryResponse>> summariesByTestCaseIds(List<Long> testCaseIds) {
        if (testCaseIds == null || testCaseIds.isEmpty()) {
            return Map.of();
        }
        return bugRepository.findByTestCaseIdInOrderByCreatedAtDesc(testCaseIds).stream()
                .collect(Collectors.groupingBy(
                        b -> b.getTestCase().getId(),
                        Collectors.mapping(BugSummaryResponse::from, Collectors.toList())
                ));
    }

    @Transactional(readOnly = true)
    public BugResponse get(Long id) {
        Bug bug = requireAccessibleBug(id);
        // Touch lazy duplicateOf so response can include original Bug ID.
        if (bug.getDuplicateOf() != null) {
            bug.getDuplicateOf().getPublicId();
        }
        User current = projectAccessService.requireCurrentUser();
        return BugResponse.from(
                bug,
                bugRetestRepository.findByBugIdOrderByCreatedAtAscIdAsc(id),
                bugCommentRepository.findDetailedByBugId(id),
                bugHistoryRepository.findDetailedByBugId(id),
                bugAttachmentRepository.findByBugIdOrderByCreatedAtAscIdAsc(id),
                bugLinkRepository.findDetailedByFromBugId(id),
                bug.getSubtasks(),
                current.getId(),
                canEditBug(bug, current)
        );
    }

    public BugResponse updateStatus(Long id, BugStatus status, String closeComment) {
        return updateStatus(id, status, closeComment, null);
    }

    public BugResponse updateStatus(Long id, BugStatus status, String closeComment, String originalBugPublicId) {
        Bug bug = requireReporterBug(id);
        User actor = projectAccessService.requireCurrentUser();
        if (status == BugStatus.CLOSED) {
            return closeWithComment(bug, actor, closeComment);
        }
        String old = bug.getStatus().name();
        if (status == BugStatus.DUPLICATE) {
            Bug original = resolveOriginalBug(bug, originalBugPublicId);
            bug.markDuplicate(original);
            ensureDuplicateLink(bug, original, actor);
            recordIfChanged(bug, actor, "status", old, BugStatus.DUPLICATE.name());
            recordIfChanged(bug, actor, "duplicateOf", null, original.getPublicId());
            return get(id);
        }
        bug.applyTicketStatus(status);
        recordIfChanged(bug, actor, "status", old, bug.getStatus().name());
        return get(id);
    }

    private Bug resolveOriginalBug(Bug duplicate, String originalBugPublicId) {
        if (originalBugPublicId == null || originalBugPublicId.isBlank()) {
            throw new BusinessException(
                    "Original Bug ID is required when status is Duplicate (e.g. BUG-000001).");
        }
        String key = originalBugPublicId.trim().toUpperCase();
        Bug original = bugRepository.findByPublicId(key)
                .or(() -> {
                    String digits = key.replaceAll("[^0-9]", "");
                    if (digits.isBlank()) {
                        return java.util.Optional.empty();
                    }
                    try {
                        return bugRepository.findByPublicIdNumber(Long.parseLong(digits));
                    } catch (NumberFormatException ex) {
                        return java.util.Optional.empty();
                    }
                })
                .orElseThrow(() -> new BusinessException(
                        "Original bug not found: " + originalBugPublicId.trim()));
        if (!duplicate.getProject().getId().equals(original.getProject().getId())) {
            throw new BusinessException("Original bug must belong to the same project.");
        }
        if (duplicate.getId() != null && duplicate.getId().equals(original.getId())) {
            throw new BusinessException("A bug cannot be marked as a duplicate of itself.");
        }
        return original;
    }

    private void ensureDuplicateLink(Bug from, Bug to, User actor) {
        if (bugLinkRepository.findByFromBugIdAndToBugIdAndLinkType(
                from.getId(), to.getId(), BugLink.TYPE_DUPLICATE).isPresent()) {
            return;
        }
        BugLink link = bugLinkRepository.save(new BugLink(from, to, BugLink.TYPE_DUPLICATE));
        from.getOutgoingLinks().add(link);
        recordHistory(from, actor, "link", null, to.getPublicId() + " (DUPLICATE)");
    }

    public BugResponse addRetest(Long bugId, CreateRetestRequest request) {
        Bug bug = requireAccessibleBug(bugId);
        User user = projectAccessService.requireCurrentUser();
        if (request.getOutcome() != ResultStatus.PASS
                && request.getOutcome() != ResultStatus.FAIL
                && request.getOutcome() != ResultStatus.BLOCKED) {
            throw new BusinessException("Retest outcome must be PASS, FAIL, or BLOCKED.");
        }
        BugRetest retest = bugRetestRepository.save(new BugRetest(
                bug,
                request.getBuildVersion().trim(),
                request.getActualResult().trim(),
                request.getOutcome(),
                blankToNull(request.getNotes()),
                user
        ));
        String oldStatus = bug.getStatus().name();
        if (retest.getOutcome() == ResultStatus.PASS) {
            bug.markResolved();
        } else if (bug.getStatus() == BugStatus.CLOSED || bug.getStatus() == BugStatus.RESOLVED) {
            bug.reopen();
        } else {
            bug.markInProgress();
        }
        recordIfChanged(bug, user, "status", oldStatus, bug.getStatus().name());
        return get(bugId);
    }

    public BugResponse closeAfterPass(Long bugId, String closeComment) {
        Bug bug = requireReporterBug(bugId);
        User actor = projectAccessService.requireCurrentUser();
        boolean hasPass = bugRetestRepository.findByBugIdOrderByCreatedAtAscIdAsc(bugId).stream()
                .anyMatch(r -> r.getOutcome() == ResultStatus.PASS);
        if (!hasPass
                && bug.getStatus() != BugStatus.RESOLVED
                && bug.getStatus() != BugStatus.READY_FOR_RETEST) {
            throw new BusinessException("Record a passing retest (or mark ready for retest) before closing.");
        }
        return closeWithComment(bug, actor, closeComment);
    }

    private BugResponse closeWithComment(Bug bug, User actor, String closeComment) {
        String reason = closeComment == null ? "" : closeComment.trim();
        if (reason.isBlank()) {
            throw new BusinessException(
                    "A close comment is required so the developer knows why this bug was closed.");
        }
        if (bug.getStatus() == BugStatus.CLOSED) {
            throw new BusinessException("Bug is already closed.");
        }
        BugComment comment = bugCommentRepository.save(new BugComment(
                bug, actor, "Closed: " + reason));
        bug.getComments().add(comment);
        String old = bug.getStatus().name();
        bug.close();
        recordIfChanged(bug, actor, "status", old, bug.getStatus().name());
        return get(bug.getId());
    }

    @Transactional(readOnly = true)
    public List<RunReportDocument.BugLine> bugLinesForRun(Long runId) {
        List<RunReportDocument.BugLine> lines = new ArrayList<>();
        for (TestRunResult result : testRunResultRepository.findByTestRunIdOrderBySortOrderAscIdAsc(runId)) {
            bugRepository.findByTestRunResultId(result.getId()).ifPresent(bug ->
                    lines.add(new RunReportDocument.BugLine(
                            bug.getId(),
                            bug.getPublicId(),
                            bug.getTitle(),
                            bug.getSeverity().name(),
                            bug.getStatus().name()
                    )));
        }
        return lines;
    }

    @Transactional(readOnly = true)
    public List<RunReportDocument.RetestLine> retestLinesForRun(Long runId) {
        List<RunReportDocument.RetestLine> lines = new ArrayList<>();
        for (TestRunResult result : testRunResultRepository.findByTestRunIdOrderBySortOrderAscIdAsc(runId)) {
            bugRepository.findByTestRunResultId(result.getId()).ifPresent(bug -> {
                for (BugRetest retest : bugRetestRepository.findByBugIdOrderByCreatedAtAscIdAsc(bug.getId())) {
                    lines.add(new RunReportDocument.RetestLine(
                            bug.getId(),
                            bug.getTitle(),
                            retest.getBuildVersion(),
                            retest.getOutcome().name(),
                            retest.getActualResult(),
                            FMT.format(retest.getCreatedAt())
                    ));
                }
            });
        }
        return lines;
    }

    /**
     * Pessimistic lock on the single sequence row so concurrent creates get unique IDs.
     * Sequence only increments — never decremented on delete. Format: BUG-%06d.
     */
    private String allocatePublicId() {
        BugIdSequence sequence = bugIdSequenceRepository.lockSequence()
                .orElseThrow(() -> new BusinessException("Bug ID sequence is not initialized."));
        long value = sequence.allocateNext();
        return formatPublicId(value);
    }

    public static String formatPublicId(long value) {
        if (value < 1) {
            throw new BusinessException("Invalid bug sequence value.");
        }
        return String.format("BUG-%06d", value);
    }

    private User resolveProjectPerson(Project project, Long userId) {
        if (userId == null) {
            return null;
        }
        User user = userService.findUser(userId);
        boolean isOwner = project.getCreatedBy().getId().equals(userId);
        boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(project.getId(), userId);
        if (!isOwner && !isMember) {
            throw new BusinessException("User is not a member of this project: " + userId);
        }
        if (!user.isActive()) {
            throw new BusinessException("User is inactive: " + userId);
        }
        return user;
    }

    private Bug requireAccessibleBug(Long id) {
        Bug bug = bugRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bug not found: " + id));
        projectAccessService.requireProjectAccess(bug.getProject().getId());
        return bug;
    }

    /**
     * Reporter, assigned tester, or any project developer may edit / change status (incl. Duplicate).
     * Developers need this to correct tester mistakes and keep tickets accurate.
     */
    private Bug requireReporterBug(Long id) {
        Bug bug = requireAccessibleBug(id);
        User current = projectAccessService.requireCurrentUser();
        if (!canEditBug(bug, current)) {
            throw new ForbiddenException(
                    "Only the creator, the assigned tester, or a project developer can edit or change status.");
        }
        return bug;
    }

    private boolean canEditBug(Bug bug, User current) {
        if (current == null) {
            return false;
        }
        if (projectAccessService.isDeveloper(current)) {
            return true;
        }
        Long reporterId = bug.getReportedBy() != null
                ? bug.getReportedBy().getId()
                : (bug.getCreatedBy() != null ? bug.getCreatedBy().getId() : null);
        if (reporterId != null && current.getId().equals(reporterId)) {
            return true;
        }
        Long assignedTesterId = bug.getAssignedTester() != null ? bug.getAssignedTester().getId() : null;
        return assignedTesterId != null && current.getId().equals(assignedTesterId);
    }

    private void notifyParentAuthorOfReply(
            Bug bug,
            BugComment parent,
            BugComment reply,
            User replier
    ) {
        User recipient = parent.getAuthor();
        if (recipient == null || recipient.getId().equals(replier.getId())) {
            return;
        }
        String replierName = blankToNull(replier.getFullName());
        if (replierName == null) {
            replierName = replier.getUsername();
        }
        String bugLabel = bug.getPublicId() == null ? ("#" + bug.getId()) : bug.getPublicId();
        String message = replierName + " replied to your comment on " + bugLabel + ".";
        bugCommentNotificationRepository.save(
                new BugCommentNotification(recipient, bug, reply, parent, message));
        String email = recipient.getEmail();
        if (email != null && !email.isBlank()) {
            String mailBody = message
                    + "\n\nYour comment:\n"
                    + truncate(parent.getBody(), 400)
                    + "\n\nReply from " + replierName + ":\n"
                    + truncate(reply.getBody(), 400)
                    + "\n\nOpen the bug ticket in AI TestPro to continue the conversation.";
            try {
                appMailService.send(email, "Reply on " + bugLabel, mailBody);
            } catch (Exception ignored) {
                // In-app notification already stored; mail is best-effort.
            }
        }
    }

    private static String truncate(String text, int max) {
        if (text == null) {
            return "";
        }
        String t = text.trim();
        return t.length() <= max ? t : t.substring(0, max) + "…";
    }

    private void recordIfChanged(Bug bug, User actor, String field, String oldValue, String newValue) {
        if (Objects.equals(nullToEmpty(oldValue), nullToEmpty(newValue))) {
            return;
        }
        recordHistory(bug, actor, field, oldValue, newValue);
    }

    private void recordHistory(Bug bug, User actor, String field, String oldValue, String newValue) {
        BugHistoryEntry entry = bugHistoryRepository.save(
                new BugHistoryEntry(bug, actor, field, oldValue, newValue));
        bug.getHistory().add(entry);
    }

    private static String personLabel(User user) {
        if (user == null) {
            return null;
        }
        String name = user.getFullName();
        if (name == null || name.isBlank()) {
            name = user.getUsername();
        }
        return name + " (#" + user.getId() + ")";
    }

    private static String ccLabel(Set<User> users) {
        if (users == null || users.isEmpty()) {
            return null;
        }
        return users.stream()
                .sorted((a, b) -> Long.compare(a.getId(), b.getId()))
                .map(BugService::personLabel)
                .collect(Collectors.joining(", "));
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
