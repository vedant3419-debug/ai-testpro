package com.aitestpro.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "learn_lesson_comments")
public class LearnLessonComment extends BaseEntity {

    @Column(name = "lesson_key", nullable = false, length = 80)
    private String lessonKey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 1000)
    private String body;

    protected LearnLessonComment() {
    }

    public LearnLessonComment(String lessonKey, User user, String body) {
        this.lessonKey = lessonKey;
        this.user = user;
        this.body = body;
    }

    public String getLessonKey() {
        return lessonKey;
    }

    public User getUser() {
        return user;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }
}
