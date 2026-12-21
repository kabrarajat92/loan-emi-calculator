CREATE TABLE app_user (
    id UUID PRIMARY KEY,
    email VARCHAR(320) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_app_user_email UNIQUE (email)
);

CREATE TABLE action_token (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    token_hash CHAR(64) NOT NULL UNIQUE,
    purpose VARCHAR(32) NOT NULL CHECK (purpose IN ('VERIFY_EMAIL', 'RESET_PASSWORD')),
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX ix_action_token_user_purpose ON action_token(user_id, purpose);
CREATE INDEX ix_action_token_expires_at ON action_token(expires_at);

CREATE TABLE refresh_token (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    token_hash CHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX ix_refresh_token_user ON refresh_token(user_id);
CREATE INDEX ix_refresh_token_expires_at ON refresh_token(expires_at);

CREATE TABLE saved_calculation (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    principal NUMERIC(13, 2) NOT NULL,
    annual_rate NUMERIC(6, 3) NOT NULL,
    tenure_months INTEGER NOT NULL,
    emi NUMERIC(13, 2) NOT NULL,
    total_interest NUMERIC(13, 2) NOT NULL,
    total_payment NUMERIC(13, 2) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_calculation_principal_positive CHECK (principal > 0),
    CONSTRAINT ck_calculation_rate_range CHECK (annual_rate >= 0 AND annual_rate <= 100),
    CONSTRAINT ck_calculation_tenure_range CHECK (tenure_months BETWEEN 1 AND 360)
);
CREATE INDEX ix_saved_calculation_user_created
    ON saved_calculation(user_id, created_at DESC, id DESC);
