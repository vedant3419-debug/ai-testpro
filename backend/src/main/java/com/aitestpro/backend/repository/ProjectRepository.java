package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.Project;
import com.aitestpro.backend.domain.enums.ProjectStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    boolean existsByNameIgnoreCaseAndDeletedAtIsNull(String name);

    boolean existsByNameIgnoreCaseAndDeletedAtIsNullAndIdNot(String name, Long id);

    List<Project> findByDeletedAtIsNullOrderByCreatedAtDesc();

    List<Project> findByDeletedAtIsNotNullOrderByDeletedAtDesc();

    List<Project> findByStatusAndDeletedAtIsNullOrderByCreatedAtDesc(ProjectStatus status);

    Optional<Project> findByIdAndDeletedAtIsNull(Long id);

    Optional<Project> findByIdAndDeletedAtIsNotNull(Long id);

    long countByDeletedAtIsNull();

    long countByDeletedAtIsNotNull();
}
