package com.aitestpro.backend.controller;

import com.aitestpro.backend.dto.bug.BugCommentNotificationResponse;
import com.aitestpro.backend.service.BugService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bug-comment-notifications")
public class BugCommentNotificationController {

    private final BugService bugService;

    public BugCommentNotificationController(BugService bugService) {
        this.bugService = bugService;
    }

    @GetMapping
    public List<BugCommentNotificationResponse> list(
            @RequestParam(required = false) Long bugId
    ) {
        return bugService.listCommentNotifications(bugId);
    }

    @PostMapping("/{notificationId}/read")
    public BugCommentNotificationResponse markRead(@PathVariable Long notificationId) {
        return bugService.markCommentNotificationRead(notificationId);
    }
}
