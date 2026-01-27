-- Migration script to create file_notifications table
-- Database: PostgreSQL
-- Purpose: Store persistent file sharing notifications

CREATE TABLE IF NOT EXISTS file_notifications (
    id UUID PRIMARY KEY,
    file_id UUID NOT NULL,
    filename VARCHAR(500) NOT NULL,
    content_type VARCHAR(255),
    file_size BIGINT,
    shared_by_username VARCHAR(100) NOT NULL,
    shared_by_email VARCHAR(255),
    recipient_username VARCHAR(100) NOT NULL,
    message VARCHAR(1000),
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at TIMESTAMP
);

-- Create indexes for better performance
CREATE INDEX IF NOT EXISTS idx_recipient_username ON file_notifications(recipient_username);
CREATE INDEX IF NOT EXISTS idx_read_status ON file_notifications(is_read);
CREATE INDEX IF NOT EXISTS idx_created_at ON file_notifications(created_at);

-- Optional: Create composite index for unread notifications query
CREATE INDEX IF NOT EXISTS idx_recipient_unread ON file_notifications(recipient_username, is_read) WHERE is_read = false;

-- Add comments
COMMENT ON TABLE file_notifications IS 'Stores persistent file sharing notifications';
COMMENT ON COLUMN file_notifications.id IS 'Unique notification identifier';
COMMENT ON COLUMN file_notifications.file_id IS 'Reference to the shared file';
COMMENT ON COLUMN file_notifications.recipient_username IS 'Username of the recipient';
COMMENT ON COLUMN file_notifications.is_read IS 'Whether the notification has been read';
COMMENT ON COLUMN file_notifications.created_at IS 'Timestamp when file was shared';
COMMENT ON COLUMN file_notifications.read_at IS 'Timestamp when notification was marked as read';
