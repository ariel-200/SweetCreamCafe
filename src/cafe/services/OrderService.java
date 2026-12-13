package cafe.services;

import java.sql.SQLException;
import java.util.List;

import cafe.database.CustomizationDAO;
import cafe.database.OrderDAO;
import cafe.logging.ApplicationLogger;
import cafe.models.Customer;
import cafe.models.CustomizationOption;
import cafe.models.MenuItem;
import cafe.models.Order;
import cafe.models.OrderItem;
import cafe.models.SavedOrder;
import cafe.models.SavedOrder.Refund;

/**
 * Coordinates order creation and shopping cart operations. Keeps ordering logic
 * independent of the user interface.
 */
public class OrderService {

	private final CustomizationDAO customizationDAO;
	private final CustomizationService customizationService;
	private final OrderDAO orderDAO;

	/**
	 * Initializes the services and database access required for order processing.
	 */
	public OrderService() {
		this.customizationDAO = new CustomizationDAO();
		this.customizationService = new CustomizationService();
		this.orderDAO = new OrderDAO();
	}

	/**
	 * Creates an empty order for a registered customer or guest.
	 */
	public Order createOrder(Customer customer) {

		Order order = new Order(customer);

		ApplicationLogger.info("Started a new order.");

		return order;
	}

	/**
	 * Creates an order item with its available customizations and default recipe.
	 */
	public OrderItem createOrderItem(MenuItem menuItem, int quantity) throws SQLException {

		validateMenuItem(menuItem);
		validateQuantity(quantity);

		// Retrieve product-specific customization options.
		List<CustomizationOption> options = customizationDAO.getCustomizationOptions(menuItem.getMenuItemId());

		// Prevent beverages from being ordered without
		// their required customization configuration.
		if (!"Bakery".equals(menuItem.getCategory()) && options.isEmpty()) {

			throw new IllegalStateException("Customization options have not been configured " + "for this beverage.");
		}

		// Initialize the item using its default recipe.
		OrderItem item = new OrderItem(menuItem, quantity, options);

		customizationService.applyDependentRules(item);

		return item;
	}

	/**
	 * Adds a configured item to the shopping cart.
	 */
	public void addItem(Order order, OrderItem item) {

		validateMenuItem(item.getMenuItem());
		validateQuantity(item.getQuantity());

		order.addItem(item);

		ApplicationLogger.info("Added " + item.getQuantity() + " x " + item.getMenuItem().getName() + " to the order.");
	}

	/**
	 * Retrieves an order item using its displayed line number.
	 */
	public OrderItem getOrderItem(Order order, int lineNumber) {

		if (lineNumber < 1 || lineNumber > order.getItems().size()) {

			throw new IllegalArgumentException("Invalid order item selection.");
		}

		return order.getItems().get(lineNumber - 1);
	}

	/**
	 * Updates the quantity of an existing order item.
	 */
	public void updateQuantity(Order order, int lineNumber, int quantity) {

		validateQuantity(quantity);

		OrderItem item = getOrderItem(order, lineNumber);

		item.setQuantity(quantity);

		ApplicationLogger.info("Updated order item quantity.");
	}

	/**
	 * Removes an item from the shopping cart.
	 */
	public void removeItem(Order order, int lineNumber) {

		OrderItem item = getOrderItem(order, lineNumber);

		order.removeItem(item);

		ApplicationLogger.info("Removed " + item.getMenuItem().getName() + " from the order.");
	}

	/**
	 * Cancels an unpaid order and clears its shopping cart.
	 */
	public void cancelOrder(Order order) {

		order.clearItems();

		ApplicationLogger.info("Unpaid order cancelled.");
	}

	/**
	 * Determines whether a saved order is eligible for a full refund.
	 */
	public boolean canRefund(SavedOrder order) {

		return order != null && (order.isActive() || "Completed".equals(order.status()));
	}

	/**
	 * Determines whether a paid order can be cancelled before fulfillment.
	 */
	public boolean canCancel(SavedOrder order) {

		return order != null && order.isActive();
	}

	/**
	 * Processes a full refund for an eligible saved order. Active orders become
	 * Cancelled and completed orders become Refunded.
	 */
	public boolean refundOrder(SavedOrder order, String reason) throws SQLException {

		if (!canRefund(order)) {
			throw new IllegalArgumentException("This order is not eligible for a refund.");
		}

		if (reason == null || reason.isBlank()) {
			throw new IllegalArgumentException("A refund reason is required.");
		}

		if (reason.trim().length() > 255) {
			throw new IllegalArgumentException("The refund reason cannot exceed 255 characters.");
		}

		return orderDAO.processRefund(order.orderId(), order.status(), reason.trim());
	}

	/**
	 * Retrieves the recorded refund associated with a saved order.
	 */
	public Refund getRefund(SavedOrder order) throws SQLException {

		if (order == null) {
			throw new IllegalArgumentException("An order must be selected.");
		}

		return orderDAO.getRefund(order.orderId());
	}

	/**
	 * Validates that a product is eligible to be ordered.
	 */
	private void validateMenuItem(MenuItem menuItem) {

		if (menuItem == null) {
			throw new IllegalArgumentException("A menu item must be selected.");
		}

		if (!menuItem.isActive() || !menuItem.isAvailable()) {

			throw new IllegalArgumentException("This product is currently unavailable.");
		}
	}

	/**
	 * Validates the requested product quantity.
	 */
	private void validateQuantity(int quantity) {

		if (quantity < 1 || quantity > 99) {

			throw new IllegalArgumentException("Product quantity must be between 1 and 99.");
		}
	}
}
