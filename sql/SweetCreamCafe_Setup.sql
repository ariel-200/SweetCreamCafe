-- Create the Sweet Cream Cafe database.
CREATE DATABASE IF NOT EXISTS sweet_cream_cafe;

-- Select the database for use.
USE sweet_cream_cafe;

-- Create the table for cafe menu products.
CREATE TABLE IF NOT EXISTS menu_items (
    menu_item_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255) NOT NULL,
    category VARCHAR(50) NOT NULL,
    base_price DECIMAL(6,2) NOT NULL,
    is_available BOOLEAN NOT NULL DEFAULT TRUE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    CHECK (base_price >= 0)
);

-- Populate the cafe menu with initial products.
INSERT INTO menu_items (name, description, category, base_price)
VALUES

-- Coffee
('Espresso', 'Rich and concentrated espresso.', 'Coffee', 2.50),
('Americano', 'Espresso combined with water.', 'Coffee', 3.00),
('Latte', 'Espresso combined with milk.', 'Coffee', 4.50),
('Cappuccino', 'Espresso with steamed milk and milk foam.', 'Coffee', 4.50),
('Mocha', 'Espresso with milk and chocolate.', 'Coffee', 4.75),
('Macchiato', 'Espresso with a small amount of milk foam.', 'Coffee', 4.75),
('Cold Brew', 'Smooth, slow-steeped cold brew coffee.', 'Coffee', 4.00),

-- Tea
('Matcha Latte', 'Premium matcha combined with milk.', 'Tea', 5.00),
('Chai Latte', 'Spiced black tea combined with milk.', 'Tea', 4.50),
('Green Tea', 'Light and refreshing green tea.', 'Tea', 3.00),
('Black Tea', 'Rich and flavorful black tea.', 'Tea', 3.00),
('Herbal Tea', 'A naturally caffeine-free herbal tea blend.', 'Tea', 3.25),

-- Refreshers
('Strawberry Refresher', 'Refreshing strawberry fruit beverage.', 'Refreshers', 4.25),
('Mango Refresher', 'Refreshing tropical mango beverage.', 'Refreshers', 4.25),
('Pineapple Refresher', 'Refreshing tropical pineapple beverage.', 'Refreshers', 4.25),

-- Bakery
('Butter Croissant', 'Flaky and buttery pastry.', 'Bakery', 3.25),
('Chocolate Croissant', 'Flaky pastry filled with chocolate.', 'Bakery', 3.75),
('Blueberry Muffin', 'Soft muffin filled with blueberries.', 'Bakery', 3.50),
('Chocolate Chip Cookie', 'Classic cookie with chocolate chips.', 'Bakery', 2.75),
('Cinnamon Roll', 'Sweet cinnamon pastry topped with icing.', 'Bakery', 4.00),
('Banana Bread', 'Moist and flavorful banana bread.', 'Bakery', 3.50),

-- Holiday
('Peppermint Mocha', 'Espresso, milk, chocolate, peppermint syrup, and whipped cream.', 'Holiday', 6.25),
('Gingerbread Latte', 'Espresso, milk, gingerbread syrup, cinnamon, and whipped cream.', 'Holiday', 6.25),
('Sugar Cookie Latte', 'Espresso, milk, sugar cookie syrup, and festive sprinkles.', 'Holiday', 6.25),
('White Chocolate Cranberry Matcha', 'Matcha, milk, white chocolate, and cranberry flavoring.', 'Holiday', 6.75),
('Holiday Hot Chocolate', 'Milk, chocolate, marshmallows, and peppermint topping.', 'Holiday', 5.25);

-- Retrieve all cafe menu products.
SELECT * FROM menu_items;

-- Create the customers table.
CREATE TABLE IF NOT EXISTS customers (
    customer_id INT AUTO_INCREMENT PRIMARY KEY,
    first_name VARCHAR(50) NOT NULL,
    last_name VARCHAR(50) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

