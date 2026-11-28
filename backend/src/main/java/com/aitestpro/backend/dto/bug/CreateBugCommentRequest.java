package com.aitestpro.backend.dto.bug;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CreateBugCommentRequest {

    @NotBlank
    @Size(max = 10000)
    private String body;

    /** When set, this comment is a reply to that parent (same bug). */
    private Long parentCommentId;

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public Long getParentCommentId() {
        return parentCommentId;
    }

    public void setParentCommentId(Long parentCommentId) {
        this.parentCommentId = parentCommentId;
    }
}
