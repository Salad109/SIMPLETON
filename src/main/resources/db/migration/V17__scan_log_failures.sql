ALTER TABLE scan_log
    ADD COLUMN successful    BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN error_message TEXT;
