package cafe.services;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import cafe.database.CustomizationDAO;
import cafe.database.MenuItemDAO;
import cafe.database.OrderDAO;
import cafe.logging.ApplicationLogger;
import cafe.models.Customer;
import cafe.models.CustomizationOption;
import cafe.models.MenuItem;
import cafe.models.Order;
import cafe.models.OrderItem;
import cafe.models.SavedOrder;
import cafe.models.SavedOrder.Refund;
import cafe.models.SavedOrder.SavedCustomization;
import cafe.models.SavedOrder.SavedOrderItem;
import cafe.models.SelectedCustomization;

/**
 * Coordinates order creation and shopping cart operations. Keeps ordering logic
 * independent of the user interface.
 */
public class OrderService {

	private final CustomizationDAO customizationDAO;
	private final CustomizationService customizationService;
	private final OrderDAO orderDAO;
	private final MenuItemDAO menuItemDAO = new MenuItemDAO();

	/**
	 * Contains the number of product lines restored and any warnings generated
	 * while reconstructing a previous order.
	 */
	public record ReorderResult(int itemsAdded, List<String> warnings) {

		public ReorderResult {
			warnings = List.copyOf(warnings);
		}
	}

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
	 * Restores items from a customer's previous order using current menu
	 * information, pricing, and available customizations. Existing cart items and
	 * the original saved order remain unchanged.
	 */
	public ReorderResult reorderPreviousOrder(Order order, SavedOrder savedOrder) throws SQLException {

		// Validate the current order and selected customer.
		if (order == null || order.isGuest() || !order.getCustomer().isActive()) {
			throw new IllegalArgumentException("An active customer must be selected.");
		}

		// Ensure the selected order is a previous order belonging to this customer.
		if (savedOrder == null || savedOrder.isActive() || savedOrder.customerId() == null
				|| savedOrder.customerId() != order.getCustomer().getCustomerId()) {

			throw new IllegalArgumentException("Invalid previous order selection.");
		}

		List<String> warnings = new ArrayList<>();
		List<OrderItem> restoredItems = new ArrayList<>();

		// Retrieve the original purchased items.
		List<SavedOrderItem> savedItems = orderDAO.getOrderItems(savedOrder.orderId());

		for (SavedOrderItem savedItem : savedItems) {

			// Retrieve the current active and available product.
			List<MenuItem> menuItems = menuItemDAO.getMenuItems(null, savedItem.menuItemId(), null, true, true);

			if (menuItems.isEmpty()) {
				warnings.add(savedItem.itemName() + " is unavailable. Quantity skipped: " + savedItem.quantity() + ".");
				continue;
			}

			MenuItem menuItem = menuItems.get(0);

			try {

				// Reconstruct the item using current pricing and options.
				OrderItem item = createOrderItem(menuItem, savedItem.quantity());

				restoreCustomizations(item, savedItem.customizations(), warnings);

				// Notify the employee of any pricing changes.
				if (item.getUnitPrice().compareTo(savedItem.unitPrice()) != 0) {

					warnings.add(menuItem.getName() + " unit price has changed from $" + savedItem.unitPrice() + " to $"
							+ item.getUnitPrice() + ".");
				}

				restoredItems.add(item);

			} catch (IllegalArgumentException | IllegalStateException e) {

				warnings.add(savedItem.itemName() + " was skipped: " + e.getMessage());
			}
		}

		// Append restored items without removing existing cart items.
		for (OrderItem item : restoredItems) {
			addItem(order, item);
		}

		ApplicationLogger.info("Reordered " + restoredItems.size() + " product lines from previous order #"
				+ savedOrder.orderId() + ".");

		return new ReorderResult(restoredItems.size(), warnings);
	}

	/**
	 * Restores historical customization selections using currently available
	 * options and existing customization validation rules.
	 */
	private void restoreCustomizations(OrderItem item, List<SavedCustomization> savedCustomizations,
			List<String> warnings) {

		// Restore controlling selections before dependent customizations.
		List<String> priorityTypes = List.of("Temperature", "Refresher Base");

		for (String type : priorityTypes) {

			for (SavedCustomization saved : savedCustomizations) {

				if (type.equals(saved.customizationType())) {
					restoreCustomization(item, saved, warnings);
				}
			}
		}

		// Remove current optional defaults that were not originally selected.
		for (SelectedCustomization current : item.getCustomizations()) {

			String type = current.getOption().getCustomizationType();
			String name = current.getOption().getName();

			if (customizationService.isQuantityBasedType(type) || customizationService.isToggleSelectionType(type)
					|| ("Milk".equals(type) && !"Refreshers".equals(item.getMenuItem().getCategory()))) {

				boolean previouslySelected = savedCustomizations.stream().anyMatch(
						saved -> type.equals(saved.customizationType()) && name.equals(saved.customizationName()));

				if (!previouslySelected && current.getQuantity() > 0) {
					current.setQuantity(0);
				}
			}
		}

		// Restore all remaining selections.
		for (SavedCustomization saved : savedCustomizations) {

			if (!priorityTypes.contains(saved.customizationType())) {
				restoreCustomization(item, saved, warnings);
			}
		}

		customizationService.applyDependentRules(item);
	}

	/**
	 * Restores an individual customization when it is still available and
	 * applicable to the reconstructed product.
	 */
	private void restoreCustomization(OrderItem item, SavedCustomization saved, List<String> warnings) {

		for (SelectedCustomization current : item.getCustomizations()) {

			CustomizationOption option = current.getOption();

			if (option.getCustomizationType().equals(saved.customizationType())
					&& option.getName().equals(saved.customizationName())) {

				try {

					customizationService.updateCustomization(item, option.getCustomizationId(), saved.quantity());

				} catch (IllegalArgumentException e) {

					warnings.add(item.getMenuItem().getName() + ": " + saved.customizationName()
							+ " could not be restored.");
				}

				return;
			}
		}

		warnings.add(item.getMenuItem().getName() + ": " + saved.customizationName() + " is no longer available.");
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
	 * Replaces a configured order line, preserving its cart position.
	 */
	public void replaceItem(Order order, int lineNumber, List<OrderItem> replacements) {

		OrderItem original = getOrderItem(order, lineNumber);

		for (OrderItem replacement : replacements) {

			validateMenuItem(replacement.getMenuItem());
			validateQuantity(replacement.getQuantity());

			if (replacement.getMenuItem().getMenuItemId() != original.getMenuItem().getMenuItemId()) {

				throw new IllegalArgumentException("Replacement must use the original product.");
			}
		}

		order.replaceItem(original, replacements);

		ApplicationLogger.info("Updated order item customizations.");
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
