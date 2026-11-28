package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.BugHistoryEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BugHistoryRepository extends JpaRepository<BugHistoryEntry, Long> {

    @Query("""
            select h from BugHistoryEntry h
            join fetch h.actor
            where h.bug.id = :bugId
            order by h.createdAt asc, h.id asc
            """)
    List<BugHistoryEntry> findDetailedByBugId(@Param("bugId") Long bugId);
}
