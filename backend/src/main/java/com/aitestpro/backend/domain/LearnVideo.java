package com.aitestpro.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "learn_videos")
public class LearnVideo extends BaseEntity {

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(nullable = false, length = 500)
    private String url;

    @Column(nullable = false, length = 80)
    private String category = "General";

    @Column(nullable = false, length = 20)
    private String difficulty = "Beginner";

    @Column(name = "section_key", nullable = false, length = 40)
    private String sectionKey = "custom";

    @Column(name = "section_title", nullable = false, length = 120)
    private String sectionTitle = "6. My Added Videos";

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "youtube_video_id", length = 32)
    private String youtubeVideoId;

    @Column(name = "thumbnail_video_id", length = 32)
    private String thumbnailVideoId;

    @Column(name = "duration_label", length = 40)
    private String durationLabel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_user_id", nullable = false)
    private User createdBy;

    protected LearnVideo() {
    }

    public LearnVideo(User createdBy) {
        this.createdBy = createdBy;
    }

    public String lessonKey() {
        return "CUSTOM_" + getId();
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getSectionKey() {
        return sectionKey;
    }

    public void setSectionKey(String sectionKey) {
        this.sectionKey = sectionKey;
    }

    public String getSectionTitle() {
        return sectionTitle;
    }

    public void setSectionTitle(String sectionTitle) {
        this.sectionTitle = sectionTitle;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public String getYoutubeVideoId() {
        return youtubeVideoId;
    }

    public void setYoutubeVideoId(String youtubeVideoId) {
        this.youtubeVideoId = youtubeVideoId;
    }

    public String getThumbnailVideoId() {
        return thumbnailVideoId;
    }

    public void setThumbnailVideoId(String thumbnailVideoId) {
        this.thumbnailVideoId = thumbnailVideoId;
    }

    public String getDurationLabel() {
        return durationLabel;
    }

    public void setDurationLabel(String durationLabel) {
        this.durationLabel = durationLabel;
    }

    public User getCreatedBy() {
        return createdBy;
    }
}
