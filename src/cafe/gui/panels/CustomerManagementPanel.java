package cafe.gui.panels;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import cafe.database.CustomerDAO;
import cafe.gui.GuiComponents;
import cafe.gui.GuiTheme;
import cafe.gui.components.GuiFilterBar;
import cafe.gui.components.GuiTable;
import cafe.gui.dialogs.CustomerDialog;
import cafe.models.Customer;

/**
 * Provides the graphical customer directory and customer registration, editing,
 * and status management controls.
 */
public class CustomerManagementPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	private final CustomerDAO customerDAO = new CustomerDAO();

	private List<Customer> customers = List.of();

	private boolean loadingCustomers;

	private boolean updatingCustomer;

	private final JTextField searchField = new JTextField(24);

	private final JComboBox<String> statusFilter = new JComboBox<>(
			new String[] { "All Customers", "Active", "Inactive" });

	private final JButton registerButton = GuiTheme.createPrimaryButton("+ Register Customer");

	private final JButton refreshButton = GuiTheme.createSecondaryButton("Refresh");

	private final JButton editButton = GuiTheme.createSecondaryButton("Edit Customer");

	private final JButton statusButton = GuiTheme.createSecondaryButton("Deactivate Customer");

	private final JLabel customerCount = GuiTheme.createMutedLabel("Loading customers...");

	private final DefaultTableModel tableModel = (DefaultTableModel) GuiTable.createReadOnlyModel(
			new String[] { "ID", "Customer Name", "Email", "Phone", "Status" }, Integer.class, String.class,
			String.class, String.class, String.class);

	private final JTable customerTable = GuiTable.createTable(tableModel);

	/**
	 * Initializes the customer management screen.
	 */
	public CustomerManagementPanel() {

		setLayout(new BorderLayout(0, GuiTheme.LARGE_SPACING));

		setBackground(GuiTheme.PALE_TEAL);

		setBorder(GuiTheme.createPadding(GuiTheme.LARGE_SPACING));

		add(createPageHeader(), BorderLayout.NORTH);

		add(createDirectoryCard(), BorderLayout.CENTER);

		configureListeners();

		updateCustomerActions();
	}

	/**
	 * Creates the page heading and registration button.
	 */
	private JPanel createPageHeader() {

		JPanel header = new JPanel(new BorderLayout(GuiTheme.MEDIUM_SPACING, 0));

		header.setOpaque(false);

		header.add(GuiComponents.createPageHeading("Customer Management",
				"Register customers and manage their information."), BorderLayout.CENTER);

		JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));

		actions.setOpaque(false);

		actions.add(registerButton);

		header.add(actions, BorderLayout.EAST);

		return header;
	}

	/**
	 * Creates the customer directory card.
	 */
	private JPanel createDirectoryCard() {

		JPanel card = GuiComponents.createRoundedCard();

		card.setLayout(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));

		JPanel topSection = new JPanel(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));

		topSection.setOpaque(false);

		topSection.add(createDirectoryHeader(), BorderLayout.NORTH);

		topSection.add(createFilterBar(), BorderLayout.CENTER);

		card.add(topSection, BorderLayout.NORTH);

		card.add(createCustomerTable(), BorderLayout.CENTER);

		card.add(createActionBar(), BorderLayout.SOUTH);

		return card;
	}

	/**
	 * Creates the directory heading and customer action buttons.
	 */
	private JPanel createDirectoryHeader() {

		JPanel header = new JPanel(new BorderLayout(GuiTheme.MEDIUM_SPACING, 0));

		header.setOpaque(false);

		header.add(GuiTheme.createHeading("Customer Directory"), BorderLayout.WEST);

		JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, GuiTheme.SMALL_SPACING, 0));

		actions.setOpaque(false);

		actions.add(editButton);

		actions.add(statusButton);

		header.add(actions, BorderLayout.EAST);

		return header;
	}

	/**
	 * Creates the customer search and status filters.
	 */
	private JPanel createFilterBar() {

		return GuiFilterBar.createFilterBar(
				GuiFilterBar.createSearchControl("Search by Name, Email, or Phone", searchField,
						"Search by customer name, email, or phone"),

				GuiFilterBar.createDropdownControl("Status", statusFilter, 150),

				GuiFilterBar.createRefreshControl(refreshButton));
	}

	/**
	 * Configures the customer table using shared table components.
	 */
	private JScrollPane createCustomerTable() {

		GuiTable.configureColumn(customerTable, 0, 60, 80, SwingConstants.CENTER);

		GuiTable.configureColumn(customerTable, 1, 200, SwingConstants.LEFT);

		GuiTable.configureColumn(customerTable, 2, 260, SwingConstants.LEFT);

		GuiTable.configureColumn(customerTable, 3, 150, SwingConstants.LEFT);

		GuiTable.configureColumn(customerTable, 4, 100, 130, SwingConstants.CENTER);

		GuiTable.configureStatusColumn(customerTable, 4,
				Map.of("Active", GuiTheme.COMPLETED_TEXT, "Inactive", GuiTheme.DANGER));

		return GuiTable.createScrollPane(customerTable);
	}

	/**
	 * Creates the directory footer.
	 */
	private JPanel createActionBar() {

		JPanel footer = new JPanel(new BorderLayout());

		footer.setOpaque(false);

		footer.add(customerCount, BorderLayout.WEST);

		return footer;
	}

	/**
	 * Connects customer management controls to their actions.
	 */
	private void configureListeners() {

		searchField.getDocument().addDocumentListener(new DocumentListener() {

			@Override
			public void insertUpdate(DocumentEvent event) {
				applyFilters();
			}

			@Override
			public void removeUpdate(DocumentEvent event) {
				applyFilters();
			}

			@Override
			public void changedUpdate(DocumentEvent event) {
				applyFilters();
			}
		});

		statusFilter.addActionListener(_ -> applyFilters());

		refreshButton.addActionListener(_ -> refreshCustomers());

		registerButton.addActionListener(_ -> openCustomerDialog(null));

		editButton.addActionListener(_ -> {

			Customer customer = getSelectedCustomer();

			if (customer != null) {
				openCustomerDialog(customer);
			}
		});

		statusButton.addActionListener(_ -> changeCustomerStatus());

		customerTable.getSelectionModel().addListSelectionListener(event -> {

			if (!event.getValueIsAdjusting()) {
				updateCustomerActions();
			}
		});

		addComponentListener(new ComponentAdapter() {

			@Override
			public void componentShown(ComponentEvent event) {
				refreshCustomers();
			}
		});
	}

	/**
	 * Opens the shared customer dialog and refreshes the directory after a
	 * successful registration or update.
	 */
	private void openCustomerDialog(Customer customer) {

		if (loadingCustomers || updatingCustomer) {
			return;
		}

		boolean saved = CustomerDialog.showDialog(SwingUtilities.getWindowAncestor(this), customer);

		if (saved) {

			refreshCustomers();

			JOptionPane.showMessageDialog(this,
					customer == null ? "Customer registered successfully." : "Customer updated successfully.",
					"Customer Management", JOptionPane.INFORMATION_MESSAGE);
		}
	}

	/**
	 * Activates or deactivates the selected customer after receiving confirmation.
	 */
	private void changeCustomerStatus() {

		if (loadingCustomers || updatingCustomer) {
			return;
		}

		Customer customer = getSelectedCustomer();

		if (customer == null) {
			return;
		}

		boolean activate = !customer.isActive();

		String action = activate ? "Activate" : "Deactivate";

		int confirmation = JOptionPane.showConfirmDialog(this,
				"Are you sure you want to " + action.toLowerCase(Locale.ROOT) + " " + customer.getFullName() + "?",
				action + " Customer", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);

		if (confirmation != JOptionPane.YES_OPTION) {
			return;
		}

		updatingCustomer = true;

		setDirectoryControlsEnabled(false);

		customerCount.setText("Updating customer status...");

		SwingWorker<Boolean, Void> worker = new SwingWorker<>() {

			@Override
			protected Boolean doInBackground() throws SQLException {

				return customerDAO.updateCustomer(customer.getCustomerId(), null, null, null, null, activate);
			}

			@Override
			protected void done() {

				boolean updated = false;

				try {

					updated = get();

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();

				} catch (ExecutionException exception) {

					// Database errors are handled below.
				}

				updatingCustomer = false;

				setDirectoryControlsEnabled(true);

				refreshCustomers();

				if (updated) {

					JOptionPane.showMessageDialog(CustomerManagementPanel.this,
							"Customer " + (activate ? "activated" : "deactivated") + " successfully.",
							"Customer Status Updated", JOptionPane.INFORMATION_MESSAGE);

				} else {

					JOptionPane.showMessageDialog(CustomerManagementPanel.this,
							"Unable to update the customer's status.", "Customer Management Error",
							JOptionPane.ERROR_MESSAGE);
				}
			}
		};

		worker.execute();
	}

	/**
	 * Retrieves customer records without blocking the interface.
	 */
	public void refreshCustomers() {

		if (loadingCustomers || updatingCustomer) {
			return;
		}

		loadingCustomers = true;

		setDirectoryControlsEnabled(false);

		customerCount.setText("Loading customers...");

		SwingWorker<List<Customer>, Void> worker = new SwingWorker<>() {

			@Override
			protected List<Customer> doInBackground() throws SQLException {

				return customerDAO.getAllCustomers();
			}

			@Override
			protected void done() {

				try {

					customers = get();

					applyFilters();

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();

					handleCustomerLoadError();

				} catch (ExecutionException exception) {

					handleCustomerLoadError();

				} finally {

					loadingCustomers = false;

					setDirectoryControlsEnabled(true);
				}
			}
		};

		worker.execute();
	}

	/**
	 * Enables or disables directory controls during database operations.
	 */
	private void setDirectoryControlsEnabled(boolean enabled) {

		refreshButton.setEnabled(enabled);
		registerButton.setEnabled(enabled);
		searchField.setEnabled(enabled);
		statusFilter.setEnabled(enabled);
		customerTable.setEnabled(enabled);

		updateCustomerActions();
	}

	/**
	 * Handles unsuccessful customer retrieval.
	 */
	private void handleCustomerLoadError() {

		customers = List.of();

		tableModel.setRowCount(0);

		customerCount.setText("Unable to load customers");

		JOptionPane.showMessageDialog(this,
				"Unable to retrieve customer records. " + "Please check the database connection " + "and try again.",
				"Customer Directory Error", JOptionPane.ERROR_MESSAGE);
	}

	/**
	 * Filters customer records by search text and active status.
	 */
	private void applyFilters() {

		Customer selectedCustomer = getSelectedCustomer();

		Integer selectedId = selectedCustomer == null ? null : selectedCustomer.getCustomerId();

		String search = searchField.getText().trim().toLowerCase(Locale.ROOT);

		String status = (String) statusFilter.getSelectedItem();

		tableModel.setRowCount(0);

		int selectedRow = -1;

		for (Customer customer : customers) {

			boolean matchesStatus = "All Customers".equals(status) || ("Active".equals(status) && customer.isActive())
					|| ("Inactive".equals(status) && !customer.isActive());

			boolean matchesSearch = search.isEmpty() || matchesSearch(customer.getFullName(), search)
					|| matchesSearch(customer.getEmail(), search) || matchesSearch(customer.getPhone(), search);

			if (!matchesStatus || !matchesSearch) {
				continue;
			}

			if (selectedId != null && customer.getCustomerId() == selectedId) {

				selectedRow = tableModel.getRowCount();
			}

			tableModel.addRow(new Object[] { customer.getCustomerId(), customer.getFullName(), customer.getEmail(),
					customer.getPhone(), customer.isActive() ? "Active" : "Inactive" });
		}

		int count = tableModel.getRowCount();

		if (customers.isEmpty()) {

			customerCount.setText("No registered customers");

		} else if (count == 0) {

			customerCount.setText("No matching customers");

		} else {

			customerCount.setText("Showing " + count + " of " + customers.size() + " customers");
		}

		if (selectedRow >= 0) {

			customerTable.setRowSelectionInterval(selectedRow, selectedRow);

		} else {

			customerTable.clearSelection();
		}

		updateCustomerActions();
	}

	/**
	 * Performs a case-insensitive search against a customer field.
	 */
	private boolean matchesSearch(String value, String search) {

		return value != null && value.toLowerCase(Locale.ROOT).contains(search);
	}

	/**
	 * Retrieves the customer represented by the selected table row.
	 */
	private Customer getSelectedCustomer() {

		int selectedRow = customerTable.getSelectedRow();

		if (selectedRow < 0) {
			return null;
		}

		int modelRow = customerTable.convertRowIndexToModel(selectedRow);

		if (modelRow >= tableModel.getRowCount()) {
			return null;
		}

		int customerId = (Integer) tableModel.getValueAt(modelRow, 0);

		for (Customer customer : customers) {

			if (customer.getCustomerId() == customerId) {
				return customer;
			}
		}

		return null;
	}

	/**
	 * Updates the available customer actions and status button styling.
	 */
	private void updateCustomerActions() {

		Customer customer = getSelectedCustomer();

		boolean hasSelection = customer != null && !loadingCustomers && !updatingCustomer;

		editButton.setEnabled(hasSelection);

		statusButton.setEnabled(hasSelection);

		boolean activate = customer != null && !customer.isActive();

		statusButton.setText(activate ? "Activate Customer" : "Deactivate Customer");

		statusButton.setBackground(GuiTheme.WHITE);

		statusButton.setForeground(
				!hasSelection ? GuiTheme.MUTED_TEXT : activate ? GuiTheme.COMPLETED_TEXT : GuiTheme.DANGER);

		statusButton.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(
						!hasSelection ? GuiTheme.BORDER_COLOR : activate ? GuiTheme.COMPLETED_TEXT : GuiTheme.DANGER),

				BorderFactory.createEmptyBorder(12, 20, 12, 20)));
	}
}
