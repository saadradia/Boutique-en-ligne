
-- Création des bases de données
CREATE DATABASE IF NOT EXISTS customer_db CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS product_db CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS order_db CHARACTER SET utf8mb4;

-- Création de l'utilisateur dédié à l'application
CREATE USER IF NOT EXISTS 'boutique'@'localhost'
IDENTIFIED BY 'boutique123';

-- Attribution des droits sur chaque base
GRANT ALL PRIVILEGES ON customer_db.* TO 'boutique'@'localhost';
GRANT ALL PRIVILEGES ON product_db.* TO 'boutique'@'localhost';
GRANT ALL PRIVILEGES ON order_db.* TO 'boutique'@'localhost';

FLUSH PRIVILEGES;
