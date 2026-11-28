package com.aitestpro.backend.domain;

import com.aitestpro.backend.common.BusinessException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "bug_links")
public class BugLink extends BaseEntity {

    public static final String TYPE_RELATED = "RELATED";
    public static final String TYPE_DUPLICATE = "DUPLICATE";
    public static final String TYPE_BLOCKS = "BLOCKS";
    public static final String TYPE_BLOCKED_BY = "BLOCKED_BY";

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_bug_id", nullable = false)
    private Bug fromBug;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_bug_id", nullable = false)
    private Bug toBug;

    @Column(name = "link_type", nullable = false, length = 30)
    private String linkType = TYPE_RELATED;

    protected BugLink() {
    }

    public BugLink(Bug fromBug, Bug toBug, String linkType) {
        if (fromBug == null || toBug == null) {
            throw new BusinessException("Both bugs are required for a link.");
        }
        if (fromBug.getId() != null && fromBug.getId().equals(toBug.getId())) {
            throw new BusinessException("A bug cannot link to itself.");
        }
        this.fromBug = fromBug;
        this.toBug = toBug;
        this.linkType = normalizeType(linkType);
    }

    private static String normalizeType(String linkType) {
        if (linkType == null || linkType.isBlank()) {
            return TYPE_RELATED;
        }
        String t = linkType.trim().toUpperCase();
        return switch (t) {
            case TYPE_RELATED, TYPE_DUPLICATE, TYPE_BLOCKS, TYPE_BLOCKED_BY -> t;
            default -> throw new BusinessException("Unsupported link type: " + linkType);
        };
    }

    public Bug getFromBug() {
        return fromBug;
    }

    public Bug getToBug() {
        return toBug;
    }

    public String getLinkType() {
        return linkType;
    }
}
