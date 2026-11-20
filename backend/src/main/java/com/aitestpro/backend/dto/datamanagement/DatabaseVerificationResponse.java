package com.aitestpro.backend.dto.datamanagement;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public class DatabaseVerificationResponse {

    private final boolean connected;
    private final String databaseName;
    private final String connectionStatus;
    private final List<String> tables;
    private final Map<String, Long> recordCounts;
    private final String lastSuccessfulOperation;
    private final Instant lastSuccessfulOperationAt;
    private final String lastDatabaseError;
    private final Instant checkedAt;

    public DatabaseVerificationResponse(
            boolean connected,
            String databaseName,
            String connectionStatus,
            List<String> tables,
            Map<String, Long> recordCounts,
            String lastSuccessfulOperation,
            Instant lastSuccessfulOperationAt,
            String lastDatabaseError,
            Instant checkedAt
    ) {
        this.connected = connected;
        this.databaseName = databaseName;
        this.connectionStatus = connectionStatus;
        this.tables = tables;
        this.recordCounts = recordCounts;
        this.lastSuccessfulOperation = lastSuccessfulOperation;
        this.lastSuccessfulOperationAt = lastSuccessfulOperationAt;
        this.lastDatabaseError = lastDatabaseError;
        this.checkedAt = checkedAt;
    }

    public boolean isConnected() {
        return connected;
    }

    public String getDatabaseName() {
        return databaseName;
    }

    public String getConnectionStatus() {
        return connectionStatus;
    }

    public List<String> getTables() {
        return tables;
    }

    public Map<String, Long> getRecordCounts() {
        return recordCounts;
    }

    public String getLastSuccessfulOperation() {
        return lastSuccessfulOperation;
    }

    public Instant getLastSuccessfulOperationAt() {
        return lastSuccessfulOperationAt;
    }

    public String getLastDatabaseError() {
        return lastDatabaseError;
    }

    public Instant getCheckedAt() {
        return checkedAt;
    }
}
