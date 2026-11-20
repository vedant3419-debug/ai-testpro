package com.aitestpro.backend.dto.datamanagement;

import com.aitestpro.backend.domain.DataOperationLog;
import com.aitestpro.backend.domain.enums.DataOperationType;

import java.time.Instant;

public class DataOperationLogResponse {

    private final Long id;
    private final String recordType;
    private final Long recordId;
    private final String recordName;
    private final DataOperationType operation;
    private final Long performedByUserId;
    private final String performedByUsername;
    private final String details;
    private final Instant createdAt;

    private DataOperationLogResponse(
            Long id,
            String recordType,
            Long recordId,
            String recordName,
            DataOperationType operation,
            Long performedByUserId,
            String performedByUsername,
            String details,
            Instant createdAt
    ) {
        this.id = id;
        this.recordType = recordType;
        this.recordId = recordId;
        this.recordName = recordName;
        this.operation = operation;
        this.performedByUserId = performedByUserId;
        this.performedByUsername = performedByUsername;
        this.details = details;
        this.createdAt = createdAt;
    }

    public static DataOperationLogResponse from(DataOperationLog log) {
        Long userId = log.getPerformedBy() == null ? null : log.getPerformedBy().getId();
        String username = log.getPerformedBy() == null ? null : log.getPerformedBy().getUsername();
        return new DataOperationLogResponse(
                log.getId(),
                log.getRecordType(),
                log.getRecordId(),
                log.getRecordName(),
                log.getOperation(),
                userId,
                username,
                log.getDetails(),
                log.getCreatedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public String getRecordType() {
        return recordType;
    }

    public Long getRecordId() {
        return recordId;
    }

    public String getRecordName() {
        return recordName;
    }

    public DataOperationType getOperation() {
        return operation;
    }

    public Long getPerformedByUserId() {
        return performedByUserId;
    }

    public String getPerformedByUsername() {
        return performedByUsername;
    }

    public String getDetails() {
        return details;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
