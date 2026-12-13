-- Optional manual setup when not using compose.yml. Run as a MySQL administrator.
CREATE DATABASE IF NOT EXISTS campus_coffee CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'coffee'@'%' IDENTIFIED BY 'coffee_dev_only';
GRANT ALL PRIVILEGES ON campus_coffee.* TO 'coffee'@'%';
-- Spring Boot executes backend/src/main/resources/schema.sql and data.sql on startup.
