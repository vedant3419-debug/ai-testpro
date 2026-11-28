package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.SmsOutboxMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SmsOutboxRepository extends JpaRepository<SmsOutboxMessage, Long> {

    List<SmsOutboxMessage> findTop20ByOrderByCreatedAtDesc();
}
