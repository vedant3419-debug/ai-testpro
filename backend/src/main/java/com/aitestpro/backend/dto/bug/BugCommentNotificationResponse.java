package com.aitestpro.backend.dto.bug;

import com.aitestpro.backend.domain.BugCommentNotification;

import java.time.Instant;

public class BugCommentNotificationResponse {

    private final Long id;
    private final Long bugId;
    private final String bugPublicId;
    private final Long replyCommentId;
    private final Long parentCommentId;
    private final String replierName;
    private final String message;
    private final boolean unread;
    private final Instant createdAt;

    public BugCommentNotificationResponse(
            Long id,
            Long bugId,
            String bugPublicId,
            Long replyCommentId,
            Long parentCommentId,
            String replierName,
            String message,
            boolean unread,
            Instant createdAt
    ) {
        this.id = id;
        this.bugId = bugId;
        this.bugPublicId = bugPublicId;
        this.replyCommentId = replyCommentId;
        this.parentCommentId = parentCommentId;
        this.replierName = replierName;
        this.message = message;
        this.unread = unread;
        this.createdAt = createdAt;
    }

    public static BugCommentNotificationResponse from(BugCommentNotification n) {
        String replier = n.getReplyComment().getAuthor().getFullName();
        if (replier == null || replier.isBlank()) {
            replier = n.getReplyComment().getAuthor().getUsername();
        }
        return new BugCommentNotificationResponse(
                n.getId(),
                n.getBug().getId(),
                n.getBug().getPublicId(),
                n.getReplyComment().getId(),
                n.getParentComment().getId(),
                replier,
                n.getMessage(),
                n.isUnread(),
                n.getCreatedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public Long getBugId() {
        return bugId;
    }

    public String getBugPublicId() {
        return bugPublicId;
    }

    public Long getReplyCommentId() {
        return replyCommentId;
    }

    public Long getParentCommentId() {
        return parentCommentId;
    }

    public String getReplierName() {
        return replierName;
    }

    public String getMessage() {
        return message;
    }

    public boolean isUnread() {
        return unread;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
