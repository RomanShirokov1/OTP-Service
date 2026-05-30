CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    login VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('ADMIN', 'USER')),
    email VARCHAR(255),
    phone VARCHAR(50),
    telegram_chat_id VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_users_single_admin
    ON users ((role))
    WHERE role = 'ADMIN';

CREATE TABLE IF NOT EXISTS otp_config (
    id BOOLEAN PRIMARY KEY DEFAULT TRUE,
    code_length INT NOT NULL CHECK (code_length BETWEEN 4 AND 10),
    ttl_seconds INT NOT NULL CHECK (ttl_seconds > 0),
    CONSTRAINT only_one_config_row CHECK (id = TRUE)
);

INSERT INTO otp_config (id, code_length, ttl_seconds)
VALUES (TRUE, 6, 300)
ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS otp_codes (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    operation_id VARCHAR(255) NOT NULL,
    code_hash VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE', 'EXPIRED', 'USED')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_otp_codes_user_id
    ON otp_codes (user_id);

CREATE INDEX IF NOT EXISTS idx_otp_codes_active_expiration
    ON otp_codes (expires_at)
    WHERE status = 'ACTIVE';

CREATE UNIQUE INDEX IF NOT EXISTS idx_otp_codes_single_active_operation
    ON otp_codes (user_id, operation_id)
    WHERE status = 'ACTIVE';
