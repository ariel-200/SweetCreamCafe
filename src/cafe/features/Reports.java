package cafe.features;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.TreeMap;

import cafe.database.OrderDAO;
import cafe.models.SavedOrder;
import cafe.models.SavedOrder.SavedOrderItem;
import cafe.navigation.ConsoleNav;
import cafe.utils.ConsoleDisplay;
import cafe.utils.ErrorHandler;

/**
 * Generates operational and sales reports using saved order records.
 */
public class Reports {

	private final OrderDAO orderDAO = new OrderDAO();

	private final ConsoleNav navigation = new ConsoleNav("REPORTS", null, "Return to Main Menu", "Sales Summary",
			"Order Status Report", "Product Sales Report", "Order History Report");

	/**
	 * Handles employee report selections.
	 */
	public void start(Scanner scanner) {

		navigation.display();

		String choice;

		do {
			choice = navigation.getSelection(scanner);

			try {

				switch (choice) {
				case "1":
					displaySalesSummary();
					break;
				case "2":
					displayOrderStatusReport();
					break;
				case "3":
					displayProductSalesReport();
					break;
				case "4":
					displayOrderHistoryReport();
					break;
				case "0":
					break;
				}

			} catch (SQLException e) {
				ErrorHandler.handleDatabaseError("Unable to generate report.", e);
			}

		} while (!choice.equals("0"));
	}

	/**
	 * Retrieves completed orders for sales-related reports.
	 */
	private List<SavedOrder> getCompletedOrders() throws SQLException {

		return orderDAO.getOrdersByStatus("Completed");
	}

	/**
	 * Calculates sales totals and average order value using completed orders.
	 */
	private void displaySalesSummary() throws SQLException {

		List<SavedOrder> orders = getCompletedOrders();

		BigDecimal subtotal = BigDecimal.ZERO;
		BigDecimal tax = BigDecimal.ZERO;
		BigDecimal total = BigDecimal.ZERO;

		for (SavedOrder order : orders) {

			subtotal = subtotal.add(order.subtotal());
			tax = tax.add(order.taxAmount());
			total = total.add(order.totalAmount());
		}

		BigDecimal average = orders.isEmpty() ? BigDecimal.ZERO
				: total.divide(BigDecimal.valueOf(orders.size()), 2, RoundingMode.HALF_UP);

		ConsoleDisplay.printHeading("SALES SUMMARY", 60);

		System.out.println("Completed Orders: " + orders.size());

		ConsoleDisplay.printDivider("-", 60);

		System.out.printf("Sales Subtotal:       $%.2f%n", subtotal);
		System.out.printf("Sales Tax Collected:  $%.2f%n", tax);
		System.out.printf("Total Sales:          $%.2f%n", total);
		System.out.printf("Average Order Value:  $%.2f%n", average);

		ConsoleDisplay.printDivider("=", 60);
	}

	/**
	 * Displays the number of orders in each preparation status.
	 */
	private void displayOrderStatusReport() throws SQLException {

		List<SavedOrder> orders = orderDAO.getOrders(null, null, null);

		Map<String, Integer> statusCounts = new TreeMap<>();

		String[] statuses = { "Pending", "Preparing", "Completed", "Cancelled" };

		for (String status : statuses) {
			statusCounts.put(status, 0);
		}

		for (SavedOrder order : orders) {
			statusCounts.merge(order.status(), 1, Integer::sum);
		}

		ConsoleDisplay.printHeading("ORDER STATUS REPORT", 60);

		for (String status : statuses) {

			System.out.printf("%-20s %d%n", status + " Orders:", statusCounts.get(status));
		}

		ConsoleDisplay.printDivider("-", 60);

		System.out.println("Total Orders: " + orders.size());

		ConsoleDisplay.printDivider("=", 60);
	}

	/**
	 * Aggregates purchased product quantities and revenue from completed orders.
	 */
	private void displayProductSalesReport() throws SQLException {

		Map<String, ProductSales> productSales = new TreeMap<>();

		for (SavedOrder order : getCompletedOrders()) {

			for (SavedOrderItem item : orderDAO.getOrderItems(order.orderId())) {

				ProductSales sales = productSales.computeIfAbsent(item.itemName(), _ -> new ProductSales());
				sales.quantity += item.quantity();
				sales.revenue = sales.revenue.add(item.lineTotal());
			}
		}

		ConsoleDisplay.printHeading("PRODUCT SALES REPORT", 75);

		if (productSales.isEmpty()) {

			System.out.println("No completed product sales found.");

		} else {

			System.out.printf("%-40s %12s %18s%n", "Product", "Quantity", "Revenue");

			ConsoleDisplay.printDivider("-", 75);

			int totalQuantity = 0;
			BigDecimal totalRevenue = BigDecimal.ZERO;

			for (Map.Entry<String, ProductSales> entry : productSales.entrySet()) {

				ProductSales sales = entry.getValue();

				System.out.printf("%-40s %12d %18s%n", entry.getKey(), sales.quantity,
						String.format("$%.2f", sales.revenue));

				totalQuantity += sales.quantity;
				totalRevenue = totalRevenue.add(sales.revenue);
			}

			ConsoleDisplay.printDivider("-", 75);

			System.out.printf("%-40s %12d %18s%n", "TOTAL", totalQuantity, String.format("$%.2f", totalRevenue));
		}

		ConsoleDisplay.printDivider("=", 75);
	}

	/**
	 * Displays completed order history using the shared saved order display method.
	 */
	private void displayOrderHistoryReport() throws SQLException {

		ConsoleDisplay.displayOrders(getCompletedOrders(), "ORDER HISTORY REPORT");
	}

	/**
	 * Stores aggregated quantities and revenue for a product.
	 */
	private static class ProductSales {

		private int quantity;
		private BigDecimal revenue = BigDecimal.ZERO;
	}
}
