-- Optional, so existing tasks stay valid.
ALTER TABLE tasks ADD COLUMN estimated_hours INTEGER
    CHECK (estimated_hours BETWEEN 1 AND 100);
