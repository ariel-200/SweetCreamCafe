package cafe.features;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import cafe.database.CustomerDAO;
import cafe.database.MenuItemDAO;
import cafe.database.OrderDAO;
import cafe.logging.ApplicationLogger;
import cafe.models.Customer;
import cafe.models.MenuItem;
import cafe.models.Order;
import cafe.models.OrderItem;
import cafe.models.Payment;
import cafe.models.SavedOrder;
import cafe.navigation.ConsoleNav;
import cafe.navigation.DocumentNavigation;
import cafe.services.CheckoutService;
import cafe.services.OrderService;
import cafe.services.OrderService.ReorderResult;
import cafe.services.ReceiptDocumentService;
import cafe.utils.ConsoleDisplay;
import cafe.utils.ConsoleSelector;
import cafe.utils.ErrorHandler;
import cafe.utils.InputValidator;

/**
 * Manages customer selection, product customization, and shopping cart
 * operations during order creation.
 */
public class CreateOrder {

	private final CustomerDAO customerDAO = new CustomerDAO();
	private final MenuItemDAO menuItemDAO = new MenuItemDAO();
	private final OrderDAO orderDAO = new OrderDAO();
	private final CustomerManagement customerManagement = new CustomerManagement();
	private final OrderService orderService = new OrderService();
	private final CheckoutService checkoutService = new CheckoutService();
	private final ReceiptDocumentService receiptDocumentService = new ReceiptDocumentService();
	private final DocumentNavigation documentNavigation = new DocumentNavigation();

	private final ConsoleNav navigation = new ConsoleNav("CREATE NEW ORDER", null, "Cancel Order",
			"Select Existing Customer", "Register New Customer", "Continue as Guest");

	private final ConsoleNav cartNavigation = new ConsoleNav("ORDER MANAGEMENT", null, "Cancel Order", "Add Product",
			"View Shopping Cart", "Edit Order Item", "Remove Order Item", "Checkout");

	private final ConsoleNav customerCartNavigation = new ConsoleNav("ORDER MANAGEMENT", null, "Cancel Order",
			"Reorder Previous Order", "Add Product", "View Shopping Cart", "Edit Order Item", "Remove Order Item",
			"Checkout");

	private final ConsoleNav paymentNavigation = new ConsoleNav("PAYMENT METHOD", null, "Return to Order", "Cash",
			"Card");

	/**
	 * Begins order creation by identifying the customer.
	 */
	public void start(Scanner scanner) {

		while (true) {

			navigation.display();

			String choice = navigation.getSelection(scanner);

			try {
				Customer customer;

				switch (choice) {

				case "1":
					// Existing customers can reorder previous purchases.
					customer = ConsoleSelector.selectCustomer(scanner, customerDAO, true);

					if (customer != null) {

						// Only enable reordering when the customer has previous orders.
						boolean allowReorder = !orderDAO.getPreviousOrdersByCustomer(customer.getCustomerId())
								.isEmpty();

						manageOrder(scanner, orderService.createOrder(customer), allowReorder);
						return;
					}

					break;

				case "2":
					// Newly registered customers do not have previous purchases.
					customer = customerManagement.registerCustomer(scanner);

					if (customer != null) {
						manageOrder(scanner, orderService.createOrder(customer), false);
						return;
					}

					break;

				case "3":
					// Guest orders cannot retrieve customer purchase history.
					manageOrder(scanner, orderService.createOrder(null), false);
					return;

				case "0":
					System.out.println("Order creation cancelled.");
					return;
				}

			} catch (SQLException e) {

				ErrorHandler.handleDatabaseError("Unable to complete customer selection.", e);
			}
		}
	}

	/**
	 * Manages the shopping cart until checkout or cancellation. Existing customers
	 * can also reorder previous purchases.
	 */
	private void manageOrder(Scanner scanner, Order order, boolean allowReorder) {

		DrinkCustomization drinkCustomization = new DrinkCustomization(scanner);

		// Select the appropriate navigation based on customer selection.
		ConsoleNav orderNavigation = allowReorder ? customerCartNavigation : cartNavigation;

		while (true) {

			orderNavigation.display();

			System.out.println("Customer: " + order.getCustomerName());
			System.out.println("Products: " + order.getTotalQuantity());
			System.out.printf("Current Total: $%.2f%n", order.getTotalAmount());

			String choice = orderNavigation.getSelection(scanner);

			try {

				// Handle reordering before processing standard cart operations.
				if (allowReorder && choice.equals("1")) {

					reorderPreviousOrder(scanner, order);
					continue;
				}

				// Normalize customer menu selections to standard cart options.
				if (allowReorder && !choice.equals("0")) {
					choice = String.valueOf(Integer.parseInt(choice) - 1);
				}

				switch (choice) {

				case "1":
					addProduct(scanner, order, drinkCustomization);
					break;

				case "2":
					displayCart(order);
					System.out.print("\nPress Enter to return to Order Management...");
					scanner.nextLine();
					break;

				case "3":
					editOrderItem(scanner, order, drinkCustomization);
					break;

				case "4":
					removeOrderItem(scanner, order);
					break;

				case "5":
					if (checkoutOrder(scanner, order)) {
						return;
					}
					break;

				case "0":
					if (order.isEmpty() || InputValidator.confirmAction(scanner, "Cancel this order (Y/N): ")) {

						orderService.cancelOrder(order);
						System.out.println("Order cancelled.");
						return;
					}
					break;
				}

			} catch (SQLException e) {

				ErrorHandler.handleDatabaseError("Unable to complete the order operation.", e);

			} catch (IllegalArgumentException | IllegalStateException e) {

				ApplicationLogger.warning("Order operation rejected: " + e.getMessage());
				System.out.println(e.getMessage());
			}
		}
	}

	/**
	 * Allows an existing customer to reorder a previous purchase. Restored products
	 * are added to the current shopping cart.
	 */
	private void reorderPreviousOrder(Scanner scanner, Order order) throws SQLException {

		// Retrieve previous orders belonging to the selected customer.
		List<SavedOrder> previousOrders = orderDAO.getPreviousOrdersByCustomer(order.getCustomer().getCustomerId());

		SavedOrder selectedOrder = ConsoleSelector.selectOrder(scanner, previousOrders, "CUSTOMER ORDER HISTORY");

		if (selectedOrder == null) {
			return;
		}

		// Display the original purchase before confirming the reorder.
		ConsoleDisplay.displaySavedOrderDetails(selectedOrder, orderDAO.getOrderItems(selectedOrder.orderId()));

		if (!InputValidator.confirmAction(scanner, "Add products from this order to the shopping cart (Y/N): ")) {

			System.out.println("Reorder cancelled.");
			return;
		}

		// Restore the selected purchase using current menu information.
		ReorderResult result = orderService.reorderPreviousOrder(order, selectedOrder);

		ConsoleDisplay.printHeading("REORDER SUMMARY", 40);

		System.out.println("Original Order: #" + selectedOrder.orderId());

		// Display any availability, customization, or pricing warnings.
		for (String warning : result.warnings()) {
			System.out.println("Warning: " + warning);
		}

		if (result.itemsAdded() == 0) {

			System.out.println("No available products could be restored.");

		} else {

			System.out.println("Product lines added: " + result.itemsAdded());
			System.out.println("Previous order successfully restored to the shopping cart.");

			displayCart(order);
		}

		System.out.print("\nPress Enter to return to Order Management...");
		scanner.nextLine();
	}

	/**
	 * Selects a product, determines its quantity, and applies any requested
	 * customizations before adding it to the cart.
	 */
	private void addProduct(Scanner scanner, Order order, DrinkCustomization drinkCustomization) throws SQLException {

		// Display only active and available products.
		MenuItem menuItem = ConsoleSelector.selectMenuItem(scanner, menuItemDAO, null, true, true);

		if (menuItem == null) {
			return;
		}

		int quantity = InputValidator.getIntegerInput(scanner, "Enter quantity (1-99): ", 1, 99);

		boolean customizeIndividually = false;

		// Bakery products do not require drink customizations.
		if (quantity > 1 && !"Bakery".equals(menuItem.getCategory())) {

			ConsoleDisplay.printHeading("CUSTOMIZATION METHOD", 40);

			System.out.println("1. Customize Together");
			System.out.println("2. Customize Individually");

			ConsoleDisplay.printDivider("=", 40);

			customizeIndividually = InputValidator.getIntegerInput(scanner, "Select an option: ", 1, 2) == 2;
		}

		// Prepare items before adding them to the shopping cart.
		List<OrderItem> newItems = new ArrayList<>();

		if (customizeIndividually) {

			for (int i = 0; i < quantity; i++) {

				System.out.println("\nCustomizing product " + (i + 1) + " of " + quantity);

				newItems.add(configureProduct(scanner, menuItem, 1, drinkCustomization));
			}

		} else {

			newItems.add(configureProduct(scanner, menuItem, quantity, drinkCustomization));
		}

		// Confirm all configured products before adding them to the cart.
		if (InputValidator.confirmAction(scanner, "Add product(s) to the order (Y/N): ")) {

			for (OrderItem item : newItems) {

				orderService.addItem(order, item);
			}

			System.out.println("Product(s) added to the order.");

		} else {

			System.out.println("Product selection cancelled.");
		}
	}

	/**
	 * Initializes a product and allows the employee to modify its default recipe
	 * when requested.
	 */
	private OrderItem configureProduct(Scanner scanner, MenuItem menuItem, int quantity,
			DrinkCustomization drinkCustomization) throws SQLException {

		OrderItem item = orderService.createOrderItem(menuItem, quantity);

		if (!item.getCustomizations().isEmpty()) {

			drinkCustomization.displayCurrentRecipe(item);

			if (InputValidator.confirmAction(scanner, "Customize this drink (Y/N): ")) {

				drinkCustomization.customizeDrink(item);
			}

		} else {

			System.out.printf("%d x %s | Total: $%.2f%n", quantity, menuItem.getName(), item.getLineTotal());
		}

		return item;
	}

	/**
	 * Displays the shopping cart heading and current order details.
	 */
	private void displayCart(Order order) {

		ConsoleDisplay.printHeading("SHOPPING CART", 60);
		ConsoleDisplay.displayOrderDetails(order);
	}

	/**
	 * Allows the employee to update an existing cart item's quantity or selected
	 * customizations.
	 */
	private void editOrderItem(Scanner scanner, Order order, DrinkCustomization drinkCustomization) {

		int lineNumber = selectCartItem(scanner, order);

		if (lineNumber == 0) {
			return;
		}

		OrderItem item = orderService.getOrderItem(order, lineNumber);

		// Determine which editing options are available for this product.
		String[] options = item.getCustomizations().isEmpty() ? new String[] { "Update Quantity" }
				: new String[] { "Update Quantity", "Update Customizations" };

		ConsoleNav editNavigation = new ConsoleNav("EDIT ORDER ITEM", item.getMenuItem().getName(), "Return to Order",
				options);

		while (true) {

			editNavigation.display();

			System.out.println("Quantity: " + item.getQuantity());

			String choice = editNavigation.getSelection(scanner);

			switch (choice) {

			case "1":
				int quantity = InputValidator.getIntegerInput(scanner, "Enter new quantity (1-99): ", 1, 99);

				orderService.updateQuantity(order, lineNumber, quantity);

				System.out.println("Quantity updated.");
				break;

			case "2":
				drinkCustomization.customizeDrink(item);
				break;

			case "0":
				return;
			}
		}
	}

	/**
	 * Removes a selected item after employee confirmation.
	 */
	private void removeOrderItem(Scanner scanner, Order order) {

		int lineNumber = selectCartItem(scanner, order);

		if (lineNumber == 0) {
			return;
		}

		if (InputValidator.confirmAction(scanner, "Remove this order item (Y/N): ")) {

			orderService.removeItem(order, lineNumber);

			System.out.println("Order item removed.");
		}
	}

	/**
	 * Displays the shopping cart and allows selection using the displayed order
	 * line number.
	 */
	private int selectCartItem(Scanner scanner, Order order) {

		displayCart(order);

		if (order.isEmpty()) {
			return 0;
		}

		return InputValidator.getIntegerInput(scanner, "Enter item number (0 to cancel): ", 0, order.getItems().size());
	}

	/**
	 * Reviews the order, collects payment, and saves the completed transaction to
	 * the database. Returns true when checkout succeeds.
	 */
	private boolean checkoutOrder(Scanner scanner, Order order) throws SQLException {

		if (order.isEmpty()) {

			System.out.println("The shopping cart is empty.");
			return false;
		}

		// Review the complete order before collecting payment.
		displayCart(order);

		if (!InputValidator.confirmAction(scanner, "Proceed to payment (Y/N): ")) {

			System.out.println("Checkout cancelled.");
			return false;
		}

		paymentNavigation.display();

		String choice = paymentNavigation.getSelection(scanner);

		Payment payment;

		switch (choice) {

		case "1":
			// Collect cash and validate the amount received.
			BigDecimal amountReceived = InputValidator.getMonetaryAmount(scanner, "Enter cash amount received: $",
					order.getTotalAmount(), new BigDecimal("99999999.99"));

			payment = checkoutService.createCashPayment(order, amountReceived);
			break;

		case "2":
			// Simulate a card payment without collecting card details.
			payment = checkoutService.createCardPayment(order);
			break;

		case "0":
			System.out.println("Checkout cancelled.");
			return false;

		default:
			return false;
		}

		// Review payment information before saving the order.
		ConsoleDisplay.printHeading("PAYMENT REVIEW", 40);

		System.out.println("Payment Method: " + payment.getPaymentMethod());
		System.out.printf("Total Amount:    $%.2f%n", payment.getTotalAmount());
		System.out.printf("Amount Received: $%.2f%n", payment.getAmountReceived());
		System.out.printf("Change Due:      $%.2f%n", payment.getChangeDue());

		if (!InputValidator.confirmAction(scanner, "Confirm payment and complete checkout (Y/N): ")) {

			System.out.println("Payment cancelled.");
			return false;
		}

		// Save the order, products, and customizations.
		int orderId = checkoutService.checkout(order, payment);

		// Display the receipt only after successful persistence.
		displayReceipt(orderId, order, payment);

		// Provide document options for the successfully saved order.
		displayReceiptOptions(scanner, orderId);

		return true;
	}

	/**
	 * Displays a receipt for a successfully processed order.
	 */
	private void displayReceipt(int orderId, Order order, Payment payment) {

		ConsoleDisplay.printHeading("SWEET CREAM CAFE - CUSTOMER RECEIPT", 60);

		System.out.println("Order ID: " + orderId);
		System.out.println("Order Status: Pending");

		ConsoleDisplay.printDivider("-", 60);

		// Reuse itemized order details without the shopping cart heading.
		ConsoleDisplay.displayOrderDetails(order);

		System.out.println("Payment Method: " + payment.getPaymentMethod());
		System.out.printf("Amount Received: $%.2f%n", payment.getAmountReceived());
		System.out.printf("Change Due:      $%.2f%n", payment.getChangeDue());

		ConsoleDisplay.printDivider("=", 60);

		System.out.println("Payment completed successfully!");
		System.out.println("Thank you for visiting Sweet Cream Cafe!");

		ConsoleDisplay.printDivider("=", 60);
	}

	/**
	 * Allows employees to view, save, or print a receipt after a successful
	 * checkout.
	 */
	private void displayReceiptOptions(Scanner scanner, int orderId) {

		System.out.print("\nPress Enter to continue...");
		scanner.nextLine();

		documentNavigation.start(scanner, "Receipt", "Return to Main Menu", "receipts", "Receipt_Order_" + orderId,
				destination -> {

					try {
						return receiptDocumentService.exportReceipt(orderId, destination);

					} catch (SQLException exception) {

						// Handle receipt retrieval failures separately
						// from the successfully completed checkout.
						throw new IOException("Unable to retrieve receipt information.", exception);
					}
				});
	}

}
