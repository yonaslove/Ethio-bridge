-- Migration V27: Provider Wallet Withdrawal requests & Escrow milestone auto-release countdown
CREATE TABLE IF NOT EXISTS wallet_withdrawals (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    provider_user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    amount NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
    currency VARCHAR(10) NOT NULL DEFAULT 'ETB',
    payout_method VARCHAR(40) NOT NULL,
    payout_account VARCHAR(120) NOT NULL,
    payout_account_name VARCHAR(120) NOT NULL,
    bank_name VARCHAR(120),
    transfer_ref VARCHAR(100) NOT NULL UNIQUE,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    gateway_response TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    settled_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_wallet_withdrawals_provider ON wallet_withdrawals(provider_user_id, created_at DESC);

ALTER TABLE contract_milestone ADD COLUMN IF NOT EXISTS auto_release_at TIMESTAMPTZ;
