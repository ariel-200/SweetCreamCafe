package cafe.features;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import cafe.database.OrderDAO;
import cafe.models.SavedOrder;
import cafe.navigation.ConsoleNav;
import cafe.services.OrderService;
import cafe.utils.ConsoleDisplay;
import cafe.utils.ConsoleSelector;
import cafe.utils.ErrorHandler;
import cafe.utils.InputValidator;

/**
 * Manages active customer orders and tracks their progress through the
 * preparation process.
 */
public class ActiveOrders {

	private final OrderDAO orderDAO = new OrderDAO();
	private final OrderService orderService = new OrderService();

	private final ConsoleNav navigation = new ConsoleNav("ACTIVE ORDERS", null, "Return to Main Menu",
			"View Pending Orders", "View Preparing Orders", "View Order Details", "Update Order Status",
			"Cancel Order");

	/**
	 * Handles employee selections for active orders.
	 */
	public void start(Scanner scanner) {

		navigation.display();

		String choice;

		do {
			choice = navigation.getSelection(scanner);

			try {

				switch (choice) {
				case "1":
					viewOrders("Pending");
					break;
				case "2":
					viewOrders("Preparing");
					break;
				case "3":
					viewOrderDetails(scanner);
					break;
				case "4":
					updateOrderStatus(scanner);
					break;
				case "5":
					cancelOrder(scanner);
					break;
				case "0":
					break;
				}

			} catch (SQLException e) {
				ErrorHandler.handleDatabaseError("Unable to process active orders.", e);
			}

		} while (!choice.equals("0"));
	}

	/**
	 * Displays orders with the requested preparation status.
	 */
	private void viewOrders(String status) throws SQLException {

		ConsoleDisplay.displayOrders(orderDAO.getOrdersByStatus(status), status.toUpperCase() + " ORDERS");
	}

	/**
	 * Retrieves orders that are still being processed.
	 */
	private List<SavedOrder> getActiveOrders() throws SQLException {

		List<SavedOrder> orders = new ArrayList<>(orderDAO.getOrdersByStatus("Pending"));

		orders.addAll(orderDAO.getOrdersByStatus("Preparing"));

		return orders;
	}

	/**
	 * Allows an employee to select an active order.
	 */
	private SavedOrder selectActiveOrder(Scanner scanner) throws SQLException {

		return ConsoleSelector.selectOrder(scanner, getActiveOrders(), "ACTIVE ORDERS");
	}

	/**
	 * Displays the purchased products, customizations, and payment information for
	 * an active order.
	 */
	private void viewOrderDetails(Scanner scanner) throws SQLException {

		SavedOrder order = selectActiveOrder(scanner);

		if (order != null) {

			ConsoleDisplay.displaySavedOrderDetails(order, orderDAO.getOrderItems(order.orderId()));
		}
	}

	/**
	 * Advances an order to its next preparation status after employee confirmation.
	 */
	private void updateOrderStatus(Scanner scanner) throws SQLException {

		SavedOrder order = selectActiveOrder(scanner);

		if (order == null) {
			return;
		}

		String nextStatus = order.getNextStatus();

		ConsoleDisplay.printHeading("UPDATE ORDER STATUS", 40);

		System.out.println("Order ID: " + order.orderId());
		System.out.println("Customer: " + order.customerName());
		System.out.println("Current Status: " + order.status());
		System.out.println("New Status: " + nextStatus);

		ConsoleDisplay.printDivider("-", 40);

		if (!InputValidator.confirmAction(scanner, "Confirm status update (Y/N): ")) {

			System.out.println("Status update cancelled.");
			return;
		}

		if (orderDAO.updateOrderStatus(order)) {

			System.out.println("Order #" + order.orderId() + " successfully updated to " + nextStatus + ".");

		} else {

			System.out.println("Order status could not be updated.");
			System.out.println("Please refresh the order list.");
		}
	}

	/**
	 * Allows an employee to cancel an active paid order and process a full refund.
	 */
	private void cancelOrder(Scanner scanner) throws SQLException {

		SavedOrder order = selectActiveOrder(scanner);

		ConsoleSelector.processOrderRefund(scanner, order, orderService);
	}

}
