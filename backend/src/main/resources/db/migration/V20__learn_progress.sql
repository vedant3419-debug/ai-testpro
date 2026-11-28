CREATE TABLE learn_lesson_progress (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id        BIGINT       NOT NULL,
    lesson_key     VARCHAR(80)  NOT NULL,
    status         VARCHAR(20)  NOT NULL DEFAULT 'STARTED',
    last_opened_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at   TIMESTAMP    NULL,
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_learn_progress_user_lesson UNIQUE (user_id, lesson_key),
    CONSTRAINT ck_learn_progress_status CHECK (status IN ('STARTED', 'COMPLETED')),
    CONSTRAINT fk_learn_progress_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_learn_progress_user_opened ON learn_lesson_progress (user_id, last_opened_at);
