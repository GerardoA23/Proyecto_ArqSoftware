-- Add tags column to files table
ALTER TABLE files
ADD COLUMN tags VARCHAR(500);

-- Create index for tags search
CREATE INDEX idx_files_tags ON files(tags);

COMMENT ON COLUMN files.tags IS 'Tags/categorías del archivo separadas por comas';
