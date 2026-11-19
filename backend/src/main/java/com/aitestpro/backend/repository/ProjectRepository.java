package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.Project;
import com.aitestpro.backend.domain.enums.ProjectStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    boolean existsByNameIgnoreCase(String name);

    List<Project> findByStatusOrderByCreatedAtDesc(ProjectStatus status);
}
