package com.aitestpro.backend.controller;

import com.aitestpro.backend.domain.enums.BugStatus;
import com.aitestpro.backend.dto.bug.BugAttachmentResponse;
import com.aitestpro.backend.dto.bug.BugResponse;
import com.aitestpro.backend.dto.bug.BugSummaryResponse;
import com.aitestpro.backend.dto.bug.CreateBugCommentRequest;
import com.aitestpro.backend.dto.bug.CreateBugLinkRequest;
import com.aitestpro.backend.dto.bug.CreateBugRequest;
import com.aitestpro.backend.dto.bug.CreateRetestRequest;
import com.aitestpro.backend.dto.bug.CreateSubtaskRequest;
import com.aitestpro.backend.dto.bug.UpdateBugAssignmentsRequest;
import com.aitestpro.backend.dto.bug.UpdateBugRequest;
import com.aitestpro.backend.service.BugService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bugs")
public class BugController {

    private final BugService bugService;

    public BugController(BugService bugService) {
        this.bugService = bugService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BugResponse create(@Valid @RequestBody CreateBugRequest request) {
        return bugService.create(request);
    }

    @PutMapping("/{id}")
    public BugResponse update(@PathVariable Long id, @Valid @RequestBody UpdateBugRequest request) {
        return bugService.update(id, request);
    }

    @PutMapping("/{id}/assignments")
    public BugResponse updateAssignments(
            @PathVariable Long id,
            @Valid @RequestBody UpdateBugAssignmentsRequest request
    ) {
        return bugService.updateAssignments(id, request);
    }

    @PostMapping("/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public BugResponse addComment(
            @PathVariable Long id,
            @Valid @RequestBody CreateBugCommentRequest request
    ) {
        return bugService.addComment(id, request);
    }

    @PutMapping("/{id}/comments/{commentId}")
    public BugResponse updateComment(
            @PathVariable Long id,
            @PathVariable Long commentId,
            @Valid @RequestBody CreateBugCommentRequest request
    ) {
        return bugService.updateComment(id, commentId, request);
    }

    @DeleteMapping("/{id}/comments/{commentId}")
    public BugResponse deleteComment(
            @PathVariable Long id,
            @PathVariable Long commentId
    ) {
        return bugService.deleteComment(id, commentId);
    }

    @PostMapping("/{id}/subtasks")
    @ResponseStatus(HttpStatus.CREATED)
    public BugResponse createSubtask(
            @PathVariable Long id,
            @Valid @RequestBody CreateSubtaskRequest request
    ) {
        return bugService.createSubtask(id, request);
    }

    @PostMapping("/{id}/links")
    @ResponseStatus(HttpStatus.CREATED)
    public BugResponse linkBug(
            @PathVariable Long id,
            @Valid @RequestBody CreateBugLinkRequest request
    ) {
        return bugService.linkBug(id, request);
    }

    @PostMapping(value = "/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public BugAttachmentResponse addAttachment(
            @PathVariable Long id,
            @RequestPart("file") MultipartFile file
    ) {
        return bugService.addAttachment(id, file);
    }

    @DeleteMapping("/{id}/attachments/{attachmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAttachment(@PathVariable Long id, @PathVariable Long attachmentId) {
        bugService.deleteAttachment(id, attachmentId);
    }

    @GetMapping
    public List<BugResponse> list(
            @RequestParam Long projectId,
            @RequestParam(required = false) BugStatus status
    ) {
        return bugService.listByProject(projectId, status);
    }

    @GetMapping("/by-test-case/{testCaseId}")
    public List<BugSummaryResponse> listByTestCase(@PathVariable Long testCaseId) {
        return bugService.listByTestCase(testCaseId);
    }

    @GetMapping("/{id}")
    public BugResponse get(@PathVariable Long id) {
        return bugService.get(id);
    }

    @PostMapping("/{id}/status")
    public BugResponse updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String rawStatus = body.get("status");
        if (rawStatus == null || rawStatus.isBlank()) {
            throw new com.aitestpro.backend.common.BusinessException("Status is required.");
        }
        BugStatus status;
        try {
            status = BugStatus.valueOf(rawStatus.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new com.aitestpro.backend.common.BusinessException(
                    "Unknown bug status: " + rawStatus
                            + ". Use OPEN, IN_PROGRESS, READY_FOR_RETEST, CLOSED, or DUPLICATE.");
        }
        String originalId = body.get("originalBugPublicId");
        if (originalId == null || originalId.isBlank()) {
            originalId = body.get("duplicateOfPublicId");
        }
        return bugService.updateStatus(id, status, body.get("comment"), originalId);
    }

    @PostMapping("/{id}/retests")
    @ResponseStatus(HttpStatus.CREATED)
    public BugResponse addRetest(@PathVariable Long id, @Valid @RequestBody CreateRetestRequest request) {
        return bugService.addRetest(id, request);
    }

    @PostMapping("/{id}/close")
    public BugResponse close(@PathVariable Long id, @Valid @RequestBody CreateBugCommentRequest request) {
        return bugService.closeAfterPass(id, request.getBody());
    }
}
