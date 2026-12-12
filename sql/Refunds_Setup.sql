-- Select the existing Sweet Cream Cafe database.
USE sweet_cream_cafe;


-- ============================================
-- ORDER STATUS EXPANSION
-- ============================================

-- Expand order statuses to distinguish completed
-- orders that have subsequently been refunded.
ALTER TABLE orders
MODIFY COLUMN status ENUM(
    'Pending',
    'Preparing',
    'Completed',
    'Cancelled',
    'Refunded'
) NOT NULL DEFAULT 'Pending';


-- ============================================
-- REFUNDS TABLE
-- ============================================

-- Store full refunds while preserving the original
-- order, payment information, and transaction history.
CREATE TABLE IF NOT EXISTS refunds (
    refund_id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL UNIQUE,
    refund_amount DECIMAL(10,2) NOT NULL,
    refund_method ENUM('Cash', 'Card') NOT NULL,
    refund_reason VARCHAR(255) NOT NULL,
    refund_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (order_id)
        REFERENCES orders(order_id),
    CHECK (refund_amount >= 0),
    CHECK (CHAR_LENGTH(TRIM(refund_reason)) > 0)
);
