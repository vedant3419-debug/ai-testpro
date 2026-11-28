package com.aitestpro.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(
        name = "learn_lesson_progress",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_learn_progress_user_lesson",
                columnNames = {"user_id", "lesson_key"}
        )
)
public class LearnLessonProgress extends BaseEntity {

    public static final String STARTED = "STARTED";
    public static final String COMPLETED = "COMPLETED";

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "lesson_key", nullable = false, length = 80)
    private String lessonKey;

    @Column(nullable = false, length = 20)
    private String status = STARTED;

    @Column(name = "last_opened_at", nullable = false)
    private Instant lastOpenedAt = Instant.now();

    @Column(name = "completed_at")
    private Instant completedAt;

    protected LearnLessonProgress() {
    }

    public LearnLessonProgress(User user, String lessonKey) {
        this.user = user;
        this.lessonKey = lessonKey;
        this.status = STARTED;
        this.lastOpenedAt = Instant.now();
    }

    public User getUser() {
        return user;
    }

    public String getLessonKey() {
        return lessonKey;
    }

    public String getStatus() {
        return status;
    }

    public Instant getLastOpenedAt() {
        return lastOpenedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void markOpened() {
        this.lastOpenedAt = Instant.now();
        if (!COMPLETED.equalsIgnoreCase(this.status)) {
            this.status = STARTED;
        }
    }

    public void markCompleted() {
        this.status = COMPLETED;
        this.completedAt = Instant.now();
        this.lastOpenedAt = Instant.now();
    }

    public boolean isCompleted() {
        return COMPLETED.equalsIgnoreCase(status);
    }
}
