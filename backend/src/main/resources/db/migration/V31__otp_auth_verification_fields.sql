ALTER TABLE users
    ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT FALSE AFTER phone_verified,
    ADD COLUMN last_login_at TIMESTAMP NULL AFTER email_verified;

UPDATE users SET email_verified = TRUE WHERE email IS NOT NULL AND email <> '';

ALTER TABLE otp_challenges
    MODIFY COLUMN max_attempts INT NOT NULL DEFAULT 3;

UPDATE otp_challenges SET max_attempts = 3 WHERE max_attempts > 3 AND consumed_at IS NULL;
