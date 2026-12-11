package cafe.utils;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

import cafe.database.CustomerDAO;
import cafe.database.MenuItemDAO;
import cafe.logging.ApplicationLogger;
import cafe.models.Customer;
import cafe.models.MenuItem;
import cafe.models.SavedOrder;

/**
 * Provides reusable console-based selection methods for records and options
 * throughout the application.
 */
public final class ConsoleSelector {

	// Prevent instantiation of this utility class.
	private ConsoleSelector() {
	}

	/**
	 * Displays menu items using optional filters and allows employees to select a
	 * product by its unique ID. Returns null if no products are found or selection
	 * is cancelled.
	 */
	public static MenuItem selectMenuItem(Scanner scanner, MenuItemDAO menuItemDAO, String category, Boolean available,
			Boolean active) throws SQLException {

		// Retrieve menu items matching the supplied filters.
		List<MenuItem> menuItems = menuItemDAO.getMenuItems(null, null, category, available, active);

		if (menuItems.isEmpty()) {
			System.out.println("No menu items found.");
			return null;
		}

		// Display products for employee selection.
		ConsoleDisplay.displayMenuItems(menuItems, "SWEET CREAM CAFÉ - MENU ITEMS", "Total menu items", true);

		// Continue prompting until a valid product is selected.
		while (true) {
			int menuItemId = InputValidator.getIntegerInput(scanner, "Enter product ID (0 to cancel): ", 0,
					Integer.MAX_VALUE);

			// Allow the employee to cancel the selection.
			if (menuItemId == 0) {
				return null;
			}

			// Retrieve the selected product using the same filters.
			List<MenuItem> matchingItems = menuItemDAO.getMenuItems(null, menuItemId, category, available, active);

			if (!matchingItems.isEmpty()) {
				return matchingItems.get(0);
			}

			ApplicationLogger.warning("Invalid menu item selection. ID: " + menuItemId);

			System.out.println("No selectable product found with that ID.");
			System.out.println("Please enter a valid product ID.");
		}
	}

	/**
	 * Allows employees to select from all existing menu items without applying
	 * category or status filters.
	 */
	public static MenuItem selectMenuItem(Scanner scanner, MenuItemDAO menuItemDAO) throws SQLException {

		return selectMenuItem(scanner, menuItemDAO, null, null, null);
	}

	/**
	 * Displays available product categories and returns the category selected by
	 * the employee.
	 */
	public static String selectCategory(Scanner scanner) {

		String[] categories = { "Coffee", "Tea", "Refreshers", "Bakery", "Holiday" };

		System.out.println("\nSelect a product category:");

		for (int i = 0; i < categories.length; i++) {
			System.out.println((i + 1) + ". " + categories[i]);
		}

		int selection = InputValidator.getIntegerInput(scanner, "Enter category selection: ", 1, categories.length);

		return categories[selection - 1];
	}

	/**
	 * Displays customers and allows an employee to select a customer by ID using an
	 * optional active status filter.
	 *
	 * Returns null when selection is cancelled or no matching customers exist.
	 */
	public static Customer selectCustomer(Scanner scanner, CustomerDAO customerDAO, Boolean active)
			throws SQLException {

		List<Customer> customers = customerDAO.getCustomers(null, null, active);

		if (customers.isEmpty()) {
			System.out.println("No matching customers found.");
			return null;
		}

		ConsoleDisplay.displayCustomers(customers, "SWEET CREAM CAFÉ - CUSTOMERS", "Total customers");

		while (true) {
			int customerId = InputValidator.getIntegerInput(scanner, "Enter customer ID (0 to cancel): ", 0,
					Integer.MAX_VALUE);

			if (customerId == 0) {
				return null;
			}

			List<Customer> matches = customerDAO.getCustomers(null, customerId, active);

			if (!matches.isEmpty()) {
				return matches.get(0);
			}

			ApplicationLogger.warning("Invalid customer ID selection.");

			System.out.println("No matching customer found with that ID.");
			System.out.println("Please enter a valid customer ID.");
		}
	}

	/**
	 * Displays matching saved orders and allows an employee to select an order by
	 * its unique ID.
	 */
	public static SavedOrder selectOrder(Scanner scanner, List<SavedOrder> orders, String heading) {

		ConsoleDisplay.displayOrders(orders, heading);

		if (orders.isEmpty()) {
			return null;
		}

		while (true) {

			int orderId = InputValidator.getIntegerInput(scanner, "Enter order ID (0 to cancel): ", 0,
					Integer.MAX_VALUE);

			if (orderId == 0) {
				return null;
			}

			for (SavedOrder order : orders) {

				if (order.orderId() == orderId) {
					return order;
				}
			}

			ApplicationLogger.warning("Invalid order selection. ID: " + orderId);

			System.out.println("No selectable order found with that ID.");
			System.out.println("Please enter a valid order ID.");
		}
	}

}
