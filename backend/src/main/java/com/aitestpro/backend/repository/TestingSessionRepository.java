package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.TestingSession;
import com.aitestpro.backend.domain.enums.TestingSessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TestingSessionRepository extends JpaRepository<TestingSession, Long> {

    List<TestingSession> findAllByOrderByCreatedAtDesc();

    List<TestingSession> findByProjectIdOrderByCreatedAtDesc(Long projectId);

    List<TestingSession> findByStatusOrderByCreatedAtDesc(TestingSessionStatus status);

    long countByProjectId(Long projectId);
}
