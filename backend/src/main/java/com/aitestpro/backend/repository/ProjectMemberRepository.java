package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.ProjectMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, Long> {

    boolean existsByProjectIdAndUserId(Long projectId, Long userId);

    Optional<ProjectMember> findByProjectIdAndUserId(Long projectId, Long userId);

    List<ProjectMember> findByProjectIdOrderByAssignedAtAsc(Long projectId);

    long countByProjectId(Long projectId);

    @Query("""
            select distinct pm.project.id from ProjectMember pm
            where pm.user.id = :userId and pm.project.deletedAt is null
            """)
    List<Long> findAccessibleProjectIds(@Param("userId") Long userId);
}
