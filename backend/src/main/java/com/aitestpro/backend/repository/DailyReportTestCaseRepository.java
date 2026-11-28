package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.DailyReportTestCase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DailyReportTestCaseRepository extends JpaRepository<DailyReportTestCase, Long> {

    List<DailyReportTestCase> findByReportIdOrderByIdAsc(Long reportId);

    Optional<DailyReportTestCase> findByReportIdAndTestCaseId(Long reportId, Long testCaseId);

    void deleteByReportIdAndId(Long reportId, Long id);
}
