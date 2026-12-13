package cafe.utils;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;

import cafe.models.Customer;
import cafe.models.MenuItem;
import cafe.models.Order;
import cafe.models.OrderItem;
import cafe.models.SavedOrder;
import cafe.models.SavedOrder.Refund;
import cafe.models.SavedOrder.SavedCustomization;
import cafe.models.SavedOrder.SavedOrderItem;
import cafe.models.SelectedCustomization;
import cafe.services.CustomizationService;

/**
 * Provides reusable console display and formatting methods for the Sweet Cream
 * Cafe Order Management System. Maintains consistent output across application
 * features.
 */
public final class ConsoleDisplay {

	// Prevent instantiation of this utility class.
	private ConsoleDisplay() {
	}

	/**
	 * Displays a centered heading surrounded by borders.
	 */
	public static void printHeading(String heading, int width) {
		System.out.println("\n" + "=".repeat(width));

		int padding = Math.max(0, (width - heading.length()) / 2);
		System.out.println(" ".repeat(padding) + heading);

		System.out.println("=".repeat(width));
	}

	/**
	 * Displays a horizontal divider using the specified character and width.
	 */
	public static void printDivider(String character, int width) {
		System.out.println(character.repeat(width));
	}

	/**
	 * Displays menu items in a formatted table. Products can optionally be grouped
	 * by category.
	 */
	public static void displayMenuItems(List<MenuItem> menuItems, String heading, String totalLabel,
			boolean groupByCategory) {

		int width = 85;
		String currentCategory = "";

		printHeading(heading, width);

		// Display column headings for an ungrouped table.
		if (!groupByCategory) {
			printMenuItemColumns(width);
		}

		for (MenuItem item : menuItems) {

			// Display a new category heading when the category changes.
			if (groupByCategory && !item.getCategory().equals(currentCategory)) {

				currentCategory = item.getCategory();

				System.out.println("\n" + currentCategory.toUpperCase());
				printMenuItemColumns(width);
			}

			// Display product information in aligned columns.
			System.out.printf("%-5d %-35s %-10s %-16s %-12s%n", item.getMenuItemId(), item.getName(),
					String.format("$%.2f", item.getBasePrice()), item.isAvailable() ? "Available" : "Unavailable",
					item.isActive() ? "Active" : "Inactive");
		}

		// Display the total number of products.
		System.out.println();
		printDivider("=", width);
		System.out.println(totalLabel + ": " + menuItems.size());
		printDivider("=", width);
	}

	/**
	 * Displays detailed information for an existing menu item. Reuses the standard
	 * product detail formatting method.
	 */
	public static void displayMenuItemDetails(MenuItem item) {
		displayMenuItemDetails(item.getName(), item.getDescription(), item.getCategory(), item.getBasePrice(),
				item.isAvailable(), item.isActive());
	}

	/**
	 * Displays the standard column headings for menu item tables.
	 */
	private static void printMenuItemColumns(int width) {
		printDivider("-", width);

		System.out.printf("%-5s %-35s %-10s %-16s %-12s%n", "ID", "Product", "Price", "Availability", "Status");

		printDivider("-", width);
	}

	/**
	 * Displays detailed product information for employee review. Can be used when
	 * adding, updating, or viewing a menu item.
	 */
	public static void displayMenuItemDetails(String name, String description, String category, BigDecimal basePrice,
			boolean available, boolean active) {

		System.out.println("Product: " + name);
		System.out.println("Description: " + description);
		System.out.println("Category: " + category);
		System.out.printf("Base Price: $%.2f%n", basePrice);
		System.out.println("Availability: " + (available ? "Available" : "Unavailable"));
		System.out.println("Status: " + (active ? "Active" : "Inactive"));
	}

	/**
	 * Displays registered customers and their information in a formatted table.
	 */
	public static void displayCustomers(List<Customer> customers, String heading, String totalLabel) {

		int width = 135;

		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy");

		printHeading(heading, width);
		printDivider("-", width);

		System.out.printf("%-5s %-25s %-35s %-20s %-15s %-10s%n", "ID", "Customer Name", "Email", "Phone", "Registered",
				"Status");

		printDivider("-", width);

		for (Customer customer : customers) {
			System.out.printf("%-5d %-25s %-35s %-20s %-15s %-10s%n", customer.getCustomerId(), customer.getFullName(),
					customer.getEmail(), customer.getPhone(), customer.getCreatedAt().format(formatter),
					customer.isActive() ? "Active" : "Inactive");
		}

		System.out.println();
		printDivider("=", width);
		System.out.println(totalLabel + ": " + customers.size());
		printDivider("=", width);
	}

	/**
	 * Displays customer information for registration and update reviews.
	 */
	public static void displayCustomerDetails(String firstName, String lastName, String email, String phone,
			boolean active) {

		System.out.println("First Name: " + firstName);
		System.out.println("Last Name: " + lastName);
		System.out.println("Email: " + email);
		System.out.println("Phone: " + phone);
		System.out.println("Status: " + (active ? "Active" : "Inactive"));
	}

	/**
	 * Displays the complete information of an existing customer.
	 */
	public static void displayCustomerDetails(Customer customer) {

		System.out.println("Customer ID: " + customer.getCustomerId());

		displayCustomerDetails(customer.getFirstName(), customer.getLastName(), customer.getEmail(),
				customer.getPhone(), customer.isActive());

		System.out.println(
				"Registered: " + customer.getCreatedAt().format(DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a")));
	}

	/**
	 * Displays selected customizations for an order item.
	 */
	public static void displaySelectedCustomizations(OrderItem item, String indent, boolean showCharges) {

		for (SelectedCustomization customization : item.getCustomizations()) {

			if (customization.getQuantity() > 0) {

				displayCustomization(customization.getOption().getCustomizationType(),
						customization.getOption().getName(), customization.getQuantity(),
						customization.getAdditionalCharge(), indent, showCharges);
			}
		}
	}

	/**
	 * Displays an individual order item with its selected customizations and
	 * pricing.
	 */
	public static void displayOrderItemDetails(OrderItem item, int lineNumber) {

		System.out.printf("%n%d. %d x %s%n", lineNumber, item.getQuantity(), item.getMenuItem().getName());

		displaySelectedCustomizations(item, "   ", false);

		System.out.printf("   Unit Price: $%.2f%n", item.getUnitPrice());

		System.out.printf("   Line Total: $%.2f%n", item.getLineTotal());
	}

	/**
	 * Displays customer information, itemized products, customizations, and order
	 * totals.
	 */
	public static void displayOrderDetails(Order order) {

		System.out.println("Customer: " + order.getCustomerName());

		if (order.isEmpty()) {
			System.out.println("The shopping cart is empty.");
			return;
		}

		for (int i = 0; i < order.getItems().size(); i++) {

			displayOrderItemDetails(order.getItems().get(i), i + 1);
		}

		displayOrderTotals(order.getSubtotal(), order.getTaxAmount(), order.getTotalAmount());
	}

	/**
	 * Displays saved orders in a formatted summary table.
	 */
	public static void displayOrders(List<SavedOrder> orders, String heading) {

		int width = 100;
		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a");

		printHeading(heading, width);

		if (orders.isEmpty()) {
			System.out.println("No matching orders found.");
		} else {

			printDivider("-", width);

			System.out.printf("%-8s %-25s %-23s %-12s %-10s %-12s%n", "ID", "Customer", "Order Date", "Status",
					"Payment", "Total");

			printDivider("-", width);

			for (SavedOrder order : orders) {

				System.out.printf("%-8d %-25s %-23s %-12s %-10s %-12s%n", order.orderId(), order.customerName(),
						order.orderDate().format(formatter), order.status(), order.paymentMethod(),
						String.format("$%.2f", order.totalAmount()));
			}
		}

		printDivider("=", width);
		System.out.println("Total orders: " + orders.size());
		printDivider("=", width);
	}

	/**
	 * Displays the original details of a saved customer order.
	 */
	public static void displaySavedOrderDetails(SavedOrder order, List<SavedOrderItem> items) {

		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a");

		printHeading("ORDER #" + order.orderId(), 60);

		System.out.println("Customer: " + order.customerName());
		System.out.println("Status: " + order.status());
		System.out.println("Order Date: " + order.orderDate().format(formatter));

		if (order.completedAt() != null) {
			System.out.println("Completed: " + order.completedAt().format(formatter));
		}

		printDivider("-", 60);

		for (int i = 0; i < items.size(); i++) {
			displaySavedOrderItem(items.get(i), i + 1);
		}

		displayOrderTotals(order.subtotal(), order.taxAmount(), order.totalAmount());

		System.out.println("Payment Method: " + order.paymentMethod());
		System.out.printf("Amount Received: $%.2f%n", order.amountReceived());
		System.out.printf("Change Due: $%.2f%n", order.changeDue());

		printDivider("=", 60);
	}

	/**
	 * Displays saved order details along with any associated refund.
	 */
	public static void displaySavedOrderDetails(SavedOrder order, List<SavedOrderItem> items, Refund refund) {

		displaySavedOrderDetails(order, items);

		if (refund != null) {
			displayRefundDetails(refund);
		}
	}

	/**
	 * Displays the recorded details of a full refund.
	 */
	public static void displayRefundDetails(Refund refund) {

		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a");

		printHeading("REFUND DETAILS", 60);

		System.out.println("Refund ID: " + refund.refundId());
		System.out.printf("Refund Amount: $%.2f%n", refund.refundAmount());
		System.out.println("Refund Method: " + refund.refundMethod());
		System.out.println("Refund Reason: " + refund.refundReason());
		System.out.println("Refund Date: " + refund.refundDate().format(formatter));

		printDivider("=", 60);
	}

	/**
	 * Displays a purchased product using its saved historical values.
	 */
	private static void displaySavedOrderItem(SavedOrderItem item, int lineNumber) {

		System.out.printf("%n%d. %d x %s%n", lineNumber, item.quantity(), item.itemName());

		for (SavedCustomization customization : item.customizations()) {

			displayCustomization(customization.customizationType(), customization.customizationName(),
					customization.quantity(), customization.chargedPrice(), "   ", false);
		}

		System.out.printf("   Unit Price: $%.2f%n", item.unitPrice());
		System.out.printf("   Line Total: $%.2f%n", item.lineTotal());
	}

	/**
	 * Provides consistent customization formatting for current and previously saved
	 * orders.
	 */
	private static void displayCustomization(String type, String name, int quantity, BigDecimal charge, String indent,
			boolean showCharges) {

		CustomizationService customizationService = new CustomizationService();

		System.out.printf("%s%s: %s", indent, type, name);

		if (customizationService.isQuantityBasedType(type)) {
			System.out.print(" x" + quantity);
		}

		if (showCharges && charge.signum() > 0) {
			System.out.printf(" (+$%.2f)", charge);
		}

		System.out.println();
	}

	/**
	 * Displays order totals consistently throughout the application.
	 */
	private static void displayOrderTotals(BigDecimal subtotal, BigDecimal tax, BigDecimal total) {

		printDivider("-", 60);

		System.out.printf("Subtotal:    $%.2f%n", subtotal);
		System.out.printf("Sales Tax:   $%.2f%n", tax);
		System.out.printf("Total:       $%.2f%n", total);

		printDivider("=", 60);
	}

}
