package com.aitestpro.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "daily_report_shares")
public class DailyReportShare extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "report_id", nullable = false)
    private DailyReport report;

    @Column(name = "client_name", nullable = false, length = 120)
    private String clientName;

    @Column(name = "client_email", nullable = false, length = 200)
    private String clientEmail;

    @Column(nullable = false, length = 250)
    private String subject;

    @Column(name = "message_body", columnDefinition = "TEXT")
    private String messageBody;

    @Column(name = "delivery_status", nullable = false, length = 40)
    private String deliveryStatus = "PENDING";

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shared_by_id", nullable = false)
    private User sharedBy;

    @Column(name = "shared_at", nullable = false)
    private Instant sharedAt = Instant.now();

    protected DailyReportShare() {
    }

    public DailyReportShare(
            DailyReport report,
            String clientName,
            String clientEmail,
            String subject,
            String messageBody,
            User sharedBy
    ) {
        this.report = report;
        this.clientName = clientName;
        this.clientEmail = clientEmail;
        this.subject = subject;
        this.messageBody = messageBody;
        this.sharedBy = sharedBy;
        this.sharedAt = Instant.now();
    }

    public DailyReport getReport() {
        return report;
    }

    public String getClientName() {
        return clientName;
    }

    public String getClientEmail() {
        return clientEmail;
    }

    public String getSubject() {
        return subject;
    }

    public String getMessageBody() {
        return messageBody;
    }

    public String getDeliveryStatus() {
        return deliveryStatus;
    }

    public void setDeliveryStatus(String deliveryStatus) {
        this.deliveryStatus = deliveryStatus;
    }

    public User getSharedBy() {
        return sharedBy;
    }

    public Instant getSharedAt() {
        return sharedAt;
    }
}
