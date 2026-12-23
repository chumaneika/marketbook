CREATE TABLE auth_accounts (
    id uuid PRIMARY KEY,
    phone_number varchar(16) NOT NULL UNIQUE,
    password_hash varchar(60) NOT NULL,
    role varchar(20) NOT NULL DEFAULT 'AUTHENTICATED',
    CONSTRAINT auth_accounts_role_check CHECK (role IN ('GUEST', 'AUTHENTICATED', 'ADMIN', 'SENIOR_ADMIN'))
);

CREATE TABLE refresh_sessions (
    id uuid PRIMARY KEY,
    account_id uuid NOT NULL REFERENCES auth_accounts(id) ON DELETE CASCADE,
    token_hash varchar(64) NOT NULL UNIQUE,
    expires_at timestamptz NOT NULL
);

CREATE INDEX refresh_sessions_account_id_idx ON refresh_sessions (account_id);
