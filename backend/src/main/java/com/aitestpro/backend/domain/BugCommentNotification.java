package com.aitestpro.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "bug_comment_notifications")
public class BugCommentNotification extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_user_id", nullable = false)
    private User recipient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bug_id", nullable = false)
    private Bug bug;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reply_comment_id", nullable = false)
    private BugComment replyComment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parent_comment_id", nullable = false)
    private BugComment parentComment;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(name = "read_at")
    private Instant readAt;

    protected BugCommentNotification() {
    }

    public BugCommentNotification(
            User recipient,
            Bug bug,
            BugComment replyComment,
            BugComment parentComment,
            String message
    ) {
        this.recipient = recipient;
        this.bug = bug;
        this.replyComment = replyComment;
        this.parentComment = parentComment;
        this.message = message;
    }

    public User getRecipient() {
        return recipient;
    }

    public Bug getBug() {
        return bug;
    }

    public BugComment getReplyComment() {
        return replyComment;
    }

    public BugComment getParentComment() {
        return parentComment;
    }

    public String getMessage() {
        return message;
    }

    public Instant getReadAt() {
        return readAt;
    }

    public boolean isUnread() {
        return readAt == null;
    }

    public void markRead() {
        if (readAt == null) {
            readAt = Instant.now();
        }
    }
}
