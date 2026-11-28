package com.aitestpro.backend.dto.bug;

import java.util.ArrayList;
import java.util.List;

/**
 * People assignments on a bug. Null developer/tester clears that slot.
 * {@code ccUserIds} replaces the full CC list (empty list clears all).
 */
public class UpdateBugAssignmentsRequest {

    private Long assignedDeveloperUserId;
    private Long assignedTesterUserId;
    private List<Long> ccUserIds = new ArrayList<>();

    public Long getAssignedDeveloperUserId() {
        return assignedDeveloperUserId;
    }

    public void setAssignedDeveloperUserId(Long assignedDeveloperUserId) {
        this.assignedDeveloperUserId = assignedDeveloperUserId;
    }

    public Long getAssignedTesterUserId() {
        return assignedTesterUserId;
    }

    public void setAssignedTesterUserId(Long assignedTesterUserId) {
        this.assignedTesterUserId = assignedTesterUserId;
    }

    public List<Long> getCcUserIds() {
        return ccUserIds;
    }

    public void setCcUserIds(List<Long> ccUserIds) {
        this.ccUserIds = ccUserIds == null ? new ArrayList<>() : ccUserIds;
    }
}
