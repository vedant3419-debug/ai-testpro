package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.LearnVideoLibraryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface LearnVideoLibraryRepository extends JpaRepository<LearnVideoLibraryItem, Long> {

    List<LearnVideoLibraryItem> findAllByOrderBySortOrderAscIdAsc();

    boolean existsByYoutubeVideoId(String youtubeVideoId);

    Optional<LearnVideoLibraryItem> findByYoutubeVideoId(String youtubeVideoId);

    Optional<LearnVideoLibraryItem> findBySourceKey(String sourceKey);

    @Query("select coalesce(max(v.sortOrder), 0) from LearnVideoLibraryItem v")
    Integer findMaxSortOrder();
}
