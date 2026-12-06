-- Destructive development-only reset.
-- The backend applies the Flyway migrations again on its next startup.
DROP SCHEMA public CASCADE;
CREATE SCHEMA public;
