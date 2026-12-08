-- Migration V28: Employer Organization / Team Member seats
CREATE TABLE IF NOT EXISTS employer_team_members (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    member_user_id UUID REFERENCES app_user(id) ON DELETE SET NULL,
    member_email VARCHAR(255) NOT NULL,
    member_name VARCHAR(150),
    role VARCHAR(40) NOT NULL DEFAULT 'HIRING_MANAGER',
    status VARCHAR(30) NOT NULL DEFAULT 'INVITED',
    invited_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    accepted_at TIMESTAMPTZ,
    CONSTRAINT uq_employer_team_owner_email UNIQUE (owner_user_id, member_email)
);

CREATE INDEX IF NOT EXISTS idx_employer_team_owner ON employer_team_members(owner_user_id);
CREATE INDEX IF NOT EXISTS idx_employer_team_member_email ON employer_team_members(member_email);
