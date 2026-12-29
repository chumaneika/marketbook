CREATE TABLE auth_accounts (
    id uuid PRIMARY KEY,
    phone_number varchar(16) NOT NULL UNIQUE,
    password_hash varchar(60) NOT NULL,
    role varchar(20) NOT NULL DEFAULT 'AUTHENTICATED',
    internal_id bigint GENERATED ALWAYS AS IDENTITY UNIQUE,
    blocked boolean NOT NULL DEFAULT false,
    recovery_email varchar(255),
    pending_email varchar(255),
    verification_hash varchar(64),
    verification_expires_at timestamptz,
    reset_hash varchar(64) UNIQUE,
    reset_expires_at timestamptz,
    CONSTRAINT auth_accounts_role_check CHECK (role IN ('GUEST', 'AUTHENTICATED', 'ADMIN', 'SENIOR_ADMIN'))
);

CREATE TABLE refresh_sessions (
    id uuid PRIMARY KEY,
    account_id uuid NOT NULL REFERENCES auth_accounts(id) ON DELETE CASCADE,
    token_hash varchar(64) NOT NULL UNIQUE,
    expires_at timestamptz NOT NULL,
    internal_id bigint GENERATED ALWAYS AS IDENTITY UNIQUE
);

CREATE INDEX refresh_sessions_account_id_idx ON refresh_sessions (account_id);

CREATE TABLE account_outbox (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_uuid UUID NOT NULL UNIQUE
);
