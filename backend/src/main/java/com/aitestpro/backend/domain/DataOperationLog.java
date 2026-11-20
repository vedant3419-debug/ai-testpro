package com.aitestpro.backend.domain;

import com.aitestpro.backend.domain.enums.DataOperationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "data_operations_log")
public class DataOperationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "record_type", nullable = false, length = 50)
    private String recordType;

    @Column(name = "record_id", nullable = false)
    private Long recordId;

    @Column(name = "record_name", nullable = false, length = 200)
    private String recordName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private DataOperationType operation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "performed_by_id")
    private User performedBy;

    @Column(length = 1000)
    private String details;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected DataOperationLog() {
    }

    public DataOperationLog(
            String recordType,
            Long recordId,
            String recordName,
            DataOperationType operation,
            User performedBy,
            String details
    ) {
        this.recordType = recordType;
        this.recordId = recordId;
        this.recordName = recordName;
        this.operation = operation;
        this.performedBy = performedBy;
        this.details = details;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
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

    public User getPerformedBy() {
        return performedBy;
    }

    public String getDetails() {
        return details;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
