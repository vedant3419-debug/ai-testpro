package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.RequirementHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RequirementHistoryRepository extends JpaRepository<RequirementHistory, Long> {

    List<RequirementHistory> findByRequirementIdOrderByVersionNoDesc(Long requirementId);
}
