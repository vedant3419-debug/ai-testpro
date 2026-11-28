CREATE TABLE learn_lesson_likes (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    lesson_key VARCHAR(80)  NOT NULL,
    user_id    BIGINT       NOT NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_learn_like_user UNIQUE (lesson_key, user_id),
    CONSTRAINT fk_learn_like_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_learn_likes_lesson ON learn_lesson_likes (lesson_key);

CREATE TABLE learn_lesson_comments (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    lesson_key VARCHAR(80)  NOT NULL,
    user_id    BIGINT       NOT NULL,
    body       VARCHAR(1000) NOT NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_learn_comment_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_learn_comments_lesson ON learn_lesson_comments (lesson_key, created_at);
