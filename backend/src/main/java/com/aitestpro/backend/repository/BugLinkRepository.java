package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.BugLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BugLinkRepository extends JpaRepository<BugLink, Long> {

    List<BugLink> findByFromBugIdOrderByCreatedAtAscIdAsc(Long fromBugId);

    Optional<BugLink> findByFromBugIdAndToBugIdAndLinkType(Long fromBugId, Long toBugId, String linkType);

    @Query("""
            select l from BugLink l
            join fetch l.toBug
            where l.fromBug.id = :fromBugId
            order by l.createdAt asc, l.id asc
            """)
    List<BugLink> findDetailedByFromBugId(@Param("fromBugId") Long fromBugId);
}
