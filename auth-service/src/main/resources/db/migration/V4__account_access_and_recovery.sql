ALTER TABLE auth_accounts
    ADD COLUMN blocked boolean NOT NULL DEFAULT false,
    ADD COLUMN recovery_email varchar(255),
    ADD COLUMN pending_email varchar(255),
    ADD COLUMN verification_hash varchar(64),
    ADD COLUMN verification_expires_at timestamptz,
    ADD COLUMN reset_hash varchar(64) UNIQUE,
    ADD COLUMN reset_expires_at timestamptz;
