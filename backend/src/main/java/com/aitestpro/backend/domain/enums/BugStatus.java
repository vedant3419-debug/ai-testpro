package com.aitestpro.backend.domain.enums;

public enum BugStatus {
    OPEN,
    IN_PROGRESS,
    READY_FOR_RETEST,
    /** @deprecated Prefer {@link #READY_FOR_RETEST}; kept for older rows/API clients. */
    RESOLVED,
    CLOSED,
    /** Marked as a duplicate of another bug; see {@code Bug.duplicateOf}. */
    DUPLICATE
}
