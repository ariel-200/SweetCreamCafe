package cafe.database;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import cafe.logging.ApplicationLogger;
import cafe.models.Order;
import cafe.models.OrderItem;
import cafe.models.Payment;
import cafe.models.SavedOrder;
import cafe.models.SavedOrder.Refund;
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
				// Verify that every product is still eligible for purchase.
				validateProductsForCheckout(connection, order);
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
	 * Revalidates products and locks their records until checkout completes.
	 */
	private void validateProductsForCheckout(Connection connection, Order order) throws SQLException {

		String sql = """
				SELECT category, is_available, is_active
				FROM menu_items
				WHERE menu_item_id = ?
				FOR UPDATE
				""";

		// Lock products in a consistent order.
		List<OrderItem> items = new ArrayList<>(order.getItems());
		items.sort(Comparator.comparingInt(item -> item.getMenuItem().getMenuItemId()));

		try (PreparedStatement statement = connection.prepareStatement(sql)) {

			for (OrderItem item : items) {

				statement.setInt(1, item.getMenuItem().getMenuItemId());

				try (ResultSet results = statement.executeQuery()) {

					String name = item.getMenuItem().getName();

					if (!results.next() || !results.getBoolean("is_available") || !results.getBoolean("is_active")) {

						throw new IllegalArgumentException(
								name + " is no longer available. Remove it from the current order.");
					}

					if (!item.getMenuItem().getCategory().equals(results.getString("category"))) {

						throw new IllegalArgumentException(
								name + " has changed categories. Remove it and add it again.");
					}
				}
			}
		}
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

		return getOrders(status, orderId, customerName, false, null, false, null, null);
	}

	/**
	 * Retrieves saved orders within the requested date range. Null dates allow
	 * unrestricted retrieval.
	 */
	public List<SavedOrder> getOrdersByDateRange(LocalDate startDate, LocalDate endDate) throws SQLException {

		if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
			throw new IllegalArgumentException("Start date cannot be after end date.");
		}

		return getOrders(null, null, null, false, null, false, startDate, endDate);
	}

	/**
	 * Retrieves saved orders using optional status, order ID, customer name, and
	 * refund filters.
	 */
	private List<SavedOrder> getOrders(String status, Integer orderId, String customerName, boolean refundedOnly,
			Integer customerId, boolean previousOnly, LocalDate startDate, LocalDate endDate) throws SQLException {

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

		// Include only orders with an associated refund when requested.
		if (refundedOnly) {
			sql.append("""
					 AND EXISTS (
					     SELECT 1
					     FROM refunds r
					     WHERE r.order_id = o.order_id
					 )
					""");
		}

		// Filter orders by the selected customer's unique ID.
		if (customerId != null) {
			sql.append(" AND o.customer_id = ?");
			parameters.add(customerId);
		}

		// Exclude orders that are still being prepared or awaiting preparation.
		if (previousOnly) {
			sql.append(" AND o.status IN ('Completed', 'Cancelled', 'Refunded')");
		}

		// Filter orders by the requested date range.
		if (startDate != null) {
			sql.append(" AND o.order_date >= ?");
			parameters.add(Timestamp.valueOf(startDate.atStartOfDay()));
		}

		if (endDate != null) {
			sql.append(" AND o.order_date < ?");
			parameters.add(Timestamp.valueOf(endDate.plusDays(1).atStartOfDay()));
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
	 * Retrieves all orders with associated refund records.
	 */
	public List<SavedOrder> getRefundedOrders() throws SQLException {

		return getOrders(null, null, null, true, null, false, null, null);
	}

	/**
	 * Retrieves previous orders belonging to a specific customer, excluding orders
	 * that are still active.
	 */
	public List<SavedOrder> getPreviousOrdersByCustomer(int customerId) throws SQLException {

		if (customerId <= 0) {
			throw new IllegalArgumentException("Invalid customer ID.");
		}

		return getOrders(null, null, null, false, customerId, true, null, null);
	}

	/**
	 * Searches saved orders by customer name and optional status.
	 */
	public List<SavedOrder> searchOrders(String customerName, String status) throws SQLException {

		return getOrders(status, null, customerName);
	}

	/**
	 * Converts a database record into a saved order.
	 */
	private SavedOrder mapSavedOrder(ResultSet results) throws SQLException {

		Timestamp completedAt = results.getTimestamp("completed_at");

		return new SavedOrder(results.getInt("order_id"), results.getObject("customer_id", Integer.class),
				results.getString("customer_name"), results.getTimestamp("order_date").toLocalDateTime(),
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
				SELECT order_item_id, menu_item_id, item_name, quantity,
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

					items.add(new SavedOrderItem(orderItemId, results.getInt("menu_item_id"),
							results.getString("item_name"), results.getInt("quantity"),
							results.getBigDecimal("base_price"), results.getBigDecimal("unit_price"),
							results.getBigDecimal("line_total"), getSavedCustomizations(connection, orderItemId)));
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

	/**
	 * Processes a full refund and updates the original order status within a single
	 * database transaction.
	 *
	 * Active orders become Cancelled, while completed orders become Refunded.
	 * Original order and payment information is preserved.
	 */
	public boolean processRefund(int orderId, String expectedStatus, String reason) throws SQLException {

		// Validate the refund request.
		if (orderId <= 0) {
			throw new IllegalArgumentException("Invalid order ID.");
		}

		if (reason == null || reason.isBlank() || reason.trim().length() > 255) {
			throw new IllegalArgumentException("A valid refund reason is required.");
		}

		String selectSql = """
				SELECT status, total_amount, payment_method
				FROM orders
				WHERE order_id = ?
				FOR UPDATE
				""";

		String insertSql = """
				INSERT INTO refunds (
				    order_id, refund_amount, refund_method, refund_reason
				)
				VALUES (?, ?, ?, ?)
				""";

		String updateSql = """
				UPDATE orders
				SET status = ?
				WHERE order_id = ?
				""";

		try (Connection connection = DatabaseConnection.getConnection()) {

			connection.setAutoCommit(false);

			try {

				String currentStatus;
				String paymentMethod;
				BigDecimal refundAmount;

				// Lock and retrieve the original order to prevent
				// simultaneous status changes or duplicate refunds.
				try (PreparedStatement statement = connection.prepareStatement(selectSql)) {

					statement.setInt(1, orderId);

					try (ResultSet results = statement.executeQuery()) {

						if (!results.next()) {
							connection.rollback();
							return false;
						}

						currentStatus = results.getString("status");
						refundAmount = results.getBigDecimal("total_amount");
						paymentMethod = results.getString("payment_method");
					}
				}

				// Ensure the order status has not changed since employee confirmation.
				if (!currentStatus.equals(expectedStatus)) {
					connection.rollback();
					return false;
				}

				// Determine the appropriate final order status.
				String newStatus = switch (currentStatus) {
				case "Pending", "Preparing" -> "Cancelled";
				case "Completed" -> "Refunded";
				default -> null;
				};

				// Reject orders that are not eligible for a refund.
				if (newStatus == null) {
					connection.rollback();
					return false;
				}

				// Record the full refund using the original payment details.
				try (PreparedStatement statement = connection.prepareStatement(insertSql)) {

					statement.setInt(1, orderId);
					statement.setBigDecimal(2, refundAmount);
					statement.setString(3, paymentMethod);
					statement.setString(4, reason.trim());

					if (statement.executeUpdate() != 1) {
						throw new SQLException("Unable to save refund.");
					}
				}

				// Update the original order without removing its history.
				try (PreparedStatement statement = connection.prepareStatement(updateSql)) {

					statement.setString(1, newStatus);
					statement.setInt(2, orderId);

					if (statement.executeUpdate() != 1) {
						throw new SQLException("Unable to update order status.");
					}
				}

				// Commit only after both operations succeed.
				connection.commit();

				ApplicationLogger.info("Order ID " + orderId + " successfully " + newStatus.toLowerCase()
						+ ". Refund amount: $" + refundAmount);

				return true;

			} catch (SQLException | RuntimeException exception) {

				// Roll back both operations if either operation fails.
				try {
					connection.rollback();

				} catch (SQLException rollbackException) {
					exception.addSuppressed(rollbackException);
				}

				ApplicationLogger.severe("Refund transaction failed: " + exception.getMessage());

				throw exception;
			}
		}
	}

	/**
	 * Retrieves the refund associated with an order. Returns null if no refund
	 * exists.
	 */
	public Refund getRefund(int orderId) throws SQLException {

		String sql = """
				SELECT refund_id, order_id, refund_amount,
				    refund_method, refund_reason, refund_date
				FROM refunds
				WHERE order_id = ?
				""";

		try (Connection connection = DatabaseConnection.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setInt(1, orderId);

			try (ResultSet results = statement.executeQuery()) {

				if (results.next()) {

					return mapRefund(results);
				}
			}
		}

		return null;
	}

	/**
	 * Retrieves refunds processed within the requested date range. Null dates allow
	 * unrestricted retrieval.
	 */
	public List<Refund> getRefundsByDateRange(LocalDate startDate, LocalDate endDate) throws SQLException {

		if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
			throw new IllegalArgumentException("Start date cannot be after end date.");
		}

		StringBuilder sql = new StringBuilder("""
				SELECT refund_id, order_id, refund_amount,
				    refund_method, refund_reason, refund_date
				FROM refunds
				WHERE 1 = 1
				""");

		List<Object> parameters = new ArrayList<>();

		// Filter by the date the refund was processed.
		if (startDate != null) {
			sql.append(" AND refund_date >= ?");
			parameters.add(Timestamp.valueOf(startDate.atStartOfDay()));
		}

		if (endDate != null) {
			sql.append(" AND refund_date < ?");
			parameters.add(Timestamp.valueOf(endDate.plusDays(1).atStartOfDay()));
		}

		sql.append(" ORDER BY refund_date DESC, refund_id DESC");

		List<Refund> refunds = new ArrayList<>();

		try (Connection connection = DatabaseConnection.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql.toString())) {

			for (int i = 0; i < parameters.size(); i++) {
				statement.setObject(i + 1, parameters.get(i));
			}

			try (ResultSet results = statement.executeQuery()) {

				while (results.next()) {
					refunds.add(mapRefund(results));
				}
			}
		}

		ApplicationLogger.info("Retrieved " + refunds.size() + " refund records.");

		return refunds;
	}

	/**
	 * Converts a database record into a saved refund.
	 */
	private Refund mapRefund(ResultSet results) throws SQLException {

		return new Refund(results.getInt("refund_id"), results.getInt("order_id"),
				results.getBigDecimal("refund_amount"), results.getString("refund_method"),
				results.getString("refund_reason"), results.getTimestamp("refund_date").toLocalDateTime());
	}

}
