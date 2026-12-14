-- Optional manager PIN (PBKDF2 hash and salt, both hex). NULL means no PIN is configured.
ALTER TABLE app_config ADD COLUMN manager_pin_hash TEXT;
ALTER TABLE app_config ADD COLUMN manager_pin_salt TEXT;

-- ticket_number already has a UNIQUE constraint, which creates its own index.
DROP INDEX IF EXISTS idx_sale_ticket_number;
