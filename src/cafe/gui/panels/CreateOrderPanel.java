package cafe.gui.panels;

import java.awt.BorderLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import cafe.database.OrderDAO;
import cafe.gui.GuiComponents;
import cafe.gui.GuiTheme;
import cafe.gui.MenuImages;
import cafe.gui.components.MenuBrowserPanel;
import cafe.gui.components.OrderCartPanel;
import cafe.gui.dialogs.CheckoutDialog;
import cafe.gui.dialogs.DocumentOptionsDialog;
import cafe.gui.dialogs.OrderCustomerDialog;
import cafe.gui.dialogs.ProductCustomizationDialog;
import cafe.logging.ApplicationLogger;
import cafe.models.Customer;
import cafe.models.MenuItem;
import cafe.models.Order;
import cafe.models.OrderItem;
import cafe.models.Payment;
import cafe.models.SavedOrder;
import cafe.services.OrderService;
import cafe.services.OrderService.ReorderResult;

/**
 * Coordinates the order creation workflow, menu browsing, and shopping cart.
 */
public class CreateOrderPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	private final OrderService orderService = new OrderService();

	private Order order = orderService.createOrder(null);

	private final OrderDAO orderDAO = new OrderDAO();

	private List<SavedOrder> previousOrders = List.of();

	private boolean adding;

	private final MenuBrowserPanel menuBrowser;
	private final OrderCartPanel orderCart;

	/**
	 * Initializes the order creation workspace.
	 */
	public CreateOrderPanel() {

		setLayout(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));

		setBackground(GuiTheme.PALE_TEAL);

		setBorder(GuiTheme.createPadding(GuiTheme.LARGE_SPACING));

		add(GuiComponents.createPageHeading("Create Order", "Select products and build a customer order."),
				BorderLayout.NORTH);

		// Connect the menu browser and shopping cart to order actions.

		menuBrowser = new MenuBrowserPanel(this::selectProduct);

		orderCart = new OrderCartPanel(order, this::editItem, this::removeItem, this::clearOrder, this::selectCustomer,
				this::reorderPreviousOrder, this::checkout);

		JPanel workspace = new JPanel(new BorderLayout(GuiTheme.MEDIUM_SPACING, 0));

		workspace.setOpaque(false);

		workspace.add(menuBrowser, BorderLayout.CENTER);
		workspace.add(orderCart, BorderLayout.EAST);

		add(workspace, BorderLayout.CENTER);

		addComponentListener(new ComponentAdapter() {

			@Override
			public void componentShown(ComponentEvent event) {

				refreshMenu();
			}
		});
	}

	/**
	 * Refreshes menu availability when the ordering workspace is displayed.
	 */
	public void refreshMenu() {

		menuBrowser.refreshMenu();
	}

	/**
	 * Selects or changes the customer without modifying existing cart items.
	 */
	private void selectCustomer() {

		if (adding) {

			return;
		}

		adding = true;

		refreshCart();

		OrderCustomerDialog.Selection selection = OrderCustomerDialog
				.showDialog(SwingUtilities.getWindowAncestor(this));

		if (!selection.confirmed()) {

			finishCartAction();

			return;
		}

		order.setCustomer(selection.customer());

		previousOrders = List.of();

		if (order.isGuest()) {

			finishCartAction();

		} else {

			loadPreviousOrders();
		}
	}

	/**
	 * Retrieves previous purchases for the selected customer.
	 */
	private void loadPreviousOrders() {

		Customer customer = order.getCustomer();

		new SwingWorker<List<SavedOrder>, Void>() {

			@Override
			protected List<SavedOrder> doInBackground() throws SQLException {

				return orderDAO.getPreviousOrdersByCustomer(customer.getCustomerId());
			}

			@Override
			protected void done() {

				try {

					previousOrders = get();

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();

				} catch (ExecutionException exception) {

					showOrderError(exception, "Unable to Load Previous Orders");

				} finally {

					finishCartAction();
				}
			}

		}.execute();
	}

	/**
	 * Restores products from a customer's previous purchase.
	 */
	private void reorderPreviousOrder() {

		if (adding || order.isGuest() || previousOrders.isEmpty()) {

			return;
		}

		adding = true;

		refreshCart();

		SavedOrder selected = OrderCustomerDialog.showPreviousOrderDialog(SwingUtilities.getWindowAncestor(this),
				order.getCustomerName(), previousOrders);

		if (selected == null) {

			finishCartAction();

			return;
		}

		// Prepare restored products separately from the current cart.

		Order restoredOrder = new Order(order.getCustomer());

		new SwingWorker<ReorderResult, Void>() {

			@Override
			protected ReorderResult doInBackground() throws SQLException {

				return orderService.reorderPreviousOrder(restoredOrder, selected);
			}

			@Override
			protected void done() {

				try {

					ReorderResult result = get();

					// Products have already been validated during restoration.

					for (OrderItem item : restoredOrder.getItems()) {

						order.addItem(item);
					}

					refreshCart();

					showReorderSummary(result);

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();

				} catch (ExecutionException exception) {

					showOrderError(exception, "Unable to Reorder Products");

				} finally {

					finishCartAction();
				}
			}

		}.execute();
	}

	/**
	 * Displays the reorder results and any availability or pricing warnings.
	 */
	private void showReorderSummary(ReorderResult result) {

		String message = result.itemsAdded() == 0 ? "No available products could be restored."
				: result.itemsAdded() + " product line(s) added to the current order.";

		if (!result.warnings().isEmpty()) {

			JTextArea information = new JTextArea(message + "\n\n" + String.join("\n", result.warnings()));

			information.setEditable(false);
			information.setLineWrap(true);
			information.setWrapStyleWord(true);
			information.setFont(GuiTheme.BODY_FONT);
			information.setColumns(35);
			information.setRows(8);
			information.setCaretPosition(0);

			JOptionPane.showMessageDialog(this, new JScrollPane(information), "Reorder Summary",
					JOptionPane.WARNING_MESSAGE);

		} else {

			JOptionPane.showMessageDialog(this, message, "Reorder Summary", JOptionPane.INFORMATION_MESSAGE);
		}
	}

	/**
	 * Restores normal cart interactions after an operation finishes.
	 */
	private void finishCartAction() {

		adding = false;

		refreshCart();
	}

	/**
	 * Retrieves the selected product's recipe and displays customization options.
	 */
	private void selectProduct(MenuItem item) {

		if (adding) {

			return;
		}

		adding = true;

		refreshCart();

		new SwingWorker<OrderItem, Void>() {

			@Override
			protected OrderItem doInBackground() throws SQLException {

				return orderService.createOrderItem(item, 1);
			}

			@Override
			protected void done() {

				try {

					OrderItem product = get();

					List<OrderItem> selected = ProductCustomizationDialog.showDialog(CreateOrderPanel.this, product,
							false, MenuImages.getProductImage(item, 120));

					for (OrderItem configured : selected) {

						orderService.addItem(order, configured);
					}

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();

				} catch (ExecutionException | IllegalArgumentException | IllegalStateException exception) {

					showOrderError(exception, "Unable to Add Product");

				} finally {

					adding = false;

					refreshCart();
				}
			}

		}.execute();
	}

	/**
	 * Edits an existing order item's quantity and recipe.
	 */
	private void editItem(int lineNumber) {

		if (adding) {

			return;
		}

		adding = true;

		refreshCart();

		try {

			OrderItem item = orderService.getOrderItem(order, lineNumber);

			List<OrderItem> selected = ProductCustomizationDialog.showDialog(this, item, true,
					MenuImages.getProductImage(item.getMenuItem(), 120));

			if (!selected.isEmpty()) {

				orderService.replaceItem(order, lineNumber, selected);
			}

		} catch (IllegalArgumentException | IllegalStateException exception) {

			showOrderError(exception, "Unable to Edit Product");

		} finally {

			adding = false;

			refreshCart();
		}
	}

	/**
	 * Removes an item from the current order.
	 */
	private void removeItem(int lineNumber) {

		if (adding) {

			return;
		}

		orderService.removeItem(order, lineNumber);

		refreshCart();
	}

	/**
	 * Displays checkout and completes the current order when payment is confirmed.
	 */
	private void checkout() {

		if (adding || order.isEmpty()) {

			return;
		}

		adding = true;

		refreshCart();

		Customer previousCustomer = order.getCustomer();

		CheckoutDialog.Result result = CheckoutDialog.showDialog(SwingUtilities.getWindowAncestor(this), order);

		if (result != null) {

			// Start a new guest order after successful payment.

			order = orderService.createOrder(null);

			previousOrders = List.of();

			finishCartAction();

			showCheckoutConfirmation(result);

		} else if (order.getCustomer() != previousCustomer) {

			// Refresh customer history if the customer changed during checkout.

			previousOrders = List.of();

			if (order.isGuest()) {

				finishCartAction();

			} else {

				loadPreviousOrders();
			}

		} else {

			// Preserve the unpaid order when returning from checkout.

			finishCartAction();
		}
	}

	/**
	 * Confirms successful checkout and offers the existing receipt preview.
	 */
	private void showCheckoutConfirmation(CheckoutDialog.Result result) {

		Payment payment = result.payment();

		String message = "Order #" + result.orderId() + " was created successfully.\n\n" + "Payment Method: "
				+ payment.getPaymentMethod() + "\n" + "Total Paid: "
				+ GuiComponents.formatMoney(payment.getTotalAmount());

		if ("Cash".equals(payment.getPaymentMethod())) {

			message += "\nAmount Received: " + GuiComponents.formatMoney(payment.getAmountReceived()) + "\nChange Due: "
					+ GuiComponents.formatMoney(payment.getChangeDue());
		}

		message += "\n\nThe order is now available in Active Orders.";

		String[] options = { "View Receipt", "New Order" };

		int choice = JOptionPane.showOptionDialog(this, message, "Order Created Successfully",
				JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, options, options[1]);

		if (choice == 0) {

			DocumentOptionsDialog.showReceipt(SwingUtilities.getWindowAncestor(this), result.orderId());
		}
	}

	/**
	 * Clears the unpaid order after confirmation.
	 */
	private void clearOrder() {

		if (adding || order.isEmpty()) {

			return;
		}

		int choice = JOptionPane.showConfirmDialog(this, "Remove all items from the current order?", "Clear Order",
				JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);

		if (choice == JOptionPane.YES_OPTION) {

			orderService.cancelOrder(order);

			refreshCart();
		}
	}

	/**
	 * Displays order creation errors.
	 */
	private void showOrderError(Exception exception, String title) {

		Throwable cause = exception instanceof ExecutionException ? exception.getCause() : exception;

		ApplicationLogger.warning(title + ": " + cause);

		JOptionPane.showMessageDialog(this, cause.getMessage(), title, JOptionPane.ERROR_MESSAGE);
	}

	/**
	 * Passes the current order and customer history to the shopping cart.
	 */
	private void refreshCart() {

		orderCart.setReorderAvailable(!previousOrders.isEmpty());

		orderCart.refresh(order, adding);
	}
}
