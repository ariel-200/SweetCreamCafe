-- Select the existing Sweet Cream Cafe database.
USE sweet_cream_cafe;


-- ============================================
-- CUSTOMIZATION TABLES
-- ============================================

-- Store available customization options and prices.
CREATE TABLE IF NOT EXISTS customization_options (
    customization_id INT AUTO_INCREMENT PRIMARY KEY,
    customization_type VARCHAR(50) NOT NULL,
    name VARCHAR(100) NOT NULL,
    additional_price DECIMAL(6,2) NOT NULL DEFAULT 0.00,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE (customization_type, name),
    CHECK (additional_price >= 0)
);

-- Associate customization options with menu products
-- and identify options included in standard recipes.
CREATE TABLE IF NOT EXISTS menu_item_customizations (
    menu_item_id INT NOT NULL,
    customization_id INT NOT NULL,
    default_quantity INT NOT NULL DEFAULT 0,
    PRIMARY KEY (menu_item_id, customization_id),
    FOREIGN KEY (menu_item_id)
        REFERENCES menu_items(menu_item_id),
    FOREIGN KEY (customization_id)
        REFERENCES customization_options(customization_id),
    CHECK (default_quantity >= 0)
);


-- ============================================
-- ORDER TABLES
-- ============================================

-- Store finalized orders, payment information,
-- order totals, and preparation status.
CREATE TABLE IF NOT EXISTS orders (
    order_id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NULL,
    order_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    status ENUM(
        'Pending', 'Preparing', 'Completed', 'Cancelled'
    ) NOT NULL DEFAULT 'Pending',
    subtotal DECIMAL(10,2) NOT NULL,
    tax_rate DECIMAL(5,4) NOT NULL,
    tax_amount DECIMAL(10,2) NOT NULL,
    total_amount DECIMAL(10,2) NOT NULL,
    payment_method ENUM('Cash', 'Card') NOT NULL,
    amount_received DECIMAL(10,2) NOT NULL,
    change_due DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    FOREIGN KEY (customer_id)
        REFERENCES customers(customer_id),
    CHECK (subtotal >= 0),
    CHECK (tax_rate >= 0 AND tax_rate <= 1),
    CHECK (tax_amount >= 0),
    CHECK (total_amount = subtotal + tax_amount),
    CHECK (amount_received >= total_amount),
    CHECK (change_due = amount_received - total_amount)
);

-- Store purchased menu products and preserve
-- their names and prices at the time of purchase.
CREATE TABLE IF NOT EXISTS order_items (
    order_item_id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL,
    menu_item_id INT NOT NULL,
    item_name VARCHAR(100) NOT NULL,
    quantity INT NOT NULL,
    base_price DECIMAL(6,2) NOT NULL,
    unit_price DECIMAL(8,2) NOT NULL,
    line_total DECIMAL(10,2) NOT NULL,
    FOREIGN KEY (order_id)
        REFERENCES orders(order_id),
    FOREIGN KEY (menu_item_id)
        REFERENCES menu_items(menu_item_id),
    CHECK (quantity > 0),
    CHECK (base_price >= 0),
    CHECK (unit_price >= base_price),
    CHECK (line_total = unit_price * quantity)
);

-- Store selected customizations and preserve
-- the customization prices charged at checkout.
CREATE TABLE IF NOT EXISTS order_item_customizations (
    order_item_customization_id INT AUTO_INCREMENT PRIMARY KEY,
    order_item_id INT NOT NULL,
    customization_id INT NOT NULL,
    customization_type VARCHAR(50) NOT NULL,
    customization_name VARCHAR(100) NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    charged_price DECIMAL(6,2) NOT NULL DEFAULT 0.00,
    UNIQUE (order_item_id, customization_id),
    FOREIGN KEY (order_item_id)
        REFERENCES order_items(order_item_id),
    FOREIGN KEY (customization_id)
        REFERENCES customization_options(customization_id),
    CHECK (quantity > 0),
    CHECK (charged_price >= 0)
);



-- ============================================
-- CUSTOMIZATION OPTIONS
-- ============================================

-- Populate available customization options
-- and their additional charges.
INSERT INTO customization_options
    (customization_type, name, additional_price)
VALUES
    -- Drink sizes
    ('Size', 'Small (12 oz)', 0.00),
    ('Size', 'Medium (16 oz)', 0.75),
    ('Size', 'Large (20 oz)', 1.50),

    -- Temperature
    ('Temperature', 'Hot', 0.00),
    ('Temperature', 'Iced', 0.00),

    -- Milk choices
	('Milk', 'Whole Milk', 0.00),
	('Milk', '2% Milk', 0.00),
	('Milk', 'Skim Milk', 0.00),
	('Milk', 'Oat Milk', 0.00),
	('Milk', 'Almond Milk', 0.00),
	('Milk', 'Soy Milk', 0.00),
	('Milk', 'Coconut Milk', 0.00),

    -- Refresher bases
    ('Refresher Base', 'Water', 0.00),
    ('Refresher Base', 'Lemonade', 0.00),
    ('Refresher Base', 'Milk', 0.00),

    -- Sweetness levels
    ('Sweetness', 'None', 0.00),
    ('Sweetness', 'Light', 0.00),
    ('Sweetness', 'Regular', 0.00),
    ('Sweetness', 'Extra', 0.00),

    -- Ice levels
    ('Ice', 'None', 0.00),
    ('Ice', 'Light', 0.00),
    ('Ice', 'Regular', 0.00),
    ('Ice', 'Extra', 0.00),

    -- Espresso shots
    ('Espresso Shot', 'Espresso Shot', 1.00),

    -- Regular syrups
    ('Syrup', 'Vanilla', 0.50),
    ('Syrup', 'Caramel', 0.50),
    ('Syrup', 'Hazelnut', 0.50),
    ('Syrup', 'Chocolate', 0.50),
    ('Syrup', 'White Chocolate', 0.50),
    ('Syrup', 'Brown Sugar', 0.50),

    -- Seasonal syrups
    ('Syrup', 'Peppermint', 0.50),
    ('Syrup', 'Gingerbread', 0.50),
    ('Syrup', 'Sugar Cookie', 0.50),
    ('Syrup', 'Cranberry', 0.50),

    -- Cold foam
    ('Cold Foam', 'Vanilla', 1.50),
    ('Cold Foam', 'Caramel', 1.50),
    ('Cold Foam', 'Chocolate', 1.50),
    ('Cold Foam', 'Sweet Cream', 1.50),

    -- Whipped cream
    ('Topping', 'Whipped Cream', 1.00),

    -- Drizzles
    ('Drizzle', 'Caramel', 0.50),
    ('Drizzle', 'Chocolate', 0.50),
    ('Drizzle', 'White Chocolate', 0.50),

	-- Additional signature toppings
	('Topping', 'Cinnamon', 0.50),
	('Topping', 'Festive Sprinkles', 0.50),
	('Topping', 'Marshmallows', 0.50),
	('Topping', 'Peppermint Topping', 0.50)

ON DUPLICATE KEY UPDATE
    customization_id = customization_id;
    
    
    
-- ============================================
-- PRODUCT CUSTOMIZATION AVAILABILITY
-- ============================================

-- Associate applicable customization options
-- with each menu product.
INSERT INTO menu_item_customizations
    (menu_item_id, customization_id, default_quantity)
SELECT
    m.menu_item_id,
    c.customization_id,
    0
FROM menu_items m
CROSS JOIN customization_options c
WHERE
    m.category IN ('Coffee', 'Tea', 'Refreshers', 'Holiday')
    AND (
        -- Standard drink sizes, except espresso.
        (c.customization_type = 'Size'
            AND m.name <> 'Espresso')

        -- Temperature options.
        OR (c.customization_type = 'Temperature'
            AND m.category <> 'Refreshers'
            AND m.name <> 'Cold Brew')

        OR (c.customization_type = 'Temperature'
            AND c.name = 'Iced'
            AND (m.category = 'Refreshers'
                OR m.name = 'Cold Brew'))

        -- Milk choices, including milk-based refreshers.
        OR (c.customization_type = 'Milk'
            AND m.name <> 'Espresso')

        -- Refresher bases.
        OR (c.customization_type = 'Refresher Base'
            AND m.category = 'Refreshers')

        -- Sweetness and ice preferences.
        OR (c.customization_type IN ('Sweetness', 'Ice')
            AND m.name <> 'Espresso')

        -- Espresso shots for espresso-based drinks.
        OR (c.customization_type = 'Espresso Shot'
            AND m.name IN (
                'Espresso', 'Americano', 'Latte',
                'Cappuccino', 'Mocha', 'Macchiato',
                'Peppermint Mocha', 'Gingerbread Latte',
                'Sugar Cookie Latte'
            ))

        -- Additional flavors and toppings.
        OR (c.customization_type IN (
                'Syrup', 'Cold Foam', 'Topping', 'Drizzle'
            )
            AND m.name <> 'Espresso')
    )
ON DUPLICATE KEY UPDATE
    default_quantity = menu_item_customizations.default_quantity;


-- ============================================
-- DEFAULT DRINK RECIPES
-- ============================================

-- Configure standard selections and ingredients
-- included in each drink's base price.
UPDATE menu_item_customizations mic
JOIN menu_items m
    ON mic.menu_item_id = m.menu_item_id
JOIN customization_options c
    ON mic.customization_id = c.customization_id
SET mic.default_quantity =
    CASE
        -- Standard size.
        WHEN c.customization_type = 'Size'
            AND c.name = 'Small (12 oz)'
            THEN 1

        -- Default temperature.
        WHEN c.customization_type = 'Temperature'
            AND c.name = 'Hot'
            AND m.category <> 'Refreshers'
            AND m.name <> 'Cold Brew'
            THEN 1

        WHEN c.customization_type = 'Temperature'
            AND c.name = 'Iced'
            AND (m.category = 'Refreshers'
                OR m.name = 'Cold Brew')
            THEN 1

        -- Default milk for milk-based drinks.
        WHEN c.customization_type = 'Milk'
            AND c.name = 'Whole Milk'
            AND m.name IN (
                'Latte', 'Cappuccino', 'Mocha',
                'Macchiato', 'Matcha Latte', 'Chai Latte',
                'Peppermint Mocha', 'Gingerbread Latte',
                'Sugar Cookie Latte',
                'White Chocolate Cranberry Matcha',
                'Holiday Hot Chocolate'
            )
            THEN 1

        -- Default refresher base.
        WHEN c.customization_type = 'Refresher Base'
            AND c.name = 'Water'
            THEN 1

        -- Standard sweetness.
        WHEN c.customization_type = 'Sweetness'
            AND c.name = 'Regular'
            THEN 1

        -- Standard ice for cold drinks.
        WHEN c.customization_type = 'Ice'
            AND c.name = 'Regular'
            AND (m.category = 'Refreshers'
                OR m.name = 'Cold Brew')
            THEN 1

        -- Standard espresso shots.
        WHEN c.customization_type = 'Espresso Shot'
            AND m.name = 'Espresso'
            THEN 1

        WHEN c.customization_type = 'Espresso Shot'
            THEN 2

        -- Chocolate-based recipes.
        WHEN c.customization_type = 'Syrup'
            AND c.name = 'Chocolate'
            AND m.name IN (
                'Mocha', 'Peppermint Mocha',
                'Holiday Hot Chocolate'
            )
            THEN 1

        -- Holiday syrup recipes.
        WHEN c.customization_type = 'Syrup'
            AND (
                (m.name = 'Peppermint Mocha'
                    AND c.name = 'Peppermint')
                OR (m.name = 'Gingerbread Latte'
                    AND c.name = 'Gingerbread')
                OR (m.name = 'Sugar Cookie Latte'
                    AND c.name = 'Sugar Cookie')
                OR (m.name = 'White Chocolate Cranberry Matcha'
                    AND c.name IN ('White Chocolate', 'Cranberry'))
            )
            THEN 1

        -- Included holiday toppings.
        WHEN c.customization_type = 'Topping'
            AND (
                (c.name = 'Whipped Cream'
                    AND m.name IN (
                        'Peppermint Mocha', 'Gingerbread Latte'
                    ))
                OR (c.name = 'Cinnamon'
                    AND m.name = 'Gingerbread Latte')
                OR (c.name = 'Festive Sprinkles'
                    AND m.name = 'Sugar Cookie Latte')
                OR (c.name IN (
                        'Marshmallows', 'Peppermint Topping'
                    )
                    AND m.name = 'Holiday Hot Chocolate')
            )
            THEN 1

        ELSE 0
    END;


-- ============================================
-- DATABASE VERIFICATION
-- ============================================

-- Verify that all required tables exist.
SHOW TABLES;
