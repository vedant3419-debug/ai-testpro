CREATE TABLE connect_groups (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    name                VARCHAR(120) NOT NULL,
    description         VARCHAR(500) NULL,
    created_by_user_id  BIGINT       NOT NULL,
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_connect_groups_user FOREIGN KEY (created_by_user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE connect_group_members (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    group_id    BIGINT NOT NULL,
    user_id     BIGINT NOT NULL,
    joined_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_connect_group_member UNIQUE (group_id, user_id),
    CONSTRAINT fk_connect_member_group FOREIGN KEY (group_id) REFERENCES connect_groups (id) ON DELETE CASCADE,
    CONSTRAINT fk_connect_member_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE connect_messages (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    group_id        BIGINT       NOT NULL,
    sender_user_id  BIGINT       NOT NULL,
    body            VARCHAR(2000) NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_connect_msg_group FOREIGN KEY (group_id) REFERENCES connect_groups (id) ON DELETE CASCADE,
    CONSTRAINT fk_connect_msg_user FOREIGN KEY (sender_user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_connect_messages_group_created ON connect_messages (group_id, created_at);
