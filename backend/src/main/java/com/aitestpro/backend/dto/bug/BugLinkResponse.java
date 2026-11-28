package com.aitestpro.backend.dto.bug;

import com.aitestpro.backend.domain.BugLink;

public class BugLinkResponse {

    private final Long id;
    private final Long toBugId;
    private final String toPublicId;
    private final String toTitle;
    private final String linkType;

    public BugLinkResponse(Long id, Long toBugId, String toPublicId, String toTitle, String linkType) {
        this.id = id;
        this.toBugId = toBugId;
        this.toPublicId = toPublicId;
        this.toTitle = toTitle;
        this.linkType = linkType;
    }

    public static BugLinkResponse from(BugLink link) {
        var to = link.getToBug();
        return new BugLinkResponse(
                link.getId(),
                to.getId(),
                to.getPublicId(),
                to.getTitle(),
                link.getLinkType()
        );
    }

    public Long getId() {
        return id;
    }

    public Long getToBugId() {
        return toBugId;
    }

    public String getToPublicId() {
        return toPublicId;
    }

    public String getToTitle() {
        return toTitle;
    }

    public String getLinkType() {
        return linkType;
    }
}
