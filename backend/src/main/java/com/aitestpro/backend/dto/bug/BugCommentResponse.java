package com.aitestpro.backend.dto.bug;

import com.aitestpro.backend.domain.BugComment;
import com.aitestpro.backend.domain.enums.UserRole;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class BugCommentResponse {

    private final Long id;
    private final Long parentCommentId;
    private final Long authorUserId;
    private final String authorName;
    private final String authorUsername;
    private final UserRole authorRole;
    private final String body;
    private final boolean edited;
    private final Instant editedAt;
    private final Instant createdAt;
    private final boolean editableByCurrentUser;
    private final boolean deletableByCurrentUser;
    private final List<BugCommentResponse> replies;

    public BugCommentResponse(
            Long id,
            Long parentCommentId,
            Long authorUserId,
            String authorName,
            String authorUsername,
            UserRole authorRole,
            String body,
            boolean edited,
            Instant editedAt,
            Instant createdAt,
            boolean editableByCurrentUser,
            boolean deletableByCurrentUser,
            List<BugCommentResponse> replies
    ) {
        this.id = id;
        this.parentCommentId = parentCommentId;
        this.authorUserId = authorUserId;
        this.authorName = authorName;
        this.authorUsername = authorUsername;
        this.authorRole = authorRole;
        this.body = body;
        this.edited = edited;
        this.editedAt = editedAt;
        this.createdAt = createdAt;
        this.editableByCurrentUser = editableByCurrentUser;
        this.deletableByCurrentUser = deletableByCurrentUser;
        this.replies = replies == null ? List.of() : List.copyOf(replies);
    }

    public static List<BugCommentResponse> treeFrom(
            List<BugComment> comments,
            Long currentUserId
    ) {
        if (comments == null || comments.isEmpty()) {
            return List.of();
        }
        Map<Long, List<BugComment>> children = new java.util.LinkedHashMap<>();
        List<BugComment> roots = new ArrayList<>();
        for (BugComment comment : comments) {
            BugComment parent = comment.getParent();
            if (parent == null) {
                roots.add(comment);
            } else {
                children.computeIfAbsent(parent.getId(), ignored -> new ArrayList<>()).add(comment);
            }
        }
        List<BugCommentResponse> tree = new ArrayList<>();
        for (BugComment root : roots) {
            tree.add(fromNode(root, currentUserId, children));
        }
        return tree;
    }

    private static BugCommentResponse fromNode(
            BugComment comment,
            Long currentUserId,
            Map<Long, List<BugComment>> children
    ) {
        List<BugCommentResponse> replyDtos = new ArrayList<>();
        List<BugComment> kids = children.getOrDefault(comment.getId(), List.of());
        for (BugComment child : kids) {
            replyDtos.add(fromNode(child, currentUserId, children));
        }
        return from(comment, currentUserId, replyDtos);
    }

    public static BugCommentResponse from(BugComment comment, Long currentUserId) {
        return from(comment, currentUserId, List.of());
    }

    public static BugCommentResponse from(
            BugComment comment,
            Long currentUserId,
            List<BugCommentResponse> replies
    ) {
        var author = comment.getAuthor();
        String name = author.getFullName();
        if (name == null || name.isBlank()) {
            name = author.getUsername();
        }
        boolean own = currentUserId != null && currentUserId.equals(author.getId());
        Long parentId = comment.getParent() == null ? null : comment.getParent().getId();
        return new BugCommentResponse(
                comment.getId(),
                parentId,
                author.getId(),
                name,
                author.getUsername(),
                author.getRole(),
                comment.getBody(),
                comment.isEdited(),
                comment.getEditedAt(),
                comment.getCreatedAt(),
                own,
                own,
                replies
        );
    }

    public Long getId() {
        return id;
    }

    public Long getParentCommentId() {
        return parentCommentId;
    }

    public Long getAuthorUserId() {
        return authorUserId;
    }

    public String getAuthorName() {
        return authorName;
    }

    public String getAuthorUsername() {
        return authorUsername;
    }

    public UserRole getAuthorRole() {
        return authorRole;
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

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isEditableByCurrentUser() {
        return editableByCurrentUser;
    }

    public boolean isDeletableByCurrentUser() {
        return deletableByCurrentUser;
    }

    public List<BugCommentResponse> getReplies() {
        return replies;
    }
}
