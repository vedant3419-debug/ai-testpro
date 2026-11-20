package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.DataOperationLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DataOperationLogRepository extends JpaRepository<DataOperationLog, Long> {

    List<DataOperationLog> findTop100ByOrderByCreatedAtDesc();

    Optional<DataOperationLog> findFirstByOrderByCreatedAtDesc();
}
