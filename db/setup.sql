-- Jednorázová příprava databáze a aplikačního účtu (spustit jako správce MySQL/MariaDB):
--   mysql -u root -p < db/setup.sql
-- Tabulky a výchozí data pak při startu vytvoří aplikace (Flyway).
CREATE DATABASE IF NOT EXISTS sportres CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS 'sportres'@'localhost' IDENTIFIED BY 'sportres';
GRANT ALL PRIVILEGES ON sportres.* TO 'sportres'@'localhost';
