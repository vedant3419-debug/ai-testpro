package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.SmokeTestRun;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SmokeTestRunRepository extends JpaRepository<SmokeTestRun, Long> {

    List<SmokeTestRun> findByProjectIdOrderByExecutedAtDesc(Long projectId);

    long countByProjectId(Long projectId);

    @Query("""
            select r from SmokeTestRun r
            where r.project.deletedAt is null
            order by r.executedAt desc
            """)
    List<SmokeTestRun> findRecentForActiveProjects();
}
