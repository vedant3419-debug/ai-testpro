package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.Bug;
import com.aitestpro.backend.domain.enums.BugStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BugRepository extends JpaRepository<Bug, Long> {

    List<Bug> findByProjectIdOrderByCreatedAtDesc(Long projectId);

    List<Bug> findByProjectIdAndStatusOrderByCreatedAtDesc(Long projectId, BugStatus status);

    boolean existsByTestRunResultId(Long testRunResultId);

    Optional<Bug> findByTestRunResultId(Long testRunResultId);

    List<Bug> findByTestCaseIdOrderByCreatedAtDesc(Long testCaseId);

    List<Bug> findByTestCaseIdInOrderByCreatedAtDesc(List<Long> testCaseIds);

    Optional<Bug> findByPublicId(String publicId);

    @Query(value = "SELECT * FROM bugs WHERE CAST(SUBSTRING_INDEX(public_id, '-', -1) AS UNSIGNED) = :num LIMIT 1", nativeQuery = true)
    Optional<Bug> findByPublicIdNumber(@Param("num") long num);

    @Query("""
            select b from Bug b
            left join fetch b.testRunResult r
            left join fetch r.testCase
            left join fetch r.testRun
            left join fetch b.testCase
            left join fetch b.project
            left join fetch b.reportedBy
            left join fetch b.createdBy
            left join fetch b.parentBug
            where b.id = :id
            """)
    Optional<Bug> findDetailedById(@Param("id") Long id);

    long countByProjectIdAndStatus(Long projectId, BugStatus status);

    long countByProjectId(Long projectId);
}
