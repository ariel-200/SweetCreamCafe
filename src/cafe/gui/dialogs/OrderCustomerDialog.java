package cafe.gui.dialogs;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.regex.Pattern;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import cafe.database.CustomerDAO;
import cafe.gui.GuiComponents;
import cafe.gui.GuiTheme;
import cafe.gui.components.GuiTable;
import cafe.models.Customer;
import cafe.models.SavedOrder;

/**
 * Selects an active customer, registers a new customer, or continues as a
 * guest.
 */
public class OrderCustomerDialog extends JDialog {

	private static final long serialVersionUID = 1L;

	/**
	 * Distinguishes a confirmed guest selection from a cancelled selection.
	 */
	public record Selection(boolean confirmed, Customer customer) {
	}

	private final CustomerDAO customerDAO = new CustomerDAO();

	private List<Customer> customers = List.of();

	private Selection result = new Selection(false, null);

	private final JTextField search = new JTextField();

	private final JLabel status = GuiTheme.createMutedLabel("Loading customers...");

	private final JButton register = GuiTheme.createSecondaryButton("+ Register Customer");

	private final JButton select = GuiTheme.createPrimaryButton("Select Customer");

	private final DefaultTableModel model = (DefaultTableModel) GuiTable.createReadOnlyModel(
			new String[] { "ID", "Customer Name", "Email", "Phone" }, Integer.class, String.class, String.class,
			String.class);

	private final JTable table = GuiTable.createTable(model);

	private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);

	/**
	 * Initializes the customer selection dialog.
	 */
	private OrderCustomerDialog(Window owner) {

		super(owner, "Select Customer", ModalityType.APPLICATION_MODAL);

		setDefaultCloseOperation(DISPOSE_ON_CLOSE);

		JPanel content = new JPanel(new BorderLayout(0, 16));

		content.setBackground(GuiTheme.PALE_TEAL);
		content.setBorder(GuiTheme.createPadding(24));
		content.setPreferredSize(new Dimension(850, 510));

		content.add(GuiComponents.createPageHeading("Select Customer",
				"Search registered customers or continue as a guest."), BorderLayout.NORTH);

		JPanel card = GuiComponents.createRoundedCard();

		card.setLayout(new BorderLayout(0, 12));

		JPanel filters = new JPanel(new BorderLayout(12, 4));

		filters.setOpaque(false);

		filters.add(GuiTheme.createMutedLabel("Search by Name, ID, Email or Phone"), BorderLayout.NORTH);

		search.setPreferredSize(new Dimension(280, 38));

		filters.add(search, BorderLayout.CENTER);
		filters.add(register, BorderLayout.EAST);

		card.add(filters, BorderLayout.NORTH);
		card.add(GuiTable.createScrollPane(table), BorderLayout.CENTER);
		card.add(status, BorderLayout.SOUTH);

		content.add(card, BorderLayout.CENTER);

		// Configure the customer table.

		table.setRowSorter(sorter);

		GuiTable.configureColumn(table, 0, 60, 80, SwingConstants.CENTER);
		GuiTable.configureColumn(table, 1, 220, SwingConstants.LEFT);
		GuiTable.configureColumn(table, 2, 300, SwingConstants.LEFT);
		GuiTable.configureColumn(table, 3, 160, SwingConstants.LEFT);

		// Create the dialog actions.

		JButton cancel = GuiTheme.createSecondaryButton("Cancel");

		JButton guest = GuiTheme.createSecondaryButton("Continue as Guest");

		JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

		actions.setOpaque(false);

		actions.add(cancel);
		actions.add(guest);
		actions.add(select);

		content.add(actions, BorderLayout.SOUTH);

		cancel.addActionListener(_ -> dispose());

		guest.addActionListener(_ -> accept(null));

		select.addActionListener(_ -> selectCustomer());

		select.setEnabled(false);

		table.getSelectionModel()
				.addListSelectionListener(_ -> select.setEnabled(table.getSelectedRow() >= 0 && table.isEnabled()));

		register.addActionListener(_ -> {

			if (CustomerDialog.showDialog(this, null)) {

				search.setText("");

				loadCustomers();
			}
		});

		// Apply search filtering automatically.

		search.getDocument().addDocumentListener(new DocumentListener() {

			@Override
			public void insertUpdate(DocumentEvent event) {

				applySearch();
			}

			@Override
			public void removeUpdate(DocumentEvent event) {

				applySearch();
			}

			@Override
			public void changedUpdate(DocumentEvent event) {

				applySearch();
			}
		});

		setContentPane(content);

		setMinimumSize(new Dimension(720, 430));

		pack();

		setLocationRelativeTo(owner);

		loadCustomers();
	}

	/**
	 * Retrieves active customers without blocking the graphical interface.
	 */
	private void loadCustomers() {

		table.setEnabled(false);
		search.setEnabled(false);
		register.setEnabled(false);
		select.setEnabled(false);

		status.setText("Loading customers...");

		new SwingWorker<List<Customer>, Void>() {

			@Override
			protected List<Customer> doInBackground() throws Exception {

				return customerDAO.getCustomers(null, null, true);
			}

			@Override
			protected void done() {

				if (!isDisplayable()) {

					return;
				}

				try {

					customers = get();

					model.setRowCount(0);

					for (Customer customer : customers) {

						model.addRow(new Object[] { customer.getCustomerId(), customer.getFullName(),
								customer.getEmail(), customer.getPhone() });
					}

					table.setEnabled(true);
					search.setEnabled(true);

					applySearch();

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();

					status.setText("Unable to load customers.");

				} catch (ExecutionException exception) {

					status.setText("Unable to load customers. Reopen this dialog to retry.");

				} finally {

					register.setEnabled(true);
				}
			}

		}.execute();
	}

	/**
	 * Filters the customer table using the entered search term.
	 */
	private void applySearch() {

		String filter = search.getText().trim();

		sorter.setRowFilter(filter.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(filter)));

		status.setText("Showing " + table.getRowCount() + " of " + customers.size() + " active customers");
	}

	/**
	 * Confirms the selected registered customer.
	 */
	private void selectCustomer() {

		int row = table.getSelectedRow();

		if (row >= 0 && table.isEnabled()) {

			accept(customers.get(table.convertRowIndexToModel(row)));
		}
	}

	/**
	 * Returns the confirmed customer or guest selection.
	 */
	private void accept(Customer customer) {

		result = new Selection(true, customer);

		dispose();
	}

	/**
	 * Displays the dialog and returns its selection.
	 */
	public static Selection showDialog(Window owner) {

		OrderCustomerDialog dialog = new OrderCustomerDialog(owner);

		dialog.setVisible(true);

		return dialog.result;
	}

	/**
	 * Opens the previous-order selector for the selected customer.
	 */
	public static SavedOrder showPreviousOrderDialog(Window owner, String customerName, List<SavedOrder> orders) {

		return PreviousOrderDialog.showDialog(owner, customerName, orders);
	}

	/**
	 * Selects one of a customer's previous orders for reordering.
	 */
	private static final class PreviousOrderDialog extends JDialog {

		private static final long serialVersionUID = 1L;

		private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a",
				Locale.US);

		private final List<SavedOrder> orders;

		private SavedOrder result;

		private final DefaultTableModel model = (DefaultTableModel) GuiTable.createReadOnlyModel(
				new String[] { "Order ID", "Order Date/Time", "Status", "Total" }, Integer.class, String.class,
				String.class, String.class);

		private final JTable table = GuiTable.createTable(model);

		/**
		 * Initializes the previous order selection dialog.
		 */
		private PreviousOrderDialog(Window owner, String customerName, List<SavedOrder> orders) {

			super(owner, "Reorder Previous Order", ModalityType.APPLICATION_MODAL);

			this.orders = List.copyOf(orders);

			setDefaultCloseOperation(DISPOSE_ON_CLOSE);

			JPanel content = new JPanel(new BorderLayout(0, 16));

			content.setBackground(GuiTheme.PALE_TEAL);
			content.setBorder(GuiTheme.createPadding(24));
			content.setPreferredSize(new Dimension(700, 440));

			content.add(GuiComponents.createPageHeading("Reorder Previous Order",
					"Choose a previous purchase for " + customerName + "."), BorderLayout.NORTH);

			JPanel card = GuiComponents.createRoundedCard();

			card.setLayout(new BorderLayout(0, 12));

			card.add(GuiTable.createScrollPane(table), BorderLayout.CENTER);

			card.add(GuiTheme.createMutedLabel("Available products will be added at current prices."),
					BorderLayout.SOUTH);

			content.add(card, BorderLayout.CENTER);

			// Populate historical orders.

			for (SavedOrder order : this.orders) {

				model.addRow(new Object[] { order.orderId(), order.orderDate().format(DATE_FORMAT), order.status(),
						String.format(Locale.US, "$%,.2f", order.totalAmount()) });
			}

			GuiTable.configureColumn(table, 0, 85, SwingConstants.CENTER);
			GuiTable.configureColumn(table, 1, 220, SwingConstants.LEFT);
			GuiTable.configureColumn(table, 2, 125, SwingConstants.CENTER);
			GuiTable.configureColumn(table, 3, 100, SwingConstants.RIGHT);

			GuiTable.configureStatusColumn(table, 2,
					Map.of("Completed", GuiTheme.getStatusForeground("Completed"), "Cancelled",
							GuiTheme.getStatusForeground("Cancelled"), "Refunded",
							GuiTheme.getStatusForeground("Refunded")));

			// Create the dialog actions.

			JButton cancel = GuiTheme.createSecondaryButton("Cancel");

			JButton details = GuiTheme.createSecondaryButton("View Details");

			JButton confirm = GuiTheme.createPrimaryButton("Add to Order");

			details.setEnabled(false);
			confirm.setEnabled(false);

			table.getSelectionModel().addListSelectionListener(_ -> {

				boolean selected = table.getSelectedRow() >= 0;

				details.setEnabled(selected);
				confirm.setEnabled(selected);
			});

			cancel.addActionListener(_ -> dispose());

			details.addActionListener(_ -> {

				SavedOrder selected = selectedOrder();

				if (selected != null) {

					OrderDetailsDialog.showDialog(this, selected.orderId());
				}
			});

			confirm.addActionListener(_ -> {

				SavedOrder selected = selectedOrder();

				if (selected == null) {

					return;
				}

				int answer = JOptionPane.showConfirmDialog(this,
						"Add available products from order #" + selected.orderId() + " to the current order?",
						"Confirm Reorder", JOptionPane.YES_NO_OPTION);

				if (answer == JOptionPane.YES_OPTION) {

					result = selected;

					dispose();
				}
			});

			JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

			actions.setOpaque(false);

			actions.add(cancel);
			actions.add(details);
			actions.add(confirm);

			content.add(actions, BorderLayout.SOUTH);

			setContentPane(content);

			setMinimumSize(new Dimension(600, 350));

			pack();

			setLocationRelativeTo(owner);
		}

		/**
		 * Retrieves the selected previous order.
		 */
		private SavedOrder selectedOrder() {

			int row = table.getSelectedRow();

			return row < 0 ? null : orders.get(table.convertRowIndexToModel(row));
		}

		/**
		 * Displays the previous order dialog.
		 */
		public static SavedOrder showDialog(Window owner, String customerName, List<SavedOrder> orders) {

			PreviousOrderDialog dialog = new PreviousOrderDialog(owner, customerName, orders);

			dialog.setVisible(true);

			return dialog.result;
		}
	}
}
