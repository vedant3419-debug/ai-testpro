package com.aitestpro.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "report_audit_logs")
public class ReportAuditLog extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_id")
    private DailyReport report;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "actor_user_id", nullable = false)
    private User actor;

    @Column(nullable = false, length = 60)
    private String action;

    @Column(length = 1000)
    private String details;

    protected ReportAuditLog() {
    }

    public ReportAuditLog(DailyReport report, User actor, String action, String details) {
        this.report = report;
        this.actor = actor;
        this.action = action;
        this.details = details;
    }
}
