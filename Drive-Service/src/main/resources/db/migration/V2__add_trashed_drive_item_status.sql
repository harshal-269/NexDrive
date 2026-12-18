-- Ensure the persisted item status enum supports the Recycle Bin lifecycle.
-- Existing values are preserved; TRASHED is added as an allowed status.
ALTER TABLE drive_items
    MODIFY COLUMN status
    ENUM('DELETING', 'PENDING', 'READY', 'TRASHED')
    NOT NULL;
