package com.aitestpro.backend.dto.learn;

import java.util.List;

public class LearnProgressResponse {

    private final String continueLessonKey;
    private final String continueLessonTitle;
    private final int completedCount;
    private final int totalCount;
    private final int percentComplete;
    private final List<String> completedLessonKeys;
    private final List<String> startedLessonKeys;

    public LearnProgressResponse(
            String continueLessonKey,
            String continueLessonTitle,
            int completedCount,
            int totalCount,
            int percentComplete,
            List<String> completedLessonKeys,
            List<String> startedLessonKeys
    ) {
        this.continueLessonKey = continueLessonKey;
        this.continueLessonTitle = continueLessonTitle;
        this.completedCount = completedCount;
        this.totalCount = totalCount;
        this.percentComplete = percentComplete;
        this.completedLessonKeys = completedLessonKeys == null ? List.of() : List.copyOf(completedLessonKeys);
        this.startedLessonKeys = startedLessonKeys == null ? List.of() : List.copyOf(startedLessonKeys);
    }

    public String getContinueLessonKey() {
        return continueLessonKey;
    }

    public String getContinueLessonTitle() {
        return continueLessonTitle;
    }

    public int getCompletedCount() {
        return completedCount;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public int getPercentComplete() {
        return percentComplete;
    }

    public List<String> getCompletedLessonKeys() {
        return completedLessonKeys;
    }

    public List<String> getStartedLessonKeys() {
        return startedLessonKeys;
    }
}
