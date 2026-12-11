-- One-time migration for UTix databases created by the email-only prototype.
-- Existing account rows retain their emails and linked tickets/proposals, but
-- the new app will require them to be recreated or securely reset by an
-- authorized operator because no password was collected before this migration.
USE utix;

ALTER TABLE students
    ADD COLUMN password_salt CHAR(32) NULL,
    ADD COLUMN password_hash CHAR(64) NULL,
    ADD COLUMN password_iterations INT NOT NULL DEFAULT 600000;

ALTER TABLE organizers
    ADD COLUMN password_salt CHAR(32) NULL,
    ADD COLUMN password_hash CHAR(64) NULL,
    ADD COLUMN password_iterations INT NOT NULL DEFAULT 600000;
