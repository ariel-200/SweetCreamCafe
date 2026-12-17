package cafe.gui.panels;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;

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

import cafe.database.MenuItemDAO;
import cafe.gui.GuiComponents;
import cafe.gui.GuiTheme;
import cafe.gui.components.GuiFilterBar;
import cafe.gui.components.GuiTable;
import cafe.gui.dialogs.MenuItemDialog;
import cafe.logging.ApplicationLogger;
import cafe.models.MenuItem;

/**
 * Provides the graphical interface for managing menu items, pricing,
 * availability, and active status.
 */
public class MenuManagementPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	private final MenuItemDAO menuItemDAO = new MenuItemDAO();

	private List<MenuItem> products = List.of();

	private boolean busy;

	private final JTextField searchField = new JTextField();

	private final JComboBox<String> categoryFilter = new JComboBox<>(
			new String[] { "All Categories", "Coffee", "Tea", "Refreshers", "Bakery", "Holiday" });

	private final JComboBox<String> availabilityFilter = new JComboBox<>(
			new String[] { "All", "Available", "Unavailable" });

	private final JComboBox<String> statusFilter = new JComboBox<>(new String[] { "All", "Active", "Inactive" });

	private final JButton addButton = GuiTheme.createPrimaryButton("+ Add Product");
	private final JButton editButton = GuiTheme.createSecondaryButton("Edit Product");

	private final JButton availabilityButton = GuiTheme.createSecondaryButton("Mark Unavailable");

	private final JButton statusButton = GuiTheme.createSecondaryButton("Deactivate Product");

	private final JButton refreshButton = GuiTheme.createSecondaryButton("Refresh");

	private final JLabel productCount = GuiTheme.createMutedLabel("Loading menu items...");

	private final DefaultTableModel tableModel = (DefaultTableModel) GuiTable.createReadOnlyModel(
			new String[] { "ID", "Product", "Description", "Category", "Base Price", "Availability", "Status" },
			Integer.class, String.class, String.class, String.class, BigDecimal.class, String.class, String.class);

	private final JTable productTable = GuiTable.createTable(tableModel);

	public MenuManagementPanel() {

		setLayout(new BorderLayout(0, GuiTheme.LARGE_SPACING));
		setBackground(GuiTheme.PALE_TEAL);
		setBorder(GuiTheme.createPadding(GuiTheme.LARGE_SPACING));

		add(createPageHeader(), BorderLayout.NORTH);
		add(createMenuCard(), BorderLayout.CENTER);

		configureListeners();
		updateActions();
	}

	private JPanel createPageHeader() {

		JPanel header = new JPanel(new BorderLayout(GuiTheme.MEDIUM_SPACING, 0));

		header.setOpaque(false);

		header.add(GuiComponents.createPageHeading("Menu Management", "Manage products, pricing, and availability."),
				BorderLayout.CENTER);

		JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));

		actions.setOpaque(false);
		actions.add(addButton);

		header.add(actions, BorderLayout.EAST);

		return header;
	}

	/**
	 * Creates the menu directory with product actions, filters, and table.
	 */
	private JPanel createMenuCard() {

		JPanel card = GuiComponents.createRoundedCard();

		card.setLayout(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));

		JPanel topSection = new JPanel(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));

		topSection.setOpaque(false);

		JPanel heading = new JPanel(new BorderLayout(GuiTheme.SMALL_SPACING, 0));

		heading.setOpaque(false);

		heading.add(GuiTheme.createHeading("Menu Products"), BorderLayout.WEST);

		JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, GuiTheme.SMALL_SPACING, 0));

		actions.setOpaque(false);
		actions.add(editButton);
		actions.add(availabilityButton);
		actions.add(statusButton);

		heading.add(actions, BorderLayout.EAST);

		JPanel filters = GuiFilterBar.createFilterBar(

				GuiFilterBar.createSearchControl("Search by Product Name or ID", searchField,
						"Search by product name or ID"),

				GuiFilterBar.createDropdownControl("Category", categoryFilter, 145),

				GuiFilterBar.createDropdownControl("Availability", availabilityFilter, 125),

				GuiFilterBar.createDropdownControl("Status", statusFilter, 105),

				GuiFilterBar.createRefreshControl(refreshButton));

		topSection.add(heading, BorderLayout.NORTH);
		topSection.add(filters, BorderLayout.CENTER);

		card.add(topSection, BorderLayout.NORTH);
		card.add(createProductTable(), BorderLayout.CENTER);
		card.add(productCount, BorderLayout.SOUTH);

		return card;
	}

	private JScrollPane createProductTable() {

		GuiTable.configureColumn(productTable, 0, 55, 75, SwingConstants.CENTER);
		GuiTable.configureColumn(productTable, 1, 200, SwingConstants.LEFT);
		GuiTable.configureColumn(productTable, 2, 280, SwingConstants.LEFT);
		GuiTable.configureColumn(productTable, 3, 105, SwingConstants.LEFT);
		GuiTable.configureColumn(productTable, 4, 95, SwingConstants.RIGHT);
		GuiTable.configureColumn(productTable, 5, 120, SwingConstants.CENTER);
		GuiTable.configureColumn(productTable, 6, 90, SwingConstants.CENTER);

		GuiTable.configureFormattedColumn(productTable, 4, SwingConstants.RIGHT,
				value -> String.format(Locale.US, "$%.2f", (BigDecimal) value));

		GuiTable.configureStatusColumn(productTable, 5,
				Map.of("Available", GuiTheme.COMPLETED_TEXT, "Unavailable", GuiTheme.PENDING_TEXT));

		GuiTable.configureStatusColumn(productTable, 6,
				Map.of("Active", GuiTheme.COMPLETED_TEXT, "Inactive", GuiTheme.DANGER));

		return GuiTable.createScrollPane(productTable);
	}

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

		categoryFilter.addActionListener(_ -> applyFilters());
		availabilityFilter.addActionListener(_ -> applyFilters());
		statusFilter.addActionListener(_ -> applyFilters());

		refreshButton.addActionListener(_ -> refreshMenuItems());
		addButton.addActionListener(_ -> openProductDialog(null));

		editButton.addActionListener(_ -> {

			MenuItem item = getSelectedProduct();

			if (item != null) {
				openProductDialog(item);
			}
		});

		availabilityButton.addActionListener(_ -> changeProductFlag(true));
		statusButton.addActionListener(_ -> changeProductFlag(false));

		productTable.getSelectionModel().addListSelectionListener(event -> {

			if (!event.getValueIsAdjusting()) {
				updateActions();
			}
		});

		addComponentListener(new ComponentAdapter() {

			@Override
			public void componentShown(ComponentEvent event) {
				refreshMenuItems();
			}
		});
	}

	/**
	 * Retrieves the menu from the database in the background.
	 */
	public void refreshMenuItems() {

		if (busy) {
			return;
		}

		setBusy(true);
		productCount.setText("Loading menu items...");

		SwingWorker<List<MenuItem>, Void> worker = new SwingWorker<>() {

			@Override
			protected List<MenuItem> doInBackground() throws SQLException {

				return menuItemDAO.getAllMenuItems();
			}

			@Override
			protected void done() {

				try {

					products = get();
					applyFilters();

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();
					handleLoadError();

				} catch (ExecutionException exception) {

					ApplicationLogger.severe("Unable to retrieve menu items: " + exception.getCause());

					handleLoadError();

				} finally {

					setBusy(false);
				}
			}
		};

		worker.execute();
	}

	private void handleLoadError() {

		products = List.of();

		tableModel.setRowCount(0);
		productCount.setText("Unable to load menu items");

		JOptionPane.showMessageDialog(this,
				"Unable to retrieve menu items. " + "Please check the database connection and try again.",
				"Menu Management Error", JOptionPane.ERROR_MESSAGE);
	}

	/**
	 * Applies all active search and filter selections to the loaded products.
	 */
	private void applyFilters() {

		MenuItem selected = getSelectedProduct();

		int selectedId = selected == null ? -1 : selected.getMenuItemId();

		String search = searchField.getText().trim().toLowerCase(Locale.ROOT);
		String category = (String) categoryFilter.getSelectedItem();
		String availability = (String) availabilityFilter.getSelectedItem();
		String status = (String) statusFilter.getSelectedItem();

		tableModel.setRowCount(0);

		int selectedRow = -1;

		for (MenuItem item : products) {

			boolean matchesSearch = search.isEmpty() || item.getName().toLowerCase(Locale.ROOT).contains(search)
					|| String.valueOf(item.getMenuItemId()).equals(search);

			boolean matchesCategory = "All Categories".equals(category) || item.getCategory().equals(category);

			boolean matchesAvailability = "All".equals(availability)
					|| ("Available".equals(availability) && item.isAvailable())
					|| ("Unavailable".equals(availability) && !item.isAvailable());

			boolean matchesStatus = "All".equals(status) || ("Active".equals(status) && item.isActive())
					|| ("Inactive".equals(status) && !item.isActive());

			if (!matchesSearch || !matchesCategory || !matchesAvailability || !matchesStatus) {

				continue;
			}

			if (item.getMenuItemId() == selectedId) {

				selectedRow = tableModel.getRowCount();
			}

			tableModel.addRow(new Object[] { item.getMenuItemId(), item.getName(), item.getDescription(),
					item.getCategory(), item.getBasePrice(), item.isAvailable() ? "Available" : "Unavailable",
					item.isActive() ? "Active" : "Inactive" });
		}

		productCount.setText("Showing " + tableModel.getRowCount() + " of " + products.size() + " menu items");

		if (selectedRow >= 0) {

			productTable.setRowSelectionInterval(selectedRow, selectedRow);

		} else {

			productTable.clearSelection();
		}

		updateActions();
	}

	/**
	 * Retrieves the product represented by the selected table row.
	 */
	private MenuItem getSelectedProduct() {

		int selectedRow = productTable.getSelectedRow();

		if (selectedRow < 0) {
			return null;
		}

		int modelRow = productTable.convertRowIndexToModel(selectedRow);

		if (modelRow >= tableModel.getRowCount()) {
			return null;
		}

		int id = (Integer) tableModel.getValueAt(modelRow, 0);

		for (MenuItem item : products) {

			if (item.getMenuItemId() == id) {
				return item;
			}
		}

		return null;
	}

	private void openProductDialog(MenuItem item) {

		if (busy) {
			return;
		}

		if (MenuItemDialog.showDialog(SwingUtilities.getWindowAncestor(this), item)) {

			refreshMenuItems();

			JOptionPane.showMessageDialog(this,
					item == null ? "Product added successfully." : "Product updated successfully.", "Menu Management",
					JOptionPane.INFORMATION_MESSAGE);
		}
	}

	/**
	 * Changes temporary availability or active status without deleting records.
	 */
	private void changeProductFlag(boolean availability) {

		MenuItem item = getSelectedProduct();

		if (busy || item == null) {
			return;
		}

		boolean newValue = availability ? !item.isAvailable() : !item.isActive();

		String action = availability ? (newValue ? "Mark Available" : "Mark Unavailable")
				: (newValue ? "Activate" : "Deactivate");

		int confirmation = JOptionPane.showConfirmDialog(this, action + ": " + item.getName() + "?",
				"Confirm Product Update", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);

		if (confirmation != JOptionPane.YES_OPTION) {
			return;
		}

		setBusy(true);
		productCount.setText("Updating menu item...");

		SwingWorker<Boolean, Void> worker = new SwingWorker<>() {

			@Override
			protected Boolean doInBackground() throws SQLException {

				return menuItemDAO.updateMenuItem(item.getMenuItemId(), null, null, null, null,
						availability ? newValue : null, availability ? null : newValue);
			}

			@Override
			protected void done() {

				boolean updated = false;

				try {

					updated = get();

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();

				} catch (ExecutionException exception) {

					ApplicationLogger.severe("Unable to update menu item status: " + exception.getCause());
				}

				setBusy(false);
				refreshMenuItems();

				JOptionPane.showMessageDialog(MenuManagementPanel.this,
						updated ? "Product updated successfully." : "Unable to update product.", "Menu Management",
						updated ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.ERROR_MESSAGE);
			}
		};

		worker.execute();
	}

	private void setBusy(boolean busy) {

		this.busy = busy;

		addButton.setEnabled(!busy);
		refreshButton.setEnabled(!busy);
		searchField.setEnabled(!busy);
		categoryFilter.setEnabled(!busy);
		availabilityFilter.setEnabled(!busy);
		statusFilter.setEnabled(!busy);
		productTable.setEnabled(!busy);

		updateActions();
	}

	/**
	 * Enables selection-specific actions and reflects the current product state.
	 */
	private void updateActions() {

		MenuItem item = getSelectedProduct();

		boolean hasSelection = item != null && !busy;

		editButton.setEnabled(hasSelection);
		availabilityButton.setEnabled(hasSelection);
		statusButton.setEnabled(hasSelection);

		boolean makeAvailable = item != null && !item.isAvailable();
		boolean activate = item != null && !item.isActive();

		availabilityButton.setText(makeAvailable ? "Mark Available" : "Mark Unavailable");

		statusButton.setText(activate ? "Activate Product" : "Deactivate Product");

		availabilityButton.setForeground(
				!hasSelection ? GuiTheme.MUTED_TEXT : makeAvailable ? GuiTheme.COMPLETED_TEXT : GuiTheme.PENDING_TEXT);

		statusButton.setForeground(
				!hasSelection ? GuiTheme.MUTED_TEXT : activate ? GuiTheme.COMPLETED_TEXT : GuiTheme.DANGER);
	}
}
