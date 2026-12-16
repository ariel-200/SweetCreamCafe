package cafe.gui.dialogs;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;

import cafe.database.OrderDAO;
import cafe.gui.GuiComponents;
import cafe.gui.GuiTheme;
import cafe.models.SavedOrder;
import cafe.models.SavedOrder.Refund;
import cafe.models.SavedOrder.SavedCustomization;
import cafe.models.SavedOrder.SavedOrderItem;
import cafe.services.CustomizationService;

/**
 * Displays historical purchase, payment, and refund information for an order.
 * Shared by Active Orders and Order History.
 */
public class OrderDetailsDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a", Locale.US);

	private final OrderDAO orderDAO = new OrderDAO();
	private final CustomizationService customizationService = new CustomizationService();

	private final JPanel details = new JPanel();

	private final JButton receiptButton = GuiTheme.createSecondaryButton("View Receipt");

	private record OrderDetails(SavedOrder order, List<SavedOrderItem> items, Refund refund) {
	}

	private OrderDetailsDialog(Window owner, int orderId) {

		super(owner, "Order Details", ModalityType.APPLICATION_MODAL);

		setDefaultCloseOperation(DISPOSE_ON_CLOSE);

		JPanel content = new JPanel(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));
		content.setBackground(GuiTheme.PALE_TEAL);
		content.setBorder(GuiTheme.createPadding(GuiTheme.LARGE_SPACING));
		content.setPreferredSize(new Dimension(720, 650));

		content.add(
				GuiComponents.createPageHeading("Order #" + orderId, "Review purchased items and payment information."),
				BorderLayout.NORTH);

		details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
		details.setBackground(GuiTheme.PALE_TEAL);
		details.add(GuiTheme.createMutedLabel("Loading order details..."));

		JScrollPane scrollPane = new JScrollPane(details);
		scrollPane.setBorder(null);
		scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		scrollPane.getVerticalScrollBar().setUnitIncrement(16);

		content.add(scrollPane, BorderLayout.CENTER);

		receiptButton.setEnabled(false);
		receiptButton.addActionListener(_ -> DocumentOptionsDialog.showReceipt(this, orderId));

		JButton closeButton = GuiTheme.createPrimaryButton("Close");
		closeButton.addActionListener(_ -> dispose());

		JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, GuiTheme.SMALL_SPACING, 0));
		actions.setOpaque(false);

		actions.add(receiptButton);
		actions.add(closeButton);

		content.add(actions, BorderLayout.SOUTH);

		setContentPane(content);
		setMinimumSize(new Dimension(560, 400));
		pack();
		setLocationRelativeTo(owner);

		loadOrder(orderId);
	}

	/**
	 * Retrieves the original saved information without blocking the interface.
	 */
	private void loadOrder(int orderId) {

		SwingWorker<OrderDetails, Void> worker = new SwingWorker<>() {

			@Override
			protected OrderDetails doInBackground() throws Exception {

				SavedOrder order = orderDAO.getOrderById(orderId);

				if (order == null) {
					return null;
				}

				return new OrderDetails(order, orderDAO.getOrderItems(orderId), orderDAO.getRefund(orderId));
			}

			@Override
			protected void done() {

				if (!isDisplayable()) {
					return;
				}

				try {

					OrderDetails result = get();

					if (result == null) {
						showLoadError("The selected order could not be found.");
					} else {
						displayOrder(result);
					}

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();
					showLoadError("Unable to retrieve order details.");

				} catch (ExecutionException exception) {

					showLoadError("Unable to retrieve order details. Please try again.");
				}
			}
		};

		worker.execute();
	}

	/**
	 * Builds the order summary, purchased items, payment, and refund sections.
	 */
	private void displayOrder(OrderDetails result) {

		details.removeAll();

		SavedOrder order = result.order();

		JPanel summary = createCard("Order Information");

		addRow(summary, "Customer", order.customerName());

		JLabel status = addRow(summary, "Status", order.status());
		status.setForeground(GuiTheme.getStatusForeground(order.status()));

		addRow(summary, "Order Date", order.orderDate().format(DATE_FORMAT));

		if (order.completedAt() != null) {
			addRow(summary, "Completed", order.completedAt().format(DATE_FORMAT));
		}

		addCard(summary);

		JPanel items = createCard("Purchased Items");

		if (result.items().isEmpty()) {
			items.add(GuiTheme.createMutedLabel("No purchased items found."));
		}

		for (SavedOrderItem item : result.items()) {

			addRow(items, item.quantity() + " x " + item.itemName(), money(item.lineTotal()))
					.setForeground(GuiTheme.DEEP_TEAL);

			addRow(items, "Unit Price", money(item.unitPrice()));

			for (SavedCustomization customization : item.customizations()) {

				String selection = customization.customizationName();

				if (customizationService.isQuantityBasedType(customization.customizationType())) {
					selection += " x" + customization.quantity();
				}

				addRow(items, customization.customizationType(), selection);
			}

			items.add(Box.createVerticalStrut(GuiTheme.SMALL_SPACING));
			items.add(new JSeparator());
			items.add(Box.createVerticalStrut(GuiTheme.SMALL_SPACING));
		}

		addCard(items);

		JPanel payment = createCard("Payment Information");

		addRow(payment, "Subtotal", money(order.subtotal()));
		addRow(payment, "Sales Tax", money(order.taxAmount()));
		addRow(payment, "Total", money(order.totalAmount())).setForeground(GuiTheme.DEEP_TEAL);
		addRow(payment, "Payment Method", order.paymentMethod());
		addRow(payment, "Amount Received", money(order.amountReceived()));
		addRow(payment, "Change Due", money(order.changeDue()));

		addCard(payment);

		if (result.refund() != null) {

			Refund refund = result.refund();

			JPanel refundCard = createCard("Refund Information");

			addRow(refundCard, "Refund ID", String.valueOf(refund.refundId()));
			addRow(refundCard, "Refund Amount", money(refund.refundAmount()));
			addRow(refundCard, "Refund Method", refund.refundMethod());
			addRow(refundCard, "Refund Date", refund.refundDate().format(DATE_FORMAT));

			JLabel reasonLabel = GuiTheme.createMutedLabel("Refund Reason");
			reasonLabel.setAlignmentX(LEFT_ALIGNMENT);
			refundCard.add(reasonLabel);

			JTextArea reason = new JTextArea(refund.refundReason(), 4, 25);
			reason.setFont(GuiTheme.BODY_FONT);
			reason.setEditable(false);
			reason.setOpaque(false);
			reason.setLineWrap(true);
			reason.setWrapStyleWord(true);
			reason.setAlignmentX(LEFT_ALIGNMENT);
			refundCard.add(reason);

			addCard(refundCard);
		}

		receiptButton.setEnabled(true);

		details.revalidate();
		details.repaint();
	}

	/**
	 * Creates a card for one section of the order details.
	 */
	private JPanel createCard(String title) {

		JPanel card = GuiComponents.createRoundedCard();
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

		JLabel heading = GuiTheme.createHeading(title);
		heading.setAlignmentX(LEFT_ALIGNMENT);

		card.add(heading);
		card.add(Box.createVerticalStrut(GuiTheme.SMALL_SPACING));

		return card;
	}

	/**
	 * Adds a labeled value to a details card.
	 */
	private JLabel addRow(JPanel card, String label, String value) {

		JPanel row = new JPanel(new BorderLayout(GuiTheme.MEDIUM_SPACING, 0));
		row.setOpaque(false);
		row.setAlignmentX(LEFT_ALIGNMENT);

		JLabel name = new JLabel(label);
		name.putClientProperty("html.disable", true);

		JLabel information = new JLabel(value);
		information.putClientProperty("html.disable", true);
		information.setFont(GuiTheme.BOLD_FONT);

		row.add(name, BorderLayout.WEST);
		row.add(information, BorderLayout.EAST);

		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));

		card.add(row);
		card.add(Box.createVerticalStrut(6));

		return information;
	}

	private void addCard(JPanel card) {

		card.setAlignmentX(LEFT_ALIGNMENT);
		card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));

		details.add(card);
		details.add(Box.createVerticalStrut(GuiTheme.MEDIUM_SPACING));
	}

	private String money(BigDecimal amount) {

		return String.format(Locale.US, "$%,.2f", amount);
	}

	private void showLoadError(String message) {

		receiptButton.setEnabled(false);

		details.removeAll();

		JLabel error = new JLabel(message);
		error.setForeground(GuiTheme.DANGER);

		details.add(error);
		details.revalidate();
		details.repaint();
	}

	/**
	 * Opens a read-only dialog for the selected order.
	 */
	public static void showDialog(Window owner, int orderId) {

		OrderDetailsDialog dialog = new OrderDetailsDialog(owner, orderId);
		dialog.setVisible(true);
	}
}
