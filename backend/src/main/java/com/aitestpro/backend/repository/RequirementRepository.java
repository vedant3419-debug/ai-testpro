package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.Requirement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface RequirementRepository extends JpaRepository<Requirement, Long> {

    List<Requirement> findByProjectIdOrderByCreatedAtDesc(Long projectId);

    long countByProjectId(Long projectId);

    @Query("select count(r) from Requirement r where r.project.deletedAt is null")
    long countForActiveProjects();
}
