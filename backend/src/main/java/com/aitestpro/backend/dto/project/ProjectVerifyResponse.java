package com.aitestpro.backend.dto.project;

import java.time.Instant;
import java.util.Map;

public class ProjectVerifyResponse {

    private final Long requestedId;
    private final boolean exists;
    private final String deletionStatus;
    private final String databaseName;
    private final String tableName;
    private final ProjectResponse record;
    private final Map<String, Long> relatedCounts;
    private final Instant verifiedAt;

    public ProjectVerifyResponse(
            Long requestedId,
            boolean exists,
            String deletionStatus,
            String databaseName,
            String tableName,
            ProjectResponse record,
            Map<String, Long> relatedCounts,
            Instant verifiedAt
    ) {
        this.requestedId = requestedId;
        this.exists = exists;
        this.deletionStatus = deletionStatus;
        this.databaseName = databaseName;
        this.tableName = tableName;
        this.record = record;
        this.relatedCounts = relatedCounts;
        this.verifiedAt = verifiedAt;
    }

    public Long getRequestedId() {
        return requestedId;
    }

    public boolean isExists() {
        return exists;
    }

    public String getDeletionStatus() {
        return deletionStatus;
    }

    public String getDatabaseName() {
        return databaseName;
    }

    public String getTableName() {
        return tableName;
    }

    public ProjectResponse getRecord() {
        return record;
    }

    public Map<String, Long> getRelatedCounts() {
        return relatedCounts;
    }

    public Instant getVerifiedAt() {
        return verifiedAt;
    }
}
