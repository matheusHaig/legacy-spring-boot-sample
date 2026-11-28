-- PostgreSQL: stop all application instances and back up the database first.
-- Execute with psql --single-transaction -v ON_ERROR_STOP=1.
ALTER TABLE inventory ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE orders ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE inventory_reservations ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE orders ALTER COLUMN order_number TYPE VARCHAR(40);
