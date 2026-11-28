package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.ReportAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportAuditLogRepository extends JpaRepository<ReportAuditLog, Long> {
}
