-- Lab 1.2 database script (as provided in the lab sheet).
-- Docker runs this automatically the first time the MySQL container starts.

CREATE DATABASE store_db;
USE store_db;

CREATE TABLE categories (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    description TEXT
);

CREATE TABLE products (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    price DECIMAL(10, 2) NOT NULL,
    category_id INT,
    FOREIGN KEY (category_id) REFERENCES categories(id)
);

CREATE TABLE users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE
);

INSERT INTO categories (name, description) VALUES
('Electronics', 'Devices and gadgets'),
('Clothing', 'Apparel and accessories'),
('Home & Kitchen', 'Appliances and tools for home');

INSERT INTO products (name, description, price, category_id) VALUES
('Smartphone', 'Latest model smartphone with high resolution camera', 699.99, 1),
('Laptop', 'Lightweight laptop with powerful performance', 999.99, 1),
('T-Shirt', 'Cotton t-shirt available in multiple colors', 19.99, 2),
('Coffee Maker', 'Brews coffee in minutes with programmable settings', 49.99, 3);
