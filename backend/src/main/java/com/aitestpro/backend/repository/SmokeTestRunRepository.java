package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.SmokeTestRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SmokeTestRunRepository extends JpaRepository<SmokeTestRun, Long> {

    List<SmokeTestRun> findByProjectIdOrderByExecutedAtDesc(Long projectId);

    long countByProjectId(Long projectId);
}
