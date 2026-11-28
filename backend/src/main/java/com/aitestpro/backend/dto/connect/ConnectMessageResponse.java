package com.aitestpro.backend.dto.connect;

import java.time.Instant;

public class ConnectMessageResponse {

    private final long id;
    private final long groupId;
    private final String body;
    private final String senderName;
    private final long senderUserId;
    private final Instant createdAt;

    public ConnectMessageResponse(
            long id,
            long groupId,
            String body,
            String senderName,
            long senderUserId,
            Instant createdAt
    ) {
        this.id = id;
        this.groupId = groupId;
        this.body = body;
        this.senderName = senderName;
        this.senderUserId = senderUserId;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public long getGroupId() {
        return groupId;
    }

    public String getBody() {
        return body;
    }

    public String getSenderName() {
        return senderName;
    }

    public long getSenderUserId() {
        return senderUserId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
