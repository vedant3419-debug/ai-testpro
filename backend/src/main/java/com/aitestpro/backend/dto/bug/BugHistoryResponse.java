package com.aitestpro.backend.dto.bug;

import com.aitestpro.backend.domain.BugHistoryEntry;
import com.aitestpro.backend.domain.enums.UserRole;

import java.time.Instant;

public class BugHistoryResponse {

    private final Long id;
    private final String actorName;
    private final UserRole actorRole;
    private final String fieldName;
    private final String oldValue;
    private final String newValue;
    private final Instant createdAt;

    public BugHistoryResponse(
            Long id,
            String actorName,
            UserRole actorRole,
            String fieldName,
            String oldValue,
            String newValue,
            Instant createdAt
    ) {
        this.id = id;
        this.actorName = actorName;
        this.actorRole = actorRole;
        this.fieldName = fieldName;
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.createdAt = createdAt;
    }

    public static BugHistoryResponse from(BugHistoryEntry entry) {
        var actor = entry.getActor();
        String name = actor.getFullName();
        if (name == null || name.isBlank()) {
            name = actor.getUsername();
        }
        return new BugHistoryResponse(
                entry.getId(),
                name,
                actor.getRole(),
                entry.getFieldName(),
                entry.getOldValue(),
                entry.getNewValue(),
                entry.getCreatedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public String getActorName() {
        return actorName;
    }

    public UserRole getActorRole() {
        return actorRole;
    }

    public String getFieldName() {
        return fieldName;
    }

    public String getOldValue() {
        return oldValue;
    }

    public String getNewValue() {
        return newValue;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
