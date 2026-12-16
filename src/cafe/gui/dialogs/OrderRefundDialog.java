package cafe.gui.dialogs;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.sql.SQLException;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;

import cafe.gui.GuiComponents;
import cafe.gui.GuiTheme;
import cafe.gui.components.GuiForm;
import cafe.models.SavedOrder;
import cafe.services.OrderService;
import cafe.utils.InputValidator;

/**
 * Provides a shared cancellation and full refund dialog for saved orders.
 */
public class OrderRefundDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private final OrderService orderService = new OrderService();

	private final SavedOrder order;

	private final boolean cancellation;

	private final JTextArea reasonField = new JTextArea(3, 30);

	private final JLabel validationMessage = GuiForm.createValidationMessage();

	private final JButton backButton = GuiTheme.createSecondaryButton("Go Back");

	private final JButton confirmButton;

	private boolean processing;

	private boolean refunded;

	private OrderRefundDialog(Window owner, SavedOrder order) {

		super(owner, order.isActive() ? "Cancel Order" : "Refund Order", ModalityType.APPLICATION_MODAL);

		this.order = order;
		cancellation = orderService.canCancel(order);

		confirmButton = GuiTheme.createDangerButton(cancellation ? "Cancel & Refund" : "Process Refund");

		setDefaultCloseOperation(DISPOSE_ON_CLOSE);
		setResizable(false);
		setContentPane(createContent());

		backButton.addActionListener(_ -> dispose());
		confirmButton.addActionListener(_ -> submitRefund());

		pack();
		setLocationRelativeTo(owner);
	}

	/**
	 * Displays the original payment information and the required refund reason.
	 */
	private JPanel createContent() {

		JPanel content = new JPanel(new BorderLayout(0, GuiTheme.LARGE_SPACING));
		content.setBackground(GuiTheme.PALE_TEAL);
		content.setBorder(GuiTheme.createPadding(GuiTheme.LARGE_SPACING));

		content.add(
				GuiComponents.createPageHeading(cancellation ? "Cancel Order" : "Refund Order",
						"A full simulated refund will be recorded using the original payment method."),
				BorderLayout.NORTH);

		JPanel card = GuiComponents.createRoundedCard();
		card.setLayout(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));

		JPanel summary = new JPanel(new GridLayout(0, 2, GuiTheme.SMALL_SPACING, GuiTheme.SMALL_SPACING));
		summary.setOpaque(false);

		addSummaryRow(summary, "Order ID", "#" + order.orderId());
		addSummaryRow(summary, "Customer", order.customerName());
		addSummaryRow(summary, "Current Status", order.status());
		addSummaryRow(summary, "New Status", cancellation ? "Cancelled" : "Refunded");
		addSummaryRow(summary, "Refund Method", order.paymentMethod());
		addSummaryRow(summary, "Refund Amount", refundAmount());

		card.add(summary, BorderLayout.NORTH);

		JPanel form = GuiForm.createForm();

		reasonField.setFont(GuiTheme.BODY_FONT);
		reasonField.setLineWrap(true);
		reasonField.setWrapStyleWord(true);

		JScrollPane reasonScroll = new JScrollPane(reasonField);
		reasonScroll.setPreferredSize(new Dimension(440, 80));

		form.add(GuiForm.createField(cancellation ? "Cancellation Reason" : "Refund Reason", reasonScroll, true));
		form.add(GuiForm.createRequiredFieldsNote());
		form.add(validationMessage);

		card.add(form, BorderLayout.CENTER);

		content.add(card, BorderLayout.CENTER);

		JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, GuiTheme.SMALL_SPACING, 0));
		actions.setOpaque(false);
		actions.add(backButton);
		actions.add(confirmButton);

		content.add(actions, BorderLayout.SOUTH);

		return content;
	}

	private void addSummaryRow(JPanel summary, String title, String value) {

		summary.add(new JLabel(title));

		JLabel information = new JLabel(value);
		information.putClientProperty("html.disable", true);
		information.setFont(GuiTheme.BOLD_FONT);

		summary.add(information);
	}

	private String refundAmount() {

		return String.format(Locale.US, "$%,.2f", order.totalAmount());
	}

	/**
	 * Validates the reason before processing the full refund.
	 */
	private void submitRefund() {

		if (processing) {
			return;
		}

		String reason = reasonField.getText().trim();

		if (!InputValidator.isValidRequiredInput(reason, 255)) {

			GuiForm.showValidationMessage(validationMessage, "Enter a reason of 1 to 255 characters.");
			reasonField.requestFocusInWindow();
			return;
		}

		GuiForm.showValidationMessage(validationMessage, null);

		setProcessing(true);

		SwingWorker<Boolean, Void> worker = new SwingWorker<>() {

			@Override
			protected Boolean doInBackground() throws SQLException {

				return orderService.refundOrder(order, reason);
			}

			@Override
			protected void done() {

				try {

					if (get()) {

						refunded = true;

						JOptionPane.showMessageDialog(OrderRefundDialog.this,
								"Order #" + order.orderId() + (cancellation ? " cancelled" : " refunded")
										+ " successfully.\nFull refund: " + refundAmount() + " via "
										+ order.paymentMethod() + ".",
								"Refund Recorded", JOptionPane.INFORMATION_MESSAGE);

						dispose();

					} else {

						JOptionPane.showMessageDialog(OrderRefundDialog.this,
								"The order may have changed. Refresh the order list and try again.",
								"Unable to Process Refund", JOptionPane.WARNING_MESSAGE);

						dispose();
					}

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();
					showRefundError();

				} catch (ExecutionException exception) {

					showRefundError();
				}
			}
		};

		worker.execute();
	}

	private void setProcessing(boolean processing) {

		this.processing = processing;

		reasonField.setEnabled(!processing);
		backButton.setEnabled(!processing);
		confirmButton.setEnabled(!processing);

		confirmButton.setText(processing ? "Processing..." : cancellation ? "Cancel & Refund" : "Process Refund");

		setDefaultCloseOperation(processing ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
	}

	private void showRefundError() {

		setProcessing(false);

		GuiForm.showValidationMessage(validationMessage, "Unable to process the refund. Please try again.");
	}

	/**
	 * Opens the dialog if the order is eligible and returns whether a refund was
	 * successfully recorded.
	 */
	public static boolean showDialog(Window owner, SavedOrder order) {

		if (!new OrderService().canRefund(order)) {

			JOptionPane.showMessageDialog(owner, "This order is not eligible for a refund.", "Refund Unavailable",
					JOptionPane.WARNING_MESSAGE);

			return false;
		}

		OrderRefundDialog dialog = new OrderRefundDialog(owner, order);
		dialog.setVisible(true);
		return dialog.refunded;
	}
}
