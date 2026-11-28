package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.BugComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BugCommentRepository extends JpaRepository<BugComment, Long> {

    List<BugComment> findByBugIdOrderByCreatedAtAscIdAsc(Long bugId);

    @Query("""
            select c from BugComment c
            join fetch c.author
            left join fetch c.parent p
            left join fetch p.author
            where c.bug.id = :bugId
            order by c.createdAt asc, c.id asc
            """)
    List<BugComment> findDetailedByBugId(@Param("bugId") Long bugId);

    @Query("""
            select c from BugComment c
            join fetch c.author
            join fetch c.bug
            left join fetch c.parent p
            left join fetch p.author
            where c.id = :id
            """)
    Optional<BugComment> findDetailedById(@Param("id") Long id);

    long countByParentId(Long parentId);
}
