-- One-time setup of the database and application account (run as a MySQL/MariaDB admin):
--   mysql -u root -p < db/setup.sql
-- Tables and seed data are then created by the application on startup (Flyway).
CREATE DATABASE IF NOT EXISTS sportres CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS 'sportres'@'localhost' IDENTIFIED BY 'sportres';
GRANT ALL PRIVILEGES ON sportres.* TO 'sportres'@'localhost';
