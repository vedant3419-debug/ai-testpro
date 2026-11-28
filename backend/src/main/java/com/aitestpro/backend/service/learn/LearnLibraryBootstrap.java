package com.aitestpro.backend.service.learn;

import com.aitestpro.backend.domain.LearnVideoLibraryItem;
import com.aitestpro.backend.repository.LearnVideoLibraryRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;

/**
 * Seeds MySQL learn_video_library from classpath JSON of real, oEmbed-validated YouTube videos.
 */
@Component
public class LearnLibraryBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(LearnLibraryBootstrap.class);

    private final LearnVideoLibraryRepository libraryRepository;
    private final ObjectMapper objectMapper;

    public LearnLibraryBootstrap(LearnVideoLibraryRepository libraryRepository, ObjectMapper objectMapper) {
        this.libraryRepository = libraryRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        Set<String> curatedIds = new HashSet<>();
        for (LearnCatalog lesson : LearnCatalog.values()) {
            if (lesson.getYoutubeVideoId() != null && !lesson.getYoutubeVideoId().isBlank()) {
                curatedIds.add(lesson.getYoutubeVideoId());
            }
            if (lesson.getThumbnailVideoId() != null && !lesson.getThumbnailVideoId().isBlank()) {
                curatedIds.add(lesson.getThumbnailVideoId());
            }
        }

        ClassPathResource resource = new ClassPathResource("learn/youtube-library.json");
        if (!resource.exists()) {
            log.warn("learn/youtube-library.json missing — library seed skipped");
            return;
        }

        int inserted = 0;
        int sortBase = libraryRepository.findMaxSortOrder() == null ? 0 : libraryRepository.findMaxSortOrder();
        try (InputStream in = resource.getInputStream()) {
            JsonNode root = objectMapper.readTree(in);
            if (!root.isArray()) {
                return;
            }
            int i = 0;
            for (JsonNode node : root) {
                i++;
                String videoId = node.path("videoId").asText(null);
                String title = node.path("title").asText(null);
                if (videoId == null || videoId.isBlank() || title == null || title.isBlank()) {
                    continue;
                }
                if (curatedIds.contains(videoId) || libraryRepository.existsByYoutubeVideoId(videoId)) {
                    continue;
                }
                String section = node.path("section").asText("library");
                String sectionTitle = node.path("sectionTitle").asText("More Software Testing Videos");
                LearnVideoLibraryItem item = new LearnVideoLibraryItem("seed_" + videoId, videoId);
                item.setTitle(trim(title, 300));
                item.setDescription(trim("YouTube · " + sectionTitle + " — " + title, 1000));
                item.setSectionKey(section);
                item.setSectionTitle(mapSectionTitle(section, sectionTitle));
                item.setSortOrder(sortBase + i);
                item.setSource("YOUTUBE_SEED");
                item.setKind("VIDEO");
                libraryRepository.save(item);
                inserted++;
            }
        }
        log.info("Learn video library seed complete. inserted={}, total={}", inserted, libraryRepository.count());
    }

    private static String mapSectionTitle(String section, String fallback) {
        return switch (section == null ? "" : section) {
            case "bootcamp" -> "6. Bootcamp Deep Dive";
            case "types" -> "7. Test Levels & Types";
            case "advanced" -> "8. Advanced Testing";
            case "bugs" -> "9. Bugs & Defects";
            case "istqb" -> "10. ISTQB Prep";
            default -> fallback == null || fallback.isBlank() ? "More Software Testing Videos" : fallback;
        };
    }

    private static String trim(String value, int max) {
        String v = value.trim();
        return v.length() <= max ? v : v.substring(0, max);
    }
}
