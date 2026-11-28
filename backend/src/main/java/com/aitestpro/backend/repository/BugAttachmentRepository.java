package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.BugAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BugAttachmentRepository extends JpaRepository<BugAttachment, Long> {

    List<BugAttachment> findByBugIdOrderByCreatedAtAscIdAsc(Long bugId);
}
