package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.DailyReportAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DailyReportAttachmentRepository extends JpaRepository<DailyReportAttachment, Long> {

    List<DailyReportAttachment> findByReportIdOrderByIdAsc(Long reportId);

    Optional<DailyReportAttachment> findByIdAndReportId(Long id, Long reportId);
}
