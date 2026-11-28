package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.TestRun;
import com.aitestpro.backend.domain.enums.TestRunStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TestRunRepository extends JpaRepository<TestRun, Long> {

    List<TestRun> findByProjectIdOrderByStartedAtDesc(Long projectId);

    List<TestRun> findByProjectIdAndStatusOrderByStartedAtDesc(Long projectId, TestRunStatus status);

    @Query("""
            select r from TestRun r
            join fetch r.project p
            where p.createdBy.id = :userId and p.deletedAt is null
            order by r.startedAt desc
            """)
    List<TestRun> findByProjectOwnerOrderByStartedAtDesc(@Param("userId") Long userId);

    @Query("""
            select r from TestRun r
            join fetch r.project
            left join fetch r.results res
            left join fetch res.testCase
            where r.id = :id
            """)
    Optional<TestRun> findDetailedById(@Param("id") Long id);

    long countByProjectId(Long projectId);
}
