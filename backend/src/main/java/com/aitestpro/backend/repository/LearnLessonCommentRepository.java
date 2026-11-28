package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.LearnLessonComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LearnLessonCommentRepository extends JpaRepository<LearnLessonComment, Long> {

    List<LearnLessonComment> findByLessonKeyOrderByCreatedAtAsc(String lessonKey);

    Optional<LearnLessonComment> findByIdAndUserId(Long id, Long userId);
}
