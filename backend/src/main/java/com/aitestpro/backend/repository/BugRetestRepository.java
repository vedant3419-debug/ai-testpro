package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.BugRetest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BugRetestRepository extends JpaRepository<BugRetest, Long> {

    List<BugRetest> findByBugIdOrderByCreatedAtAscIdAsc(Long bugId);
}
