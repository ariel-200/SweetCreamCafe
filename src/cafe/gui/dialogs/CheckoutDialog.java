package cafe.gui.dialogs;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import cafe.gui.GuiComponents;
import cafe.gui.GuiTheme;
import cafe.gui.components.GuiForm;
import cafe.logging.ApplicationLogger;
import cafe.models.Order;
import cafe.models.OrderItem;
import cafe.models.Payment;
import cafe.services.CheckoutService;
import cafe.services.CustomizationService;

/**
 * Reviews the current order and processes a simulated cash or card payment.
 */
public class CheckoutDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	private static final BigDecimal MAX_PAYMENT = new BigDecimal("99999999.99");

	/**
	 * Contains the saved order ID and confirmed payment information.
	 */
	public record Result(int orderId, Payment payment) {
	}

	private final Order order;

	private final CheckoutService checkoutService = new CheckoutService();
	private final CustomizationService customizationService = new CustomizationService();

	private final JLabel customerName = GuiTheme.createHeading("");

	private final JButton changeCustomer = GuiTheme.createSecondaryButton("Change Customer");

	private final JButton cashButton = GuiTheme.createSecondaryButton("Cash");
	private final JButton cardButton = GuiTheme.createSecondaryButton("Card");

	private final JTextField received = new JTextField();

	private final JLabel changeDue = GuiTheme.createHeading("—");

	private final JLabel validation = GuiForm.createValidationMessage();

	private final JLabel paymentNote = GuiTheme.createMutedLabel("");

	private final JButton back = GuiTheme.createSecondaryButton("Back to Order");

	private final JButton confirm = GuiTheme.createPrimaryButton("Confirm Payment");

	private boolean cash = true;
	private boolean saving;

	private String cashText = "";

	private Result result;

	/**
	 * Initializes the checkout dialog.
	 */
	private CheckoutDialog(Window owner, Order order) {

		super(owner, "Checkout", ModalityType.APPLICATION_MODAL);

		this.order = order;

		setDefaultCloseOperation(DISPOSE_ON_CLOSE);

		JPanel content = new JPanel(new BorderLayout(0, 16));

		content.setBackground(GuiTheme.PALE_TEAL);
		content.setBorder(GuiTheme.createPadding(24));
		content.setPreferredSize(new Dimension(880, 640));

		content.add(GuiComponents.createPageHeading("Checkout", "Review the order and confirm payment."),
				BorderLayout.NORTH);

		// Create the two-column checkout workspace.

		JPanel workspace = new JPanel(new BorderLayout(16, 0));

		workspace.setOpaque(false);

		workspace.add(createOrderSummary(), BorderLayout.CENTER);
		workspace.add(createPaymentCard(), BorderLayout.EAST);

		content.add(workspace, BorderLayout.CENTER);

		// Create the dialog actions.

		JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

		actions.setOpaque(false);

		actions.add(back);
		actions.add(confirm);

		content.add(actions, BorderLayout.SOUTH);

		// Connect checkout actions.

		back.addActionListener(_ -> dispose());

		confirm.addActionListener(_ -> confirmPayment());

		cashButton.addActionListener(_ -> selectPaymentMethod(true));

		cardButton.addActionListener(_ -> selectPaymentMethod(false));

		changeCustomer.addActionListener(_ -> selectCustomer());

		// Update change due whenever the cash amount changes.

		received.getDocument().addDocumentListener(new DocumentListener() {

			@Override
			public void insertUpdate(DocumentEvent event) {

				updatePayment();
			}

			@Override
			public void removeUpdate(DocumentEvent event) {

				updatePayment();
			}

			@Override
			public void changedUpdate(DocumentEvent event) {

				updatePayment();
			}
		});

		customerName.setText(order.getCustomerName());

		updatePaymentMethod();

		setContentPane(content);

		setMinimumSize(new Dimension(780, 600));

		pack();

		setLocationRelativeTo(owner);
	}

	/**
	 * Creates the order review, customer selection and totals.
	 */
	private JPanel createOrderSummary() {

		JPanel summary = GuiComponents.createRoundedCard();

		summary.setLayout(new BorderLayout(0, 12));

		JPanel header = GuiForm.createForm();

		header.add(GuiTheme.createHeading("Order Summary"));
		header.add(Box.createVerticalStrut(12));

		// Display the currently selected customer.

		JPanel customer = new JPanel(new BorderLayout(8, 4));

		customer.setBackground(GuiTheme.PALE_TEAL);
		customer.setBorder(GuiTheme.createPadding(8));
		customer.setAlignmentX(LEFT_ALIGNMENT);

		customer.add(GuiTheme.createMutedLabel("Customer"), BorderLayout.NORTH);

		customerName.putClientProperty("html.disable", true);

		customer.add(customerName, BorderLayout.CENTER);
		customer.add(changeCustomer, BorderLayout.EAST);

		customer.setMaximumSize(new Dimension(Integer.MAX_VALUE, customer.getPreferredSize().height));

		header.add(customer);

		summary.add(header, BorderLayout.NORTH);

		// Display the products and selected customizations.

		JEditorPane items = new JEditorPane("text/html", buildItemSummary());

		items.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, true);

		items.setFont(GuiTheme.BODY_FONT);
		items.setEditable(false);
		items.setBackground(GuiTheme.WHITE);
		items.setBorder(BorderFactory.createEmptyBorder());
		items.setCaretPosition(0);

		JScrollPane scroll = new JScrollPane(items);

		scroll.setBorder(BorderFactory.createEmptyBorder());

		scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

		scroll.getVerticalScrollBar().setUnitIncrement(16);

		scroll.getViewport().setBackground(GuiTheme.WHITE);

		summary.add(scroll, BorderLayout.CENTER);

		// Display the complete order totals.

		JPanel totals = GuiForm.createForm();

		totals.setBorder(
				BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, GuiTheme.BORDER_COLOR),
						BorderFactory.createEmptyBorder(8, 0, 0, 0)));

		String taxRate = order.getTaxRate().movePointRight(2).stripTrailingZeros().toPlainString();

		totals.add(priceRow("Subtotal", money(order.getSubtotal()), false));

		totals.add(Box.createVerticalStrut(6));

		totals.add(priceRow("Sales Tax (" + taxRate + "%)", money(order.getTaxAmount()), false));

		totals.add(Box.createVerticalStrut(10));

		totals.add(priceRow("Total", money(order.getTotalAmount()), true));

		summary.add(totals, BorderLayout.SOUTH);

		return summary;
	}

	/**
	 * Produces a read-only display of order items and selected recipes.
	 */
	private String buildItemSummary() {

		StringBuilder html = new StringBuilder("<html><body>");

		for (OrderItem item : order.getItems()) {

			html.append("<table width='100%' cellspacing='0' cellpadding='4'>").append("<tr><td><b><font color='")
					.append(htmlColor(GuiTheme.DEEP_TEAL)).append("'>").append(item.getQuantity()).append(" &times; ")
					.append(escapeHtml(item.getMenuItem().getName()))
					.append("</font></b></td><td align='right'><b><font color='").append(htmlColor(GuiTheme.DEEP_TEAL))
					.append("'>").append(money(item.getLineTotal())).append("</font></b></td></tr>");

			String recipe = customizationService.getRecipeSummary(item);

			if (!recipe.isBlank()) {

				html.append("<tr><td colspan='2'><font color='").append(htmlColor(GuiTheme.MUTED_TEXT)).append("'>")
						.append(escapeHtml(recipe)).append("</font></td></tr>");
			}

			html.append("</table><hr>");
		}

		return html.append("</body></html>").toString();
	}

	/**
	 * Creates the payment method and payment information controls.
	 */
	private JPanel createPaymentCard() {

		JPanel payment = GuiComponents.createRoundedCard();

		payment.setLayout(new BorderLayout());

		payment.setPreferredSize(new Dimension(352, 400));

		JPanel form = GuiForm.createForm();

		form.add(GuiTheme.createHeading("Payment Information"));

		form.add(Box.createVerticalStrut(20));

		JLabel method = new JLabel("Payment Method");

		method.setFont(GuiTheme.BOLD_FONT);
		method.setAlignmentX(LEFT_ALIGNMENT);

		form.add(method);

		form.add(Box.createVerticalStrut(8));

		// Display cash and card payment buttons.

		JPanel methods = new JPanel(new GridLayout(1, 2, 8, 0));

		methods.setOpaque(false);
		methods.setAlignmentX(LEFT_ALIGNMENT);

		methods.add(cashButton);
		methods.add(cardButton);

		methods.setMaximumSize(new Dimension(Integer.MAX_VALUE, methods.getPreferredSize().height));

		form.add(methods);

		form.add(Box.createVerticalStrut(24));

		form.add(GuiForm.createTextField("Amount Received ($)", received, false));

		validation.setAlignmentX(LEFT_ALIGNMENT);

		form.add(validation);

		form.add(Box.createVerticalStrut(12));

		// Display calculated change.

		JPanel changeRow = new JPanel(new BorderLayout(8, 0));

		changeRow.setBackground(GuiTheme.SOFT_MINT);
		changeRow.setBorder(GuiTheme.createPadding(10));
		changeRow.setAlignmentX(LEFT_ALIGNMENT);

		changeRow.add(GuiTheme.createHeading("Change Due"), BorderLayout.WEST);

		changeRow.add(changeDue, BorderLayout.EAST);

		changeRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, changeRow.getPreferredSize().height));

		form.add(changeRow);

		form.add(Box.createVerticalStrut(12));

		paymentNote.setAlignmentX(LEFT_ALIGNMENT);

		form.add(paymentNote);

		payment.add(form, BorderLayout.NORTH);

		return payment;
	}

	/**
	 * Creates a consistently styled row for order totals.
	 */
	private JPanel priceRow(String label, String amount, boolean highlighted) {

		JPanel row = new JPanel(new BorderLayout(8, 0));

		if (highlighted) {

			row.setBackground(GuiTheme.SOFT_MINT);
			row.setBorder(GuiTheme.createPadding(8));

		} else {

			row.setOpaque(false);
		}

		JLabel name = highlighted ? GuiTheme.createHeading(label) : new JLabel(label);

		JLabel value = highlighted ? GuiTheme.createHeading(amount) : new JLabel(amount);

		if (!highlighted) {

			value.setFont(GuiTheme.BOLD_FONT);
		}

		row.add(name, BorderLayout.WEST);
		row.add(value, BorderLayout.EAST);

		row.setAlignmentX(LEFT_ALIGNMENT);

		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));

		return row;
	}

	/**
	 * Allows the customer to be changed before confirming payment.
	 */
	private void selectCustomer() {

		if (saving) {

			return;
		}

		OrderCustomerDialog.Selection selection = OrderCustomerDialog.showDialog(this);

		if (selection.confirmed()) {

			order.setCustomer(selection.customer());

			customerName.setText(order.getCustomerName());
		}
	}

	/**
	 * Switches between cash and simulated card payment.
	 */
	private void selectPaymentMethod(boolean useCash) {

		if (saving || cash == useCash) {

			return;
		}

		if (cash) {

			cashText = received.getText();
		}

		cash = useCash;

		updatePaymentMethod();
	}

	/**
	 * Updates the selected payment method and amount input.
	 */
	private void updatePaymentMethod() {

		cashButton.setBackground(cash ? GuiTheme.SOFT_MINT : GuiTheme.WHITE);

		cardButton.setBackground(cash ? GuiTheme.WHITE : GuiTheme.SOFT_MINT);

		received.setEditable(cash && !saving);

		received.setText(cash ? cashText : order.getTotalAmount().toPlainString());

		paymentNote.setText(cash ? "This payment is simulated." : "Simulated card payment; no card details needed.");

		updatePayment();
	}

	/**
	 * Validates cash input without incorrectly rounding entered values.
	 */
	private static BigDecimal parseCashAmount(String input) {

		String value = input.trim();

		if (value.isEmpty()) {

			throw new IllegalArgumentException("Enter the amount received.");
		}

		if (!value.matches("[0-9]+(\\.[0-9]{1,2})?")) {

			throw new IllegalArgumentException("Enter a valid amount with up to 2 decimal places.");
		}

		BigDecimal amount = new BigDecimal(value);

		if (amount.compareTo(MAX_PAYMENT) > 0) {

			throw new IllegalArgumentException("Amount exceeds the supported limit.");
		}

		return amount;
	}

	/**
	 * Reuses existing checkout logic to validate and calculate payment.
	 */
	private Payment createPayment() {

		if (order.getTotalAmount().compareTo(MAX_PAYMENT) > 0) {

			throw new IllegalArgumentException("Order total exceeds the supported limit.");
		}

		return cash ? checkoutService.createCashPayment(order, parseCashAmount(received.getText()))
				: checkoutService.createCardPayment(order);
	}

	/**
	 * Updates change due and determines whether payment can be confirmed.
	 */
	private void updatePayment() {

		if (saving) {

			return;
		}

		try {

			Payment payment = createPayment();

			changeDue.setText(money(payment.getChangeDue()));

			GuiForm.showValidationMessage(validation, null);

			confirm.setEnabled(true);

		} catch (IllegalArgumentException | ArithmeticException exception) {

			changeDue.setText("—");

			GuiForm.showValidationMessage(validation, exception.getMessage());

			confirm.setEnabled(false);
		}
	}

	/**
	 * Submits payment and saves the order using a database transaction.
	 */
	private void confirmPayment() {

		if (saving) {

			return;
		}

		Payment payment;

		try {

			payment = createPayment();

		} catch (IllegalArgumentException | ArithmeticException exception) {

			updatePayment();

			return;
		}

		setSaving(true);

		new SwingWorker<Integer, Void>() {

			@Override
			protected Integer doInBackground() throws SQLException {

				return checkoutService.checkout(order, payment);
			}

			@Override
			protected void done() {

				try {

					result = new Result(get(), payment);

					dispose();

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();

					showSaveError(exception);

				} catch (ExecutionException exception) {

					showSaveError(exception.getCause());
				}
			}

		}.execute();
	}

	/**
	 * Prevents duplicate submissions or closure while saving the order.
	 */
	private void setSaving(boolean saving) {

		this.saving = saving;

		back.setEnabled(!saving);
		cashButton.setEnabled(!saving);
		cardButton.setEnabled(!saving);
		changeCustomer.setEnabled(!saving);

		received.setEditable(cash && !saving);

		confirm.setText(saving ? "Processing..." : "Confirm Payment");

		confirm.setEnabled(false);

		setDefaultCloseOperation(saving ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);

		if (saving) {

			GuiForm.showValidationMessage(validation, null);

		} else {

			updatePayment();
		}
	}

	/**
	 * Displays a checkout error without discarding the current order.
	 */
	private void showSaveError(Throwable cause) {

		ApplicationLogger.warning("Unable to complete checkout: " + cause);

		setSaving(false);

		if (cause instanceof IllegalArgumentException) {

			GuiForm.showValidationMessage(validation, "Review the current order and try again.");

			JOptionPane.showMessageDialog(this, cause.getMessage(), "Unable to Complete Checkout",
					JOptionPane.WARNING_MESSAGE);

		} else {

			GuiForm.showValidationMessage(validation, "Unable to save the order. Please try again.");
		}
	}

	/**
	 * Formats monetary values for display.
	 */
	private static String money(BigDecimal amount) {

		return String.format(Locale.US, "$%,.2f", amount);
	}

	/**
	 * Converts a theme color to an HTML color value.
	 */
	private static String htmlColor(Color color) {

		return String.format("#%06X", color.getRGB() & 0xFFFFFF);
	}

	/**
	 * Preserves product names and recipes as plain HTML text.
	 */
	private static String escapeHtml(String text) {

		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}

	/**
	 * Displays checkout and returns the confirmed payment result.
	 */
	public static Result showDialog(Window owner, Order order) {

		CheckoutDialog dialog = new CheckoutDialog(owner, order);

		dialog.setVisible(true);

		return dialog.result;
	}
}
