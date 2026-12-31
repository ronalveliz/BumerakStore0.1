ALTER TABLE users
    ADD COLUMN recovery_digest varchar(64),
    ADD COLUMN recovery_until timestamptz,
    ADD COLUMN recovery_version integer NOT NULL DEFAULT 0;
