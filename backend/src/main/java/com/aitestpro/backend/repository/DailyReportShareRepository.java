package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.DailyReportShare;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DailyReportShareRepository extends JpaRepository<DailyReportShare, Long> {

    List<DailyReportShare> findByReportIdOrderBySharedAtDesc(Long reportId);
}
