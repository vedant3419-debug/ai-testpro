package com.aitestpro.backend.domain;

import com.aitestpro.backend.common.BusinessException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "bug_comments")
public class BugComment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bug_id", nullable = false)
    private Bug bug;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_user_id", nullable = false)
    private User author;

    /** Null for top-level comments; set for replies (including replies-to-replies). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_comment_id")
    private BugComment parent;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(nullable = false)
    private boolean edited = false;

    @Column(name = "edited_at")
    private Instant editedAt;

    protected BugComment() {
    }

    public BugComment(Bug bug, User author, String body) {
        this(bug, author, body, null);
    }

    public BugComment(Bug bug, User author, String body, BugComment parent) {
        this.bug = bug;
        this.author = author;
        this.parent = parent;
        if (body == null || body.isBlank()) {
            throw new BusinessException("Comment body is required.");
        }
        this.body = body.trim();
    }

    public Bug getBug() {
        return bug;
    }

    public User getAuthor() {
        return author;
    }

    public BugComment getParent() {
        return parent;
    }

    public String getBody() {
        return body;
    }

    public boolean isEdited() {
        return edited;
    }

    public Instant getEditedAt() {
        return editedAt;
    }

    public void updateBody(String newBody) {
        if (newBody == null || newBody.isBlank()) {
            throw new BusinessException("Comment body is required.");
        }
        String trimmed = newBody.trim();
        if (trimmed.equals(this.body)) {
            return;
        }
        this.body = trimmed;
        this.edited = true;
        this.editedAt = Instant.now();
    }
}
