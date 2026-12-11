package cafe.features;

import java.sql.SQLException;
import java.util.Scanner;

import cafe.database.OrderDAO;
import cafe.models.SavedOrder;
import cafe.navigation.ConsoleNav;
import cafe.utils.ConsoleDisplay;
import cafe.utils.ConsoleSelector;
import cafe.utils.ErrorHandler;
import cafe.utils.InputValidator;

/**
 * Provides access to completed customer orders and their original purchase
 * information.
 */
public class OrderHistory {

	private final OrderDAO orderDAO = new OrderDAO();

	private final ConsoleNav navigation = new ConsoleNav("ORDER HISTORY", null, "Return to Main Menu",
			"View Completed Orders", "Search Previous Orders", "View Order Details");

	/**
	 * Handles employee selections for order history.
	 */
	public void start(Scanner scanner) {

		navigation.display();

		String choice;

		do {
			choice = navigation.getSelection(scanner);

			try {

				switch (choice) {
				case "1":
					viewCompletedOrders();
					break;
				case "2":
					searchPreviousOrders(scanner);
					break;
				case "3":
					viewOrderDetails(scanner);
					break;
				case "0":
					break;
				}

			} catch (SQLException e) {
				ErrorHandler.handleDatabaseError("Unable to retrieve order history.", e);
			}

		} while (!choice.equals("0"));
	}

	/**
	 * Displays all completed customer orders.
	 */
	private void viewCompletedOrders() throws SQLException {

		ConsoleDisplay.displayOrders(orderDAO.getOrdersByStatus("Completed"), "COMPLETED ORDERS");
	}

	/**
	 * Searches completed orders by customer name.
	 */
	private void searchPreviousOrders(Scanner scanner) throws SQLException {

		ConsoleDisplay.printHeading("SEARCH PREVIOUS ORDERS", 40);

		String customerName = InputValidator.getRequiredInput(scanner, "Enter customer name: ", 101);

		ConsoleDisplay.displayOrders(orderDAO.searchOrders(customerName, "Completed"), "ORDER SEARCH RESULTS");
	}

	/**
	 * Displays the original purchased products, customizations, and payment
	 * information.
	 */
	private void viewOrderDetails(Scanner scanner) throws SQLException {

		SavedOrder order = ConsoleSelector.selectOrder(scanner, orderDAO.getOrdersByStatus("Completed"),
				"COMPLETED ORDERS");

		if (order != null) {

			ConsoleDisplay.displaySavedOrderDetails(order, orderDAO.getOrderItems(order.orderId()));
		}
	}
}
