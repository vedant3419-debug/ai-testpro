package com.aitestpro.backend.dto.learn;

import java.time.Instant;

public class LearnCommentResponse {

    private final long id;
    private final String body;
    private final String authorName;
    private final long authorUserId;
    private final boolean mine;
    private final Instant createdAt;

    public LearnCommentResponse(
            long id,
            String body,
            String authorName,
            long authorUserId,
            boolean mine,
            Instant createdAt
    ) {
        this.id = id;
        this.body = body;
        this.authorName = authorName;
        this.authorUserId = authorUserId;
        this.mine = mine;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public String getBody() {
        return body;
    }

    public String getAuthorName() {
        return authorName;
    }

    public long getAuthorUserId() {
        return authorUserId;
    }

    public boolean isMine() {
        return mine;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
