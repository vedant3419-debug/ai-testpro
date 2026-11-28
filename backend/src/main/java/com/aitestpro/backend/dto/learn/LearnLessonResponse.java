package com.aitestpro.backend.dto.learn;

import com.aitestpro.backend.domain.LearnVideo;
import com.aitestpro.backend.domain.LearnVideoLibraryItem;
import com.aitestpro.backend.service.learn.LearnCatalog;

public class LearnLessonResponse {

    private final String key;
    private final Long customId;
    private final boolean editable;
    private final String levelKey;
    private final String levelTitle;
    private final int order;
    private final String title;
    private final String description;
    private final String url;
    private final String kind;
    private final String category;
    private final String difficulty;
    private final String durationLabel;
    private final String youtubeVideoId;
    private final String thumbnailVideoId;
    private final String thumbnailUrl;

    public LearnLessonResponse(LearnCatalog lesson) {
        this.key = lesson.getKey();
        this.customId = null;
        this.editable = false;
        this.levelKey = lesson.getLevelKey();
        this.levelTitle = lesson.getLevelTitle();
        this.order = lesson.getOrder();
        this.title = lesson.getTitle();
        this.description = lesson.getDescription();
        this.url = lesson.getUrl();
        this.kind = lesson.getKind();
        this.category = "Curated";
        this.difficulty = difficultyForLevel(lesson.getLevelKey());
        this.durationLabel = null;
        this.youtubeVideoId = lesson.getYoutubeVideoId();
        this.thumbnailVideoId = lesson.getThumbnailVideoId();
        this.thumbnailUrl = lesson.getThumbnailUrl();
    }

    public LearnLessonResponse(LearnVideo video, int displayOrder) {
        this.key = video.lessonKey();
        this.customId = video.getId();
        this.editable = true;
        this.levelKey = video.getSectionKey();
        this.levelTitle = video.getSectionTitle();
        this.order = displayOrder;
        this.title = video.getTitle();
        this.description = video.getDescription();
        this.url = video.getUrl();
        this.kind = "VIDEO";
        this.category = video.getCategory();
        this.difficulty = video.getDifficulty();
        this.durationLabel = video.getDurationLabel();
        this.youtubeVideoId = video.getYoutubeVideoId();
        this.thumbnailVideoId = video.getThumbnailVideoId() != null
                ? video.getThumbnailVideoId()
                : video.getYoutubeVideoId();
        String thumbId = this.thumbnailVideoId;
        this.thumbnailUrl = thumbId == null || thumbId.isBlank()
                ? null
                : "https://img.youtube.com/vi/" + thumbId + "/hqdefault.jpg";
    }

    public LearnLessonResponse(LearnVideoLibraryItem item, int displayOrder) {
        this.key = item.lessonKey();
        this.customId = item.getId();
        this.editable = false;
        this.levelKey = item.getSectionKey();
        this.levelTitle = item.getSectionTitle();
        this.order = displayOrder;
        this.title = item.getTitle();
        this.description = item.getDescription();
        this.url = item.getUrl();
        this.kind = item.getKind() == null ? "VIDEO" : item.getKind();
        this.category = "YouTube";
        this.difficulty = "Beginner";
        this.durationLabel = null;
        this.youtubeVideoId = item.getYoutubeVideoId();
        this.thumbnailVideoId = item.getYoutubeVideoId();
        this.thumbnailUrl = item.getThumbnailUrl() != null
                ? item.getThumbnailUrl()
                : "https://img.youtube.com/vi/" + item.getYoutubeVideoId() + "/hqdefault.jpg";
    }

    private static String difficultyForLevel(String levelKey) {
        return switch (levelKey == null ? "" : levelKey) {
            case "new", "foundations" -> "Beginner";
            case "practice", "app" -> "Intermediate";
            default -> "Advanced";
        };
    }

    public String getKey() {
        return key;
    }

    public Long getCustomId() {
        return customId;
    }

    public boolean isEditable() {
        return editable;
    }

    public String getLevelKey() {
        return levelKey;
    }

    public String getLevelTitle() {
        return levelTitle;
    }

    public int getOrder() {
        return order;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getUrl() {
        return url;
    }

    public String getKind() {
        return kind;
    }

    public String getCategory() {
        return category;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public String getDurationLabel() {
        return durationLabel;
    }

    public String getYoutubeVideoId() {
        return youtubeVideoId;
    }

    public String getThumbnailVideoId() {
        return thumbnailVideoId;
    }

    public String getThumbnailUrl() {
        return thumbnailUrl;
    }
}
