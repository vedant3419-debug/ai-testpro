package com.aitestpro.backend.domain;

import com.aitestpro.backend.common.BusinessException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "bug_attachments")
public class BugAttachment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bug_id", nullable = false)
    private Bug bug;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "storage_path", nullable = false, length = 1000)
    private String storagePath;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploaded_by_id", nullable = false)
    private User uploadedBy;

    protected BugAttachment() {
    }

    public BugAttachment(Bug bug, String fileName, String storagePath, User uploadedBy) {
        this.bug = bug;
        if (fileName == null || fileName.isBlank()) {
            throw new BusinessException("Attachment file name is required.");
        }
        if (storagePath == null || storagePath.isBlank()) {
            throw new BusinessException("Attachment storage path is required.");
        }
        this.fileName = fileName.trim();
        this.storagePath = storagePath.trim();
        this.uploadedBy = uploadedBy;
    }

    public Bug getBug() {
        return bug;
    }

    public String getFileName() {
        return fileName;
    }

    public String getStoragePath() {
        return storagePath;
    }

    public User getUploadedBy() {
        return uploadedBy;
    }
}
