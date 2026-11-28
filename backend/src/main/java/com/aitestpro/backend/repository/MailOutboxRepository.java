package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.MailOutboxMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MailOutboxRepository extends JpaRepository<MailOutboxMessage, Long> {

    List<MailOutboxMessage> findTop20ByOrderByCreatedAtDesc();

    List<MailOutboxMessage> findTop20ByRecipientIgnoreCaseOrderByCreatedAtDesc(String recipient);
}
