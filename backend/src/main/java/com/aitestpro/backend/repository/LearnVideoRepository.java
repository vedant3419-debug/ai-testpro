package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.LearnVideo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LearnVideoRepository extends JpaRepository<LearnVideo, Long> {

    List<LearnVideo> findAllByOrderBySectionKeyAscSortOrderAscIdAsc();

    List<LearnVideo> findBySectionKeyOrderBySortOrderAscIdAsc(String sectionKey);

    Optional<LearnVideo> findByIdAndCreatedById(Long id, Long userId);

    @Query("select coalesce(max(v.sortOrder), 0) from LearnVideo v where v.sectionKey = :sectionKey")
    Integer findMaxSortOrder(@Param("sectionKey") String sectionKey);
}
