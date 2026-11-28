package com.aitestpro.backend.dto.learn;

import java.util.List;

public class LearnCatalogPageResponse {

    private final List<LearnLessonResponse> items;
    private final int offset;
    private final int limit;
    private final int returned;
    private final int totalCount;
    private final boolean hasMore;
    private final String message;

    public LearnCatalogPageResponse(
            List<LearnLessonResponse> items,
            int offset,
            int limit,
            int totalCount,
            boolean hasMore,
            String message
    ) {
        this.items = items;
        this.offset = offset;
        this.limit = limit;
        this.returned = items == null ? 0 : items.size();
        this.totalCount = totalCount;
        this.hasMore = hasMore;
        this.message = message;
    }

    public List<LearnLessonResponse> getItems() {
        return items;
    }

    public int getOffset() {
        return offset;
    }

    public int getLimit() {
        return limit;
    }

    public int getReturned() {
        return returned;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public boolean isHasMore() {
        return hasMore;
    }

    public String getMessage() {
        return message;
    }
}
