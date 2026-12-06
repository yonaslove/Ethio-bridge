-- Provider payout destination settings for Telebirr, CBE Birr, and Ethiopian bank transfers
CREATE TABLE IF NOT EXISTS provider_payout_settings (
    user_id UUID PRIMARY KEY REFERENCES app_users(id) ON DELETE CASCADE,
    payout_method VARCHAR(40) NOT NULL DEFAULT 'TELEBIRR',
    payout_account VARCHAR(120) NOT NULL,
    payout_account_name VARCHAR(120) NOT NULL,
    bank_name VARCHAR(120),
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
