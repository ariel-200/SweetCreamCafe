package cafe.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;

import cafe.logging.ApplicationLogger;
import cafe.models.Order;
import cafe.models.OrderItem;
import cafe.models.Payment;
import cafe.models.SelectedCustomization;

/**
 * Handles database operations related to customer orders. Uses database
 * transactions to maintain order data integrity.
 */
public class OrderDAO {

	/**
	 * Saves an order, its items, and selected customizations within a single
	 * database transaction.
	 *
	 * Returns the generated order ID after successful completion.
	 */
	public int saveOrder(Order order, Payment payment) throws SQLException {

		// Validate the order and payment before saving.
		if (order == null || order.isEmpty()) {
			throw new IllegalArgumentException("Cannot save an empty order.");
		}

		if (payment == null || payment.getTotalAmount().compareTo(order.getTotalAmount()) != 0) {
			throw new IllegalArgumentException("Payment does not match the order total.");
		}

		int orderId;

		try (Connection connection = DatabaseConnection.getConnection()) {

			// Begin the database transaction.
			connection.setAutoCommit(false);

			try {
				// Save the main order record.
				orderId = insertOrder(connection, order, payment);

				// Save each order item and its customizations.
				for (OrderItem item : order.getItems()) {

					int orderItemId = insertOrderItem(connection, orderId, item);

					insertCustomizations(connection, orderItemId, item);
				}

				// Commit only after all records are saved.
				connection.commit();

			} catch (SQLException | RuntimeException exception) {

				// Roll back all changes if any operation fails.
				try {
					connection.rollback();

				} catch (SQLException rollbackException) {
					exception.addSuppressed(rollbackException);
				}

				ApplicationLogger.severe("Order transaction failed: " + exception.getMessage());

				throw exception;
			}
		}

		ApplicationLogger.info("Successfully saved order ID " + orderId + ".");

		return orderId;
	}

	/**
	 * Inserts the main order record and returns its generated ID.
	 */
	private int insertOrder(Connection connection, Order order, Payment payment) throws SQLException {

		String sql = """
				INSERT INTO orders (
				    customer_id, status, subtotal,
				    tax_rate, tax_amount, total_amount,
				    payment_method, amount_received, change_due
				)
				VALUES (?, 'Pending', ?, ?, ?, ?, ?, ?, ?)
				""";

		try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

			// Guest orders do not require a customer record.
			if (order.isGuest()) {
				statement.setNull(1, Types.INTEGER);
			} else {
				statement.setInt(1, order.getCustomer().getCustomerId());
			}

			statement.setBigDecimal(2, order.getSubtotal());
			statement.setBigDecimal(3, order.getTaxRate());
			statement.setBigDecimal(4, order.getTaxAmount());
			statement.setBigDecimal(5, order.getTotalAmount());
			statement.setString(6, payment.getPaymentMethod());
			statement.setBigDecimal(7, payment.getAmountReceived());
			statement.setBigDecimal(8, payment.getChangeDue());

			statement.executeUpdate();

			return getGeneratedId(statement);
		}
	}

	/**
	 * Inserts an order item and preserves its product name and pricing at the time
	 * of purchase.
	 */
	private int insertOrderItem(Connection connection, int orderId, OrderItem item) throws SQLException {

		String sql = """
				INSERT INTO order_items (
				    order_id, menu_item_id, item_name,
				    quantity, base_price, unit_price, line_total
				)
				VALUES (?, ?, ?, ?, ?, ?, ?)
				""";

		try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

			statement.setInt(1, orderId);
			statement.setInt(2, item.getMenuItem().getMenuItemId());
			statement.setString(3, item.getMenuItem().getName());
			statement.setInt(4, item.getQuantity());
			statement.setBigDecimal(5, item.getMenuItem().getBasePrice());
			statement.setBigDecimal(6, item.getUnitPrice());
			statement.setBigDecimal(7, item.getLineTotal());

			statement.executeUpdate();

			return getGeneratedId(statement);
		}
	}

	/**
	 * Saves selected customizations for an order item. Preserves customization
	 * names, quantities, and charges.
	 */
	private void insertCustomizations(Connection connection, int orderItemId, OrderItem item) throws SQLException {

		String sql = """
				INSERT INTO order_item_customizations (
				    order_item_id, customization_id,
				    customization_type, customization_name,
				    quantity, charged_price
				)
				VALUES (?, ?, ?, ?, ?, ?)
				""";

		try (PreparedStatement statement = connection.prepareStatement(sql)) {

			for (SelectedCustomization customization : item.getCustomizations()) {

				// Skip unselected or removed customizations.
				if (customization.getQuantity() == 0) {
					continue;
				}

				statement.setInt(1, orderItemId);
				statement.setInt(2, customization.getOption().getCustomizationId());
				statement.setString(3, customization.getOption().getCustomizationType());
				statement.setString(4, customization.getOption().getName());
				statement.setInt(5, customization.getQuantity());
				statement.setBigDecimal(6, customization.getAdditionalCharge());

				statement.addBatch();
			}

			// Insert all selected customizations together.
			statement.executeBatch();
		}
	}

	/**
	 * Retrieves the generated primary key following an insert.
	 */
	private int getGeneratedId(PreparedStatement statement) throws SQLException {

		try (ResultSet keys = statement.getGeneratedKeys()) {

			if (keys.next()) {
				return keys.getInt(1);
			}

			throw new SQLException("Unable to retrieve generated record ID.");
		}
	}
}
