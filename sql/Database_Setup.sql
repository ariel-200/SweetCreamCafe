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


-- Populate the cafe menu with missing initial products.
-- Preserve existing products and their current information.
INSERT INTO menu_items (name, description, category, base_price)
SELECT seed.name, seed.description, seed.category, seed.base_price
FROM (
    VALUES

    -- Coffee
    ROW('Espresso', 'Rich and concentrated espresso.', 'Coffee', 2.50),
    ROW('Americano', 'Espresso combined with water.', 'Coffee', 3.00),
    ROW('Latte', 'Espresso combined with milk.', 'Coffee', 4.50),
    ROW('Cappuccino', 'Espresso with steamed milk and milk foam.', 'Coffee', 4.50),
    ROW('Mocha', 'Espresso with milk and chocolate.', 'Coffee', 4.75),
    ROW('Macchiato', 'Espresso with a small amount of milk foam.', 'Coffee', 4.75),
    ROW('Cold Brew', 'Smooth, slow-steeped cold brew coffee.', 'Coffee', 4.00),

    -- Tea
    ROW('Matcha Latte', 'Premium matcha combined with milk.', 'Tea', 5.00),
    ROW('Chai Latte', 'Spiced black tea combined with milk.', 'Tea', 4.50),
    ROW('Green Tea', 'Light and refreshing green tea.', 'Tea', 3.00),
    ROW('Black Tea', 'Rich and flavorful black tea.', 'Tea', 3.00),
    ROW('Herbal Tea', 'A naturally caffeine-free herbal tea blend.', 'Tea', 3.25),

    -- Refreshers
    ROW('Strawberry Refresher', 'Refreshing strawberry fruit beverage.', 'Refreshers', 4.25),
    ROW('Mango Refresher', 'Refreshing tropical mango beverage.', 'Refreshers', 4.25),
    ROW('Pineapple Refresher', 'Refreshing tropical pineapple beverage.', 'Refreshers', 4.25),

    -- Bakery
    ROW('Butter Croissant', 'Flaky and buttery pastry.', 'Bakery', 3.25),
    ROW('Chocolate Croissant', 'Flaky pastry filled with chocolate.', 'Bakery', 3.75),
    ROW('Blueberry Muffin', 'Soft muffin filled with blueberries.', 'Bakery', 3.50),
    ROW('Chocolate Chip Cookie', 'Classic cookie with chocolate chips.', 'Bakery', 2.75),
    ROW('Cinnamon Roll', 'Sweet cinnamon pastry topped with icing.', 'Bakery', 4.00),
    ROW('Banana Bread', 'Moist and flavorful banana bread.', 'Bakery', 3.50),

    -- Holiday
    ROW('Peppermint Mocha', 'Espresso, milk, chocolate, peppermint syrup, and whipped cream.', 'Holiday', 6.25),
    ROW('Gingerbread Latte', 'Espresso, milk, gingerbread syrup, cinnamon, and whipped cream.', 'Holiday', 6.25),
    ROW('Sugar Cookie Latte', 'Espresso, milk, sugar cookie syrup, and festive sprinkles.', 'Holiday', 6.25),
    ROW('White Chocolate Cranberry Matcha', 'Matcha, milk, white chocolate, and cranberry flavoring.', 'Holiday', 6.75),
    ROW('Holiday Hot Chocolate', 'Milk, chocolate, marshmallows, and peppermint topping.', 'Holiday', 5.25),
    
    -- Additional bakery products
	ROW('Vanilla Bean Scone', 'Sweet and buttery vanilla bean scone.', 'Bakery', 3.75),
	ROW('Double Chocolate Muffin', 'Rich chocolate muffin with chocolate chips.', 'Bakery', 3.75)

) AS seed(name, description, category, base_price)
WHERE NOT EXISTS (
    SELECT 1
    FROM menu_items m
    WHERE LOWER(m.name) = LOWER(seed.name)
);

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

