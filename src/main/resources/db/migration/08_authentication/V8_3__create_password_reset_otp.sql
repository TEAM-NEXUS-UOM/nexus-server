CREATE TABLE password_reset_otp (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    otp_hash VARCHAR(255) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    verified_at TIMESTAMPTZ,
    used_at TIMESTAMPTZ,
    failed_attempts INTEGER NOT NULL DEFAULT 0,
    reset_token_hash VARCHAR(255),
    reset_token_expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_password_reset_otp_user
        FOREIGN KEY (user_id)
        REFERENCES app_user(user_id)
        ON DELETE CASCADE,

    CONSTRAINT ck_password_reset_otp_failed_attempts
        CHECK (failed_attempts >= 0)
);

CREATE INDEX idx_password_reset_otp_user_id
    ON password_reset_otp(user_id);

CREATE INDEX idx_password_reset_otp_created_at
    ON password_reset_otp(created_at);
