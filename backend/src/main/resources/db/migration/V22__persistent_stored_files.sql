-- Migration V22: Persistent file storage in PostgreSQL so uploads survive ephemeral container restarts/redeploys
CREATE TABLE IF NOT EXISTS stored_files (
    stored_filename VARCHAR(512) PRIMARY KEY,
    original_name VARCHAR(512),
    content_type VARCHAR(255),
    file_size BIGINT NOT NULL,
    file_data BYTEA NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
