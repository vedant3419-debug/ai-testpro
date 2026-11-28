ALTER TABLE users
    ADD COLUMN phone_e164 VARCHAR(20) NULL,
    ADD COLUMN phone_verified BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE users
    ADD CONSTRAINT uk_users_phone_e164 UNIQUE (phone_e164);

CREATE TABLE otp_challenges (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    public_id       VARCHAR(64)  NOT NULL,
    user_id         BIGINT       NOT NULL,
    purpose         VARCHAR(30)  NOT NULL,
    channel         VARCHAR(20)  NULL,
    code_hash       VARCHAR(100) NULL,
    expires_at      TIMESTAMP    NOT NULL,
    attempts        INT          NOT NULL DEFAULT 0,
    max_attempts    INT          NOT NULL DEFAULT 5,
    last_sent_at    TIMESTAMP    NULL,
    consumed_at     TIMESTAMP    NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_otp_challenges_public_id UNIQUE (public_id),
    CONSTRAINT ck_otp_challenges_purpose CHECK (purpose IN ('LOGIN')),
    CONSTRAINT ck_otp_challenges_channel CHECK (channel IS NULL OR channel IN ('EMAIL', 'SMS')),
    CONSTRAINT fk_otp_challenges_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE INDEX idx_otp_challenges_user ON otp_challenges (user_id);
CREATE INDEX idx_otp_challenges_expires ON otp_challenges (expires_at);
