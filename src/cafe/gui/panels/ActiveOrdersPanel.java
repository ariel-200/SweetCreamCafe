package cafe.gui.panels;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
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

import cafe.database.OrderDAO;
import cafe.gui.GuiComponents;
import cafe.gui.GuiIcons.Type;
import cafe.gui.GuiTheme;
import cafe.gui.components.GuiFilterBar;
import cafe.gui.components.GuiTable;
import cafe.gui.dialogs.OrderDetailsDialog;
import cafe.gui.dialogs.OrderRefundDialog;
import cafe.models.SavedOrder;

/**
 * Provides the graphical interface for reviewing active orders, updating order
 * statuses, and processing cancellations.
 */
public class ActiveOrdersPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a", Locale.US);

	private final OrderDAO orderDAO = new OrderDAO();

	private List<SavedOrder> orders = List.of();

	private boolean loadingOrders;

	private boolean updatingOrder;

	private final JLabel activeValue = new JLabel("--");

	private final JLabel pendingValue = new JLabel("--");

	private final JLabel preparingValue = new JLabel("--");

	private final JTextField searchField = new JTextField(24);

	private final JComboBox<String> statusFilter = new JComboBox<>(
			new String[] { "All Active", "Pending", "Preparing" });

	private final JButton refreshButton = GuiTheme.createSecondaryButton("Refresh");

	private final JButton detailsButton = GuiTheme.createSecondaryButton("View Details");

	private final JButton prepareButton = GuiTheme.createSecondaryButton("Start Preparing", GuiTheme.PREPARING_TEXT);

	private final JButton completeButton = GuiTheme.createSecondaryButton("Complete Order", GuiTheme.COMPLETED_TEXT);

	private final JButton cancelButton = GuiTheme.createSecondaryButton("Cancel Order", GuiTheme.DANGER);

	private final JLabel orderCount = GuiTheme.createMutedLabel("Loading orders...");

	private final DefaultTableModel tableModel = (DefaultTableModel) GuiTable.createReadOnlyModel(
			new String[] { "ID", "Customer", "Order Date/Time", "Total", "Payment", "Status" }, Integer.class,
			String.class, LocalDateTime.class, BigDecimal.class, String.class, String.class);

	private final JTable orderTable = GuiTable.createTable(tableModel);

	/**
	 * Initializes the active orders screen.
	 */
	public ActiveOrdersPanel() {

		setLayout(new BorderLayout(0, GuiTheme.LARGE_SPACING));

		setBackground(GuiTheme.PALE_TEAL);

		setBorder(GuiTheme.createPadding(GuiTheme.LARGE_SPACING));

		JPanel header = new JPanel(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));

		header.setOpaque(false);

		header.add(GuiComponents.createPageHeading("Active Orders", "Manage orders awaiting fulfillment."),
				BorderLayout.NORTH);

		header.add(createStatisticsPanel(), BorderLayout.CENTER);

		add(header, BorderLayout.NORTH);

		add(createQueueCard(), BorderLayout.CENTER);

		configureListeners();
	}

	/**
	 * Displays the current totals for all active orders.
	 */
	private JPanel createStatisticsPanel() {

		JPanel statistics = new JPanel(new GridLayout(1, 3, GuiTheme.MEDIUM_SPACING, 0));

		statistics.setOpaque(false);

		statistics.add(GuiComponents.createCompactStatisticCard("Active Orders", activeValue, Type.ACTIVE_ORDERS));

		statistics.add(GuiComponents.createCompactStatisticCard("Pending", pendingValue, Type.RECEIPT));

		statistics.add(GuiComponents.createCompactStatisticCard("Preparing", preparingValue, Type.ORDER_HISTORY));

		pendingValue.setForeground(GuiTheme.PENDING_TEXT);

		preparingValue.setForeground(GuiTheme.PREPARING_TEXT);

		return statistics;
	}

	/**
	 * Creates the active order queue using the common card, filter, and table
	 * components.
	 */
	private JPanel createQueueCard() {

		JPanel card = GuiComponents.createRoundedCard();

		card.setLayout(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));

		JPanel topSection = new JPanel(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));

		topSection.setOpaque(false);

		topSection.add(createQueueHeader(), BorderLayout.NORTH);

		topSection.add(GuiFilterBar.createFilterBar(
				GuiFilterBar.createSearchControl("Search by Order ID or Customer", searchField,
						"Search by order ID or customer name"),
				GuiFilterBar.createDropdownControl("Status", statusFilter, 150),
				GuiFilterBar.createRefreshControl(refreshButton)), BorderLayout.CENTER);

		card.add(topSection, BorderLayout.NORTH);

		card.add(createOrderTable(), BorderLayout.CENTER);

		card.add(orderCount, BorderLayout.SOUTH);

		return card;
	}

	/**
	 * Creates the queue heading and order action buttons.
	 */
	private JPanel createQueueHeader() {

		JPanel header = new JPanel(new BorderLayout(GuiTheme.MEDIUM_SPACING, GuiTheme.SMALL_SPACING));

		header.setOpaque(false);

		JLabel title = GuiTheme.createHeading("Order Queue");

		JPanel actions = new JPanel(new GridLayout(1, 4, GuiTheme.SMALL_SPACING, 0));

		actions.setOpaque(false);

		for (JButton button : List.of(detailsButton, prepareButton, completeButton, cancelButton)) {

			button.setEnabled(false);

			actions.add(button);
		}

		header.add(title, BorderLayout.WEST);

		header.add(actions, BorderLayout.EAST);

		// Keep action labels visible at both normal and reduced window widths.
		int buttonRowWidth = actions.getPreferredSize().width;

		header.addComponentListener(new ComponentAdapter() {

			private boolean stacked;

			@Override
			public void componentResized(ComponentEvent event) {

				int width = header.getWidth();

				if (width <= 0) {

					return;
				}

				boolean narrow = width < title.getPreferredSize().width + buttonRowWidth + GuiTheme.MEDIUM_SPACING;

				int rows = width < buttonRowWidth ? 2 : 1;

				GridLayout layout = (GridLayout) actions.getLayout();

				if (layout.getRows() != rows || stacked != narrow) {

					layout.setRows(rows);

					stacked = narrow;

					header.removeAll();

					header.add(title, narrow ? BorderLayout.NORTH : BorderLayout.WEST);

					header.add(actions, narrow ? BorderLayout.SOUTH : BorderLayout.EAST);

					header.revalidate();

					header.repaint();
				}
			}
		});

		return header;
	}

	/**
	 * Configures the order table with shared formatting and status colors.
	 */
	private JScrollPane createOrderTable() {

		GuiTable.configureColumn(orderTable, 0, 50, 70, SwingConstants.CENTER);

		GuiTable.configureColumn(orderTable, 1, 160, SwingConstants.LEFT);

		GuiTable.configureColumn(orderTable, 2, 205, SwingConstants.LEFT);

		GuiTable.configureColumn(orderTable, 3, 85, SwingConstants.RIGHT);

		GuiTable.configureColumn(orderTable, 4, 85, SwingConstants.CENTER);

		GuiTable.configureColumn(orderTable, 5, 105, SwingConstants.CENTER);

		GuiTable.configureFormattedColumn(orderTable, 2, SwingConstants.LEFT,
				value -> ((LocalDateTime) value).format(DATE_FORMAT));

		GuiTable.configureFormattedColumn(orderTable, 3, SwingConstants.RIGHT,
				value -> String.format(Locale.US, "$%,.2f", value));

		GuiTable.configureStatusColumn(orderTable, 5,
				Map.of("Pending", GuiTheme.PENDING_TEXT, "Preparing", GuiTheme.PREPARING_TEXT));

		return GuiTable.createScrollPane(orderTable);
	}

	/**
	 * Connects the search, status filter, refresh, and action controls.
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

		refreshButton.addActionListener(_ -> refreshOrders());

		detailsButton.addActionListener(_ -> viewSelectedOrder());

		prepareButton.addActionListener(_ -> advanceSelectedOrder("Pending"));

		completeButton.addActionListener(_ -> advanceSelectedOrder("Preparing"));

		cancelButton.addActionListener(_ -> cancelSelectedOrder());

		orderTable.getSelectionModel().addListSelectionListener(event -> {

			if (!event.getValueIsAdjusting()) {
				updateOrderActions();
			}
		});

		addComponentListener(new ComponentAdapter() {

			@Override
			public void componentShown(ComponentEvent event) {
				refreshOrders();
			}
		});
	}

	/**
	 * Retrieves active orders using existing database methods without blocking the
	 * graphical interface. Oldest orders appear first in the queue.
	 */
	public void refreshOrders() {

		if (loadingOrders || updatingOrder) {

			return;
		}

		loadingOrders = true;

		setQueueControlsEnabled(false);

		orderCount.setText("Loading orders...");

		SwingWorker<List<SavedOrder>, Void> worker = new SwingWorker<>() {

			@Override
			protected List<SavedOrder> doInBackground() throws Exception {

				return orderDAO.searchOrders(null, null).stream().filter(SavedOrder::isActive)
						.sorted(Comparator.comparing(SavedOrder::orderDate).thenComparingInt(SavedOrder::orderId))
						.toList();
			}

			@Override
			protected void done() {

				try {

					orders = get();

					updateStatistics();

					applyFilters();

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();

					handleLoadError();

				} catch (ExecutionException exception) {

					handleLoadError();

				} finally {

					loadingOrders = false;

					setQueueControlsEnabled(true);
				}
			}
		};

		worker.execute();
	}

	/**
	 * Enables or disables the available controls during database operations.
	 */
	private void setQueueControlsEnabled(boolean enabled) {

		searchField.setEnabled(enabled);

		statusFilter.setEnabled(enabled);

		refreshButton.setEnabled(enabled);

		orderTable.setEnabled(enabled);

		updateOrderActions();
	}

	/**
	 * Updates the summary cards independently of the selected filters.
	 */
	private void updateStatistics() {

		long pending = orders.stream().filter(order -> "Pending".equals(order.status())).count();

		long preparing = orders.stream().filter(order -> "Preparing".equals(order.status())).count();

		activeValue.setText(String.valueOf(orders.size()));

		pendingValue.setText(String.valueOf(pending));

		preparingValue.setText(String.valueOf(preparing));
	}

	/**
	 * Filters the order queue by customer name, order ID, and active status.
	 */
	private void applyFilters() {

		Integer selectedId = null;

		int row = orderTable.getSelectedRow();

		if (row >= 0 && row < orderTable.getRowCount()) {

			selectedId = (Integer) tableModel.getValueAt(orderTable.convertRowIndexToModel(row), 0);
		}

		String search = searchField.getText().trim().toLowerCase(Locale.ROOT);

		String status = (String) statusFilter.getSelectedItem();

		tableModel.setRowCount(0);

		int selectedRow = -1;

		for (SavedOrder order : orders) {

			boolean matchesStatus = "All Active".equals(status) || order.status().equals(status);

			boolean matchesSearch = search.isEmpty() || String.valueOf(order.orderId()).contains(search)
					|| order.customerName().toLowerCase(Locale.ROOT).contains(search);

			if (!matchesStatus || !matchesSearch) {

				continue;
			}

			if (selectedId != null && order.orderId() == selectedId) {

				selectedRow = tableModel.getRowCount();
			}

			tableModel.addRow(new Object[] { order.orderId(), order.customerName(), order.orderDate(),
					order.totalAmount(), order.paymentMethod(), order.status() });
		}

		int count = tableModel.getRowCount();

		if (orders.isEmpty()) {

			orderCount.setText("No active orders");

		} else if (count == 0) {

			orderCount.setText("No matching orders");

		} else {

			orderCount.setText("Showing " + count + " of " + orders.size() + " active orders");
		}

		if (selectedRow >= 0) {

			orderTable.setRowSelectionInterval(selectedRow, selectedRow);
		}

		updateOrderActions();
	}

	/**
	 * Retrieves the order represented by the selected table row.
	 */
	private SavedOrder getSelectedOrder() {

		int row = orderTable.getSelectedRow();

		if (row < 0) {
			return null;
		}

		int modelRow = orderTable.convertRowIndexToModel(row);

		if (modelRow >= tableModel.getRowCount()) {
			return null;
		}

		int orderId = (Integer) tableModel.getValueAt(modelRow, 0);

		return orders.stream().filter(order -> order.orderId() == orderId).findFirst().orElse(null);
	}

	/**
	 * Enables only the actions permitted for the selected order's status.
	 */
	private void updateOrderActions() {

		SavedOrder order = getSelectedOrder();

		boolean available = order != null && order.isActive() && !loadingOrders && !updatingOrder;

		detailsButton.setEnabled(available);
		cancelButton.setEnabled(available);
		prepareButton.setEnabled(available && "Pending".equals(order.status()));
		completeButton.setEnabled(available && "Preparing".equals(order.status()));
	}

	/**
	 * Opens the shared order details dialog.
	 */
	private void viewSelectedOrder() {

		SavedOrder order = getSelectedOrder();

		if (order == null || loadingOrders || updatingOrder) {
			return;
		}

		OrderDetailsDialog.showDialog(SwingUtilities.getWindowAncestor(this), order.orderId());
		refreshOrders();
	}

	/**
	 * Opens the shared cancellation and refund dialog.
	 */
	private void cancelSelectedOrder() {

		SavedOrder order = getSelectedOrder();

		if (order == null || !order.isActive() || loadingOrders || updatingOrder) {
			return;
		}

		OrderRefundDialog.showDialog(SwingUtilities.getWindowAncestor(this), order);
		refreshOrders();
	}

	/**
	 * Confirms and advances the selected order using the existing DAO.
	 */
	private void advanceSelectedOrder(String expectedStatus) {

		SavedOrder order = getSelectedOrder();

		if (order == null || loadingOrders || updatingOrder || !expectedStatus.equals(order.status())) {
			return;
		}

		String nextStatus = order.getNextStatus();

		int confirmation = JOptionPane
				.showConfirmDialog(this,
						"Change the status of order #" + order.orderId() + " from " + order.status() + " to "
								+ nextStatus + "?",
						"Update Order Status", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);

		if (confirmation != JOptionPane.YES_OPTION) {
			return;
		}

		updatingOrder = true;
		setQueueControlsEnabled(false);
		orderCount.setText("Updating order status...");

		SwingWorker<Boolean, Void> worker = new SwingWorker<>() {

			@Override
			protected Boolean doInBackground() throws Exception {

				return orderDAO.updateOrderStatus(order);
			}

			@Override
			protected void done() {

				boolean updated = false;

				try {

					updated = get();

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();

				} catch (ExecutionException exception) {

					// The error message below covers unsuccessful updates.
				}

				updatingOrder = false;
				refreshOrders();

				if (updated) {

					JOptionPane.showMessageDialog(ActiveOrdersPanel.this,
							"Order #" + order.orderId() + " updated to " + nextStatus + ".", "Order Status Updated",
							JOptionPane.INFORMATION_MESSAGE);

				} else {

					JOptionPane.showMessageDialog(ActiveOrdersPanel.this,
							"Unable to update the order status. Please review the refreshed order list.",
							"Order Update Error", JOptionPane.ERROR_MESSAGE);
				}
			}
		};

		worker.execute();
	}

	/**
	 * Clears stale information when order retrieval fails.
	 */
	private void handleLoadError() {

		orders = List.of();

		tableModel.setRowCount(0);

		activeValue.setText("--");

		pendingValue.setText("--");

		preparingValue.setText("--");

		orderCount.setText("Unable to load orders");

		JOptionPane.showMessageDialog(this,
				"Unable to retrieve active orders. Please check the database connection and try again.",
				"Active Orders Error", JOptionPane.ERROR_MESSAGE);
	}
}
