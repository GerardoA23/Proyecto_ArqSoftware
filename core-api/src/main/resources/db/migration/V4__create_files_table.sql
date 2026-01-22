-- Create files table
CREATE TABLE IF NOT EXISTS files (
    id VARCHAR(36) PRIMARY KEY,
    filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    size BIGINT NOT NULL,
    upload_date TIMESTAMP NOT NULL,
    user_id VARCHAR(36) NOT NULL,
    file_data BYTEA NOT NULL,
    hash VARCHAR(64),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    description VARCHAR(500),
    CONSTRAINT chk_status CHECK (status IN ('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED'))
);

-- Create indexes for performance
CREATE INDEX idx_user_id ON files(user_id);
CREATE INDEX idx_hash ON files(hash);
CREATE INDEX idx_status ON files(status);
CREATE INDEX idx_upload_date ON files(upload_date);

-- Add comment to table
COMMENT ON TABLE files IS 'Stores uploaded files with metadata';
COMMENT ON COLUMN files.id IS 'Unique file identifier (UUID)';
COMMENT ON COLUMN files.filename IS 'Original filename';
COMMENT ON COLUMN files.content_type IS 'MIME type of the file';
COMMENT ON COLUMN files.size IS 'File size in bytes';
COMMENT ON COLUMN files.upload_date IS 'When the file was uploaded';
COMMENT ON COLUMN files.user_id IS 'User who uploaded the file';
COMMENT ON COLUMN files.file_data IS 'Binary file content';
COMMENT ON COLUMN files.hash IS 'SHA-256 hash of the file for deduplication';
COMMENT ON COLUMN files.status IS 'Current status of the file';
COMMENT ON COLUMN files.description IS 'Optional description provided by user';
