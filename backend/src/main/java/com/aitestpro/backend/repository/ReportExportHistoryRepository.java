package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.ReportExportHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReportExportHistoryRepository extends JpaRepository<ReportExportHistory, Long> {

    List<ReportExportHistory> findByUserIdOrderByCreatedAtDesc(Long userId);
}
