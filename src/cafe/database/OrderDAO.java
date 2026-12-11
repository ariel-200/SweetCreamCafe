package cafe.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import cafe.logging.ApplicationLogger;
import cafe.models.Order;
import cafe.models.OrderItem;
import cafe.models.Payment;
import cafe.models.SavedOrder;
import cafe.models.SavedOrder.SavedCustomization;
import cafe.models.SavedOrder.SavedOrderItem;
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

	/**
	 * Retrieves saved orders using optional status, order ID, and customer name
	 * filters.
	 */
	public List<SavedOrder> getOrders(String status, Integer orderId, String customerName) throws SQLException {

		StringBuilder sql = new StringBuilder("""
				SELECT o.*,
				    COALESCE(CONCAT(c.first_name, ' ', c.last_name), 'Guest') AS customer_name
				FROM orders o
				LEFT JOIN customers c ON o.customer_id = c.customer_id
				WHERE 1 = 1
				""");

		List<Object> parameters = new ArrayList<>();

		// Apply only the requested search filters.
		if (status != null) {
			sql.append(" AND o.status = ?");
			parameters.add(status);
		}

		if (orderId != null) {
			sql.append(" AND o.order_id = ?");
			parameters.add(orderId);
		}

		if (customerName != null && !customerName.isBlank()) {
			sql.append("""
					 AND COALESCE(CONCAT(c.first_name, ' ', c.last_name), 'Guest') LIKE ?
					""");
			parameters.add("%" + customerName.trim() + "%");
		}

		sql.append(" ORDER BY o.order_date DESC, o.order_id DESC");

		List<SavedOrder> orders = new ArrayList<>();

		try (Connection connection = DatabaseConnection.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql.toString())) {

			for (int i = 0; i < parameters.size(); i++) {
				statement.setObject(i + 1, parameters.get(i));
			}

			try (ResultSet results = statement.executeQuery()) {

				while (results.next()) {
					orders.add(mapSavedOrder(results));
				}
			}
		}

		ApplicationLogger.info("Retrieved " + orders.size() + " saved orders.");

		return orders;
	}

	/**
	 * Retrieves all orders with the specified status.
	 */
	public List<SavedOrder> getOrdersByStatus(String status) throws SQLException {

		return getOrders(status, null, null);
	}

	/**
	 * Retrieves a single saved order by its ID.
	 */
	public SavedOrder getOrderById(int orderId) throws SQLException {

		List<SavedOrder> orders = getOrders(null, orderId, null);

		return orders.isEmpty() ? null : orders.get(0);
	}

	/**
	 * Searches saved orders by customer name and optional status.
	 */
	public List<SavedOrder> searchOrders(String customerName, String status) throws SQLException {

		return getOrders(status, null, customerName);
	}

	/**
	 * Converts a database record into a saved order model.
	 */
	private SavedOrder mapSavedOrder(ResultSet results) throws SQLException {

		Timestamp completedAt = results.getTimestamp("completed_at");

		return new SavedOrder(results.getInt("order_id"), results.getString("customer_name"),
				results.getTimestamp("order_date").toLocalDateTime(),
				completedAt == null ? null : completedAt.toLocalDateTime(), results.getString("status"),
				results.getBigDecimal("subtotal"), results.getBigDecimal("tax_amount"),
				results.getBigDecimal("total_amount"), results.getString("payment_method"),
				results.getBigDecimal("amount_received"), results.getBigDecimal("change_due"));
	}

	/**
	 * Retrieves purchased products and their original customizations.
	 */
	public List<SavedOrderItem> getOrderItems(int orderId) throws SQLException {

		String sql = """
				SELECT order_item_id, item_name, quantity,
				    base_price, unit_price, line_total
				FROM order_items
				WHERE order_id = ?
				ORDER BY order_item_id
				""";

		List<SavedOrderItem> items = new ArrayList<>();

		try (Connection connection = DatabaseConnection.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setInt(1, orderId);

			try (ResultSet results = statement.executeQuery()) {

				while (results.next()) {

					int orderItemId = results.getInt("order_item_id");

					items.add(new SavedOrderItem(orderItemId, results.getString("item_name"),
							results.getInt("quantity"), results.getBigDecimal("base_price"),
							results.getBigDecimal("unit_price"), results.getBigDecimal("line_total"),
							getSavedCustomizations(connection, orderItemId)));
				}
			}
		}

		return items;
	}

	/**
	 * Retrieves the original customization selections for a purchased item.
	 */
	private List<SavedCustomization> getSavedCustomizations(Connection connection, int orderItemId)
			throws SQLException {

		String sql = """
				SELECT customization_type, customization_name,
				    quantity, charged_price
				FROM order_item_customizations
				WHERE order_item_id = ?
				ORDER BY order_item_customization_id
				""";

		List<SavedCustomization> customizations = new ArrayList<>();

		try (PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setInt(1, orderItemId);

			try (ResultSet results = statement.executeQuery()) {

				while (results.next()) {

					customizations.add(new SavedCustomization(results.getString("customization_type"),
							results.getString("customization_name"), results.getInt("quantity"),
							results.getBigDecimal("charged_price")));
				}
			}
		}

		return customizations;
	}

	/**
	 * Advances an active order to its next valid preparation status. Records the
	 * completion date when an order is completed.
	 */
	public boolean updateOrderStatus(SavedOrder order) throws SQLException {

		if (order == null || !order.isActive()) {
			throw new IllegalArgumentException("Only active orders can be updated.");
		}

		String nextStatus = order.getNextStatus();

		String sql = """
				UPDATE orders
				SET status = ?,
				    completed_at = CASE
				        WHEN ? = 'Completed' THEN CURRENT_TIMESTAMP
				        ELSE completed_at
				    END
				WHERE order_id = ? AND status = ?
				""";

		try (Connection connection = DatabaseConnection.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setString(1, nextStatus);
			statement.setString(2, nextStatus);
			statement.setInt(3, order.orderId());
			statement.setString(4, order.status());

			boolean updated = statement.executeUpdate() > 0;

			if (updated) {
				ApplicationLogger.info("Order ID " + order.orderId() + " updated to " + nextStatus + ".");
			}

			return updated;
		}
	}

}
