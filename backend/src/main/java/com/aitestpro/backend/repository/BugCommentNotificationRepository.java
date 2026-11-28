package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.BugCommentNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BugCommentNotificationRepository extends JpaRepository<BugCommentNotification, Long> {

    @Query("""
            select n from BugCommentNotification n
            join fetch n.bug
            join fetch n.replyComment rc join fetch rc.author
            join fetch n.parentComment pc join fetch pc.author
            where n.recipient.id = :userId
            order by n.createdAt desc, n.id desc
            """)
    List<BugCommentNotification> findDetailedByRecipientId(@Param("userId") Long userId);

    @Query("""
            select n from BugCommentNotification n
            join fetch n.bug
            join fetch n.replyComment rc join fetch rc.author
            join fetch n.parentComment pc join fetch pc.author
            where n.recipient.id = :userId and n.bug.id = :bugId
            order by n.createdAt desc, n.id desc
            """)
    List<BugCommentNotification> findDetailedByRecipientIdAndBugId(
            @Param("userId") Long userId,
            @Param("bugId") Long bugId
    );

    long countByRecipientIdAndReadAtIsNull(Long recipientId);

    @Query("""
            select n from BugCommentNotification n
            join fetch n.bug
            join fetch n.replyComment rc join fetch rc.author
            join fetch n.parentComment pc join fetch pc.author
            join fetch n.recipient
            where n.id = :id
            """)
    java.util.Optional<BugCommentNotification> findDetailedById(@Param("id") Long id);
}
