-- Run as postgres superuser
-- Creates the depwatch role and database if they don't already exist

DO $$
BEGIN
  IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'depwatch') THEN
    CREATE USER depwatch WITH PASSWORD 'depwatch';
    RAISE NOTICE 'Created user depwatch';
  ELSE
    RAISE NOTICE 'User depwatch already exists';
  END IF;
END
$$;

SELECT 'CREATE DATABASE depwatch OWNER depwatch ENCODING ''UTF8'''
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'depwatch')
\gexec

GRANT ALL PRIVILEGES ON DATABASE depwatch TO depwatch;
