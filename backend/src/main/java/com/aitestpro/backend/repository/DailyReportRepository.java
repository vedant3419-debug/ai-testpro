package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.DailyReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailyReportRepository extends JpaRepository<DailyReport, Long> {

    Optional<DailyReport> findByPublicId(String publicId);

    List<DailyReport> findByProjectIdOrderByReportDateDescIdDesc(Long projectId);

    @Query("""
            select r from DailyReport r
            where (:projectId is null or r.project.id = :projectId)
              and (:testerId is null or r.tester.id = :testerId)
              and (:status is null or r.status = :status)
              and (:fromDate is null or r.reportDate >= :fromDate)
              and (:toDate is null or r.reportDate <= :toDate)
            order by r.reportDate desc, r.id desc
            """)
    List<DailyReport> search(
            @Param("projectId") Long projectId,
            @Param("testerId") Long testerId,
            @Param("status") String status,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate
    );

    Optional<DailyReport> findByProjectIdAndReportDateAndStatus(
            Long projectId,
            LocalDate reportDate,
            String status
    );

    List<DailyReport> findByProjectIdAndReportDateOrderByIdDesc(Long projectId, LocalDate reportDate);

    List<DailyReport> findByProjectIdAndReportDateInAndStatus(
            Long projectId,
            List<LocalDate> dates,
            String status
    );

    List<DailyReport> findTop10ByStatusOrderBySubmittedAtDesc(String status);
}
