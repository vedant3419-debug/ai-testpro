package com.aitestpro.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "learn_lesson_likes",
        uniqueConstraints = @UniqueConstraint(name = "uk_learn_like_user", columnNames = {"lesson_key", "user_id"})
)
public class LearnLessonLike extends BaseEntity {

    @Column(name = "lesson_key", nullable = false, length = 80)
    private String lessonKey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    protected LearnLessonLike() {
    }

    public LearnLessonLike(String lessonKey, User user) {
        this.lessonKey = lessonKey;
        this.user = user;
    }

    public String getLessonKey() {
        return lessonKey;
    }

    public User getUser() {
        return user;
    }
}
