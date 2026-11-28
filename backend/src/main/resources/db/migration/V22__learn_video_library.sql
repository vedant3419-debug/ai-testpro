CREATE TABLE learn_video_library (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    source_key          VARCHAR(64)  NOT NULL,
    title               VARCHAR(300) NOT NULL,
    description         VARCHAR(1000) NOT NULL,
    url                 VARCHAR(500) NOT NULL,
    youtube_video_id    VARCHAR(32)  NOT NULL,
    thumbnail_url       VARCHAR(500) NULL,
    section_key         VARCHAR(40)  NOT NULL DEFAULT 'library',
    section_title       VARCHAR(120) NOT NULL DEFAULT 'More Software Testing Videos',
    kind                VARCHAR(20)  NOT NULL DEFAULT 'VIDEO',
    sort_order          INT          NOT NULL DEFAULT 0,
    source              VARCHAR(40)  NOT NULL DEFAULT 'YOUTUBE',
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_learn_video_library_source_key UNIQUE (source_key),
    CONSTRAINT uq_learn_video_library_youtube UNIQUE (youtube_video_id)
);

CREATE INDEX idx_learn_video_library_sort ON learn_video_library (sort_order, id);
CREATE INDEX idx_learn_video_library_section ON learn_video_library (section_key, sort_order);
