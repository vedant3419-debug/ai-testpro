CREATE TABLE sms_outbox (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipient       VARCHAR(20)  NOT NULL,
    body            TEXT         NOT NULL,
    provider        VARCHAR(30)  NOT NULL DEFAULT 'local',
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_sms_outbox_created ON sms_outbox (created_at);
CREATE INDEX idx_sms_outbox_recipient ON sms_outbox (recipient);
