package com.aitestpro.backend.dto.bug;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CreateBugLinkRequest {

    @NotNull
    private Long toBugId;

    @Size(max = 30)
    private String linkType = "RELATED";

    public Long getToBugId() {
        return toBugId;
    }

    public void setToBugId(Long toBugId) {
        this.toBugId = toBugId;
    }

    public String getLinkType() {
        return linkType;
    }

    public void setLinkType(String linkType) {
        this.linkType = linkType;
    }
}
