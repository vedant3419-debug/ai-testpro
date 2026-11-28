package com.aitestpro.backend.dto.bug;

import com.aitestpro.backend.domain.Bug;
import com.aitestpro.backend.domain.enums.BugStatus;

/**
 * Compact bug reference for Test Cases table links.
 */
public class BugSummaryResponse {

    private final Long id;
    private final String publicId;
    private final String title;
    private final BugStatus status;

    public BugSummaryResponse(Long id, String publicId, String title, BugStatus status) {
        this.id = id;
        this.publicId = publicId;
        this.title = title;
        this.status = status;
    }

    public static BugSummaryResponse from(Bug bug) {
        return new BugSummaryResponse(bug.getId(), bug.getPublicId(), bug.getTitle(), bug.getStatus());
    }

    public Long getId() {
        return id;
    }

    public String getPublicId() {
        return publicId;
    }

    public String getTitle() {
        return title;
    }

    public BugStatus getStatus() {
        return status;
    }
}
