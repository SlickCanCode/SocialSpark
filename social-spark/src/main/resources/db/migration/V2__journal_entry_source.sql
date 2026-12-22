ALTER TABLE journal_entries
    ADD COLUMN source VARCHAR(5) DEFAULT 'TEXT' NOT NULL
    CHECK (source IN ('TEXT', 'VOICE'));
