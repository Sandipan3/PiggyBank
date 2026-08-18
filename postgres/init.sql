-- ==========================================================
-- Create databases for each microservice
-- This script runs ONLY when PostgreSQL is initialized
-- ==========================================================

CREATE DATABASE user_service_db;
CREATE DATABASE account_service_db;
CREATE DATABASE transaction_service_db;

-- ==========================================================
-- Grant ownership and privileges to admin user
-- ==========================================================

ALTER DATABASE user_service_db OWNER TO admin;
ALTER DATABASE account_service_db OWNER TO admin;
ALTER DATABASE transaction_service_db OWNER TO admin;

GRANT ALL PRIVILEGES ON DATABASE user_service_db TO admin;
GRANT ALL PRIVILEGES ON DATABASE account_service_db TO admin;
GRANT ALL PRIVILEGES ON DATABASE transaction_service_db TO admin;