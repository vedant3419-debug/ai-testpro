package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.LearnLessonLike;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LearnLessonLikeRepository extends JpaRepository<LearnLessonLike, Long> {

    long countByLessonKey(String lessonKey);

    boolean existsByLessonKeyAndUserId(String lessonKey, Long userId);

    Optional<LearnLessonLike> findByLessonKeyAndUserId(String lessonKey, Long userId);
}
