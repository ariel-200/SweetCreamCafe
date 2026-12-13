package cafe.features;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

import cafe.database.OrderDAO;
import cafe.models.SavedOrder;
import cafe.navigation.ConsoleNav;
import cafe.navigation.DocumentNavigation;
import cafe.services.OrderService;
import cafe.services.ReceiptDocumentService;
import cafe.utils.ConsoleDisplay;
import cafe.utils.ConsoleSelector;
import cafe.utils.ErrorHandler;
import cafe.utils.InputValidator;

/**
 * Provides access to completed orders and orders with recorded refunds.
 * Supports historical order retrieval, full refunds, and customer receipts.
 */
public class OrderHistory {

	private final OrderDAO orderDAO = new OrderDAO();
	private final OrderService orderService = new OrderService();
	private final ReceiptDocumentService receiptDocumentService = new ReceiptDocumentService();
	private final DocumentNavigation documentNavigation = new DocumentNavigation();

	private final ConsoleNav navigation = new ConsoleNav("ORDER HISTORY", null, "Return to Main Menu",
			"View Completed Orders", "View Refunded Orders", "Search Previous Orders", "View Order Details",
			"Refund Order", "View Order Receipt");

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
					viewRefundedOrders();
					break;
				case "3":
					searchPreviousOrders(scanner);
					break;
				case "4":
					viewOrderDetails(scanner);
					break;
				case "5":
					refundOrder(scanner);
					break;
				case "6":
					viewOrderReceipt(scanner);
					navigation.display();
					break;
				case "0":
					break;
				}

			} catch (SQLException e) {
				ErrorHandler.handleDatabaseError("Unable to process order history operation.", e);
			}

		} while (!choice.equals("0"));
	}

	/**
	 * Displays completed orders that have not been refunded.
	 */
	private void viewCompletedOrders() throws SQLException {

		ConsoleDisplay.displayOrders(orderDAO.getOrdersByStatus("Completed"), "COMPLETED ORDERS");
	}

	/**
	 * Displays all orders with recorded refunds, including orders cancelled before
	 * fulfillment.
	 */
	private void viewRefundedOrders() throws SQLException {

		ConsoleDisplay.displayOrders(orderDAO.getRefundedOrders(), "REFUNDED ORDERS");
	}

	/**
	 * Retrieves previous orders while excluding active orders. Preserves the
	 * original database sorting order.
	 */
	private List<SavedOrder> getPreviousOrders(String customerName) throws SQLException {

		return orderDAO.searchOrders(customerName, null).stream().filter(order -> !order.isActive()).toList();
	}

	/**
	 * Searches previous orders by customer name regardless of final status.
	 */
	private void searchPreviousOrders(Scanner scanner) throws SQLException {

		ConsoleDisplay.printHeading("SEARCH PREVIOUS ORDERS", 40);

		String customerName = InputValidator.getRequiredInput(scanner, "Enter customer name: ", 101);

		ConsoleDisplay.displayOrders(getPreviousOrders(customerName), "ORDER SEARCH RESULTS");
	}

	/**
	 * Displays original purchase information and any associated refund.
	 */
	private void viewOrderDetails(Scanner scanner) throws SQLException {

		SavedOrder order = ConsoleSelector.selectOrder(scanner, getPreviousOrders(null), "PREVIOUS ORDERS");

		if (order != null) {

			ConsoleDisplay.displaySavedOrderDetails(order, orderDAO.getOrderItems(order.orderId()),
					orderService.getRefund(order));
		}
	}

	/**
	 * Allows an employee to process a full refund for a completed order. Previously
	 * cancelled and refunded orders cannot be selected.
	 */
	private void refundOrder(Scanner scanner) throws SQLException {

		SavedOrder order = ConsoleSelector.selectOrder(scanner, orderDAO.getOrdersByStatus("Completed"),
				"COMPLETED ORDERS");

		ConsoleSelector.processOrderRefund(scanner, order, orderService);
	}

	/**
	 * Displays a saved receipt and allows employees to preview, save, or print it
	 * regardless of order status.
	 */
	private void viewOrderReceipt(Scanner scanner) throws SQLException {

		SavedOrder order = ConsoleSelector.selectOrder(scanner, orderDAO.searchOrders(null, null),
				"AVAILABLE ORDER RECEIPTS");

		if (order == null) {
			return;
		}

		int orderId = order.orderId();

		// Display original purchase and refund information.
		ConsoleDisplay.displaySavedOrderDetails(order, orderDAO.getOrderItems(orderId), orderService.getRefund(order));

		System.out.print("\nPress Enter to continue...");
		scanner.nextLine();

		documentNavigation.start(scanner, "Receipt", "Return to Order History", "receipts", "Receipt_Order_" + orderId,
				destination -> {

					try {
						return receiptDocumentService.exportReceipt(orderId, destination);

					} catch (SQLException exception) {

						throw new IOException("Unable to retrieve receipt information.", exception);
					}
				});
	}

}
