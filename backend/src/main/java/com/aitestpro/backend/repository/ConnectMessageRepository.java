package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.ConnectMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConnectMessageRepository extends JpaRepository<ConnectMessage, Long> {

    List<ConnectMessage> findByGroupIdOrderByCreatedAtAsc(Long groupId);
}
