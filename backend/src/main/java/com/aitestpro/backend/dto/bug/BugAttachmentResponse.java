package com.aitestpro.backend.dto.bug;

import com.aitestpro.backend.domain.BugAttachment;

import java.time.Instant;

public class BugAttachmentResponse {

    private final Long id;
    private final String fileName;
    private final String storagePath;
    private final String uploadedByName;
    private final Instant createdAt;

    public BugAttachmentResponse(
            Long id,
            String fileName,
            String storagePath,
            String uploadedByName,
            Instant createdAt
    ) {
        this.id = id;
        this.fileName = fileName;
        this.storagePath = storagePath;
        this.uploadedByName = uploadedByName;
        this.createdAt = createdAt;
    }

    public static BugAttachmentResponse from(BugAttachment attachment) {
        var uploader = attachment.getUploadedBy();
        String name = uploader.getFullName();
        if (name == null || name.isBlank()) {
            name = uploader.getUsername();
        }
        return new BugAttachmentResponse(
                attachment.getId(),
                attachment.getFileName(),
                attachment.getStoragePath(),
                name,
                attachment.getCreatedAt()
        );
    }

    public Long getId() {
        return id;
    }

    public String getFileName() {
        return fileName;
    }

    public String getStoragePath() {
        return storagePath;
    }

    public String getUploadedByName() {
        return uploadedByName;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
