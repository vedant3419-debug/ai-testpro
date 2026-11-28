package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.Project;
import com.aitestpro.backend.domain.enums.ProjectStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    boolean existsByNameIgnoreCaseAndDeletedAtIsNull(String name);

    boolean existsByNameIgnoreCaseAndDeletedAtIsNullAndIdNot(String name, Long id);

    boolean existsByNameIgnoreCaseAndCreatedByIdAndDeletedAtIsNull(String name, Long createdById);

    boolean existsByNameIgnoreCaseAndCreatedByIdAndDeletedAtIsNullAndIdNot(String name, Long createdById, Long id);

    List<Project> findByDeletedAtIsNullOrderByCreatedAtDesc();

    List<Project> findByCreatedByIdAndDeletedAtIsNullOrderByCreatedAtDesc(Long createdById);

    List<Project> findByDeletedAtIsNotNullOrderByDeletedAtDesc();

    List<Project> findByCreatedByIdAndDeletedAtIsNotNullOrderByDeletedAtDesc(Long createdById);

    List<Project> findByStatusAndDeletedAtIsNullOrderByCreatedAtDesc(ProjectStatus status);

    List<Project> findByCreatedByIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(Long createdById, ProjectStatus status);

    Optional<Project> findByIdAndDeletedAtIsNull(Long id);

    Optional<Project> findByIdAndDeletedAtIsNotNull(Long id);

    long countByDeletedAtIsNull();

    long countByCreatedByIdAndDeletedAtIsNull(Long createdById);

    long countByDeletedAtIsNotNull();
}
