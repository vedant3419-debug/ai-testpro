package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.LearnLessonProgress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LearnLessonProgressRepository extends JpaRepository<LearnLessonProgress, Long> {

    Optional<LearnLessonProgress> findByUserIdAndLessonKey(Long userId, String lessonKey);

    List<LearnLessonProgress> findByUserIdOrderByLastOpenedAtDesc(Long userId);

    long countByUserIdAndStatus(Long userId, String status);
}
