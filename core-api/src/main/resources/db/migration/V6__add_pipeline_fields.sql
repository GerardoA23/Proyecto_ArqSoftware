-- V6: Add pipeline processing fields to files table

ALTER TABLE files ADD original_url VARCHAR(500);
ALTER TABLE files ADD encrypted_url VARCHAR(500);
ALTER TABLE files ADD encrypted_aes_key TEXT;
ALTER TABLE files ADD processing_started_at TIMESTAMP;
ALTER TABLE files ADD processing_completed_at TIMESTAMP;
ALTER TABLE files ADD current_pipeline_stage VARCHAR(50);

-- Create index for pipeline stage queries
CREATE INDEX idx_pipeline_stage ON files(current_pipeline_stage);

-- Create file_processing_logs table
CREATE TABLE file_processing_logs (
    id BIGSERIAL PRIMARY KEY,
    file_id VARCHAR(36) NOT NULL,
    stage VARCHAR(50) NOT NULL,
    status VARCHAR(20) NOT NULL,
    message TEXT,
    error_details TEXT,
    processing_time_ms BIGINT,
    retry_count INTEGER DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    completed_at TIMESTAMP
);

-- Create indexes for file_processing_logs
CREATE INDEX idx_file_id ON file_processing_logs(file_id);
CREATE INDEX idx_stage ON file_processing_logs(stage);
CREATE INDEX idx_status ON file_processing_logs(status);
CREATE INDEX idx_created_at ON file_processing_logs(created_at);

-- Add foreign key constraint
ALTER TABLE file_processing_logs
    ADD CONSTRAINT fk_file_processing_logs_file_id
    FOREIGN KEY (file_id) REFERENCES files(id) ON DELETE CASCADE;

-- Add comment to describe the pipeline stages
COMMENT ON COLUMN files.current_pipeline_stage IS 'Current stage: METADATA_EXTRACTION, HASH_GENERATION, ENCRYPTION, STORAGE, COMPLETED, FAILED';
COMMENT ON COLUMN file_processing_logs.stage IS 'Pipeline stage: METADATA_EXTRACTION, HASH_GENERATION, ENCRYPTION, STORAGE';
