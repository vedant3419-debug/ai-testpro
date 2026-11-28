ALTER TABLE bug_comments
    ADD COLUMN parent_comment_id BIGINT NULL AFTER author_user_id;

ALTER TABLE bug_comments
    ADD CONSTRAINT fk_bug_comments_parent
        FOREIGN KEY (parent_comment_id) REFERENCES bug_comments (id) ON DELETE CASCADE;

CREATE INDEX idx_bug_comments_parent ON bug_comments (parent_comment_id);

CREATE TABLE bug_comment_notifications (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipient_user_id   BIGINT       NOT NULL,
    bug_id              BIGINT       NOT NULL,
    reply_comment_id    BIGINT       NOT NULL,
    parent_comment_id   BIGINT       NOT NULL,
    message             VARCHAR(500) NOT NULL,
    read_at             TIMESTAMP    NULL,
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_bug_cmt_notif_recipient FOREIGN KEY (recipient_user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_bug_cmt_notif_bug FOREIGN KEY (bug_id) REFERENCES bugs (id) ON DELETE CASCADE,
    CONSTRAINT fk_bug_cmt_notif_reply FOREIGN KEY (reply_comment_id) REFERENCES bug_comments (id) ON DELETE CASCADE,
    CONSTRAINT fk_bug_cmt_notif_parent FOREIGN KEY (parent_comment_id) REFERENCES bug_comments (id) ON DELETE CASCADE
);

CREATE INDEX idx_bug_cmt_notif_recipient ON bug_comment_notifications (recipient_user_id, read_at);
CREATE INDEX idx_bug_cmt_notif_bug ON bug_comment_notifications (bug_id);
