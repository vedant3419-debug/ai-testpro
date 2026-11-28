CREATE TABLE learn_videos (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    title               VARCHAR(200) NOT NULL,
    description         VARCHAR(1000) NOT NULL,
    url                 VARCHAR(500) NOT NULL,
    category            VARCHAR(80)  NOT NULL DEFAULT 'General',
    difficulty          VARCHAR(20)  NOT NULL DEFAULT 'Beginner',
    section_key         VARCHAR(40)  NOT NULL DEFAULT 'custom',
    section_title       VARCHAR(120) NOT NULL DEFAULT '6. My Added Videos',
    sort_order          INT          NOT NULL DEFAULT 0,
    youtube_video_id    VARCHAR(32)  NULL,
    thumbnail_video_id  VARCHAR(32)  NULL,
    duration_label      VARCHAR(40)  NULL,
    created_by_user_id  BIGINT       NOT NULL,
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT ck_learn_videos_difficulty CHECK (difficulty IN ('Beginner', 'Intermediate', 'Advanced')),
    CONSTRAINT fk_learn_videos_user FOREIGN KEY (created_by_user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_learn_videos_section_order ON learn_videos (section_key, sort_order);
CREATE INDEX idx_learn_videos_creator ON learn_videos (created_by_user_id);
