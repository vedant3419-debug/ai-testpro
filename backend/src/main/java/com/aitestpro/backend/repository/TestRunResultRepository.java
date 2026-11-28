package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.TestRunResult;
import com.aitestpro.backend.domain.enums.ResultStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TestRunResultRepository extends JpaRepository<TestRunResult, Long> {

    List<TestRunResult> findByTestRunIdOrderBySortOrderAscIdAsc(Long testRunId);

    Optional<TestRunResult> findByTestRunIdAndTestCaseId(Long testRunId, Long testCaseId);

    long countByTestRunIdAndStatus(Long testRunId, ResultStatus status);

    long countByTestRunId(Long testRunId);

    @Query("""
            select r from TestRunResult r
            join fetch r.testCase
            join fetch r.testRun tr
            join fetch tr.project
            where r.id = :id
            """)
    Optional<TestRunResult> findDetailedById(@Param("id") Long id);

    @Query("""
            select r from TestRunResult r
            join fetch r.testCase
            join fetch r.testRun tr
            left join fetch tr.createdBy
            where tr.project.id = :projectId
            order by coalesce(r.executedAt, r.updatedAt) desc, r.id desc
            """)
    List<TestRunResult> findAllForProjectOrdered(@Param("projectId") Long projectId);
}
