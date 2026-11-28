package com.aitestpro.backend.dto.auth;

import com.aitestpro.backend.domain.MailOutboxMessage;

import java.time.Instant;

public class MailOutboxResponse {

    private final Long id;
    private final String recipient;
    private final String subject;
    private final String body;
    private final Instant createdAt;

    public MailOutboxResponse(Long id, String recipient, String subject, String body, Instant createdAt) {
        this.id = id;
        this.recipient = recipient;
        this.subject = subject;
        this.body = body;
        this.createdAt = createdAt;
    }

    public static MailOutboxResponse from(MailOutboxMessage message) {
        return new MailOutboxResponse(
                message.getId(),
                message.getRecipient(),
                message.getSubject(),
                message.getBody(),
                message.getCreatedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public String getRecipient() {
        return recipient;
    }

    public String getSubject() {
        return subject;
    }

    public String getBody() {
        return body;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
