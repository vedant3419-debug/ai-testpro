package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.SavedReportFilter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavedReportFilterRepository extends JpaRepository<SavedReportFilter, Long> {

    List<SavedReportFilter> findByUserIdOrderByUpdatedAtDesc(Long userId);

    List<SavedReportFilter> findByUserIdAndReportKeyOrderByUpdatedAtDesc(Long userId, String reportKey);

    Optional<SavedReportFilter> findByIdAndUserId(Long id, Long userId);
}
