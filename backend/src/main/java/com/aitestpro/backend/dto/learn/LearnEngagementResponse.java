package com.aitestpro.backend.dto.learn;

import java.util.List;

public class LearnEngagementResponse {

    private final String lessonKey;
    private final long likeCount;
    private final boolean likedByMe;
    private final List<LearnCommentResponse> comments;

    public LearnEngagementResponse(
            String lessonKey,
            long likeCount,
            boolean likedByMe,
            List<LearnCommentResponse> comments
    ) {
        this.lessonKey = lessonKey;
        this.likeCount = likeCount;
        this.likedByMe = likedByMe;
        this.comments = comments == null ? List.of() : List.copyOf(comments);
    }

    public String getLessonKey() {
        return lessonKey;
    }

    public long getLikeCount() {
        return likeCount;
    }

    public boolean isLikedByMe() {
        return likedByMe;
    }

    public List<LearnCommentResponse> getComments() {
        return comments;
    }
}
