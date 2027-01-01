
ALTER TABLE app_user
    ADD COLUMN failed_login_attempts INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN locked_at TIMESTAMPTZ;

ALTER TABLE app_user
    ADD CONSTRAINT ck_app_user_failed_login_attempts
    CHECK (failed_login_attempts >= 0);
