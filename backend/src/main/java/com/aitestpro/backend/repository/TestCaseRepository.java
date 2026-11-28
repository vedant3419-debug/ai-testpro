package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.TestCase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TestCaseRepository extends JpaRepository<TestCase, Long> {

    List<TestCase> findByProjectIdOrderByCreatedAtDesc(Long projectId);

    long countByProjectIdAndRequirementIsNull(Long projectId);

    long countByProjectIdAndRequirementIsNotNull(Long projectId);

    long countByRequirementId(Long requirementId);

    long countByProjectId(Long projectId);

    long countByProjectIdAndRequirementIdIsNull(Long projectId);
}
