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
import cafe.gui.dialogs.DocumentOptionsDialog;
import cafe.gui.dialogs.OrderDetailsDialog;
import cafe.gui.dialogs.OrderRefundDialog;
import cafe.models.SavedOrder;

/**
 * Provides the graphical interface for reviewing previous orders, processing
 * refunds, and retrieving customer receipts.
 */
public class OrderHistoryPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a", Locale.US);

	private final OrderDAO orderDAO = new OrderDAO();

	private List<SavedOrder> orders = List.of();

	private boolean loadingOrders;

	private final JLabel previousValue = new JLabel("--");

	private final JLabel completedValue = new JLabel("--");

	private final JLabel cancelledValue = new JLabel("--");

	private final JLabel refundedValue = new JLabel("--");

	private final JTextField searchField = new JTextField(24);

	private final JComboBox<String> statusFilter = new JComboBox<>(
			new String[] { "All Previous", "Completed", "Cancelled", "Refunded", "All Refunds" });

	private final JButton refreshButton = GuiTheme.createSecondaryButton("Refresh");

	private final JButton detailsButton = GuiTheme.createSecondaryButton("View Details");

	private final JButton receiptButton = GuiTheme.createSecondaryButton("View Receipt");

	private final JButton refundButton = GuiTheme.createSecondaryButton("Refund Order", GuiTheme.REFUNDED_TEXT);

	private final JLabel orderCount = GuiTheme.createMutedLabel("Loading orders...");

	private final DefaultTableModel tableModel = (DefaultTableModel) GuiTable.createReadOnlyModel(
			new String[] { "ID", "Customer", "Order Date/Time", "Total", "Payment", "Status" }, Integer.class,
			String.class, LocalDateTime.class, BigDecimal.class, String.class, String.class);

	private final JTable orderTable = GuiTable.createTable(tableModel);

	/**
	 * Initializes the order history screen.
	 */
	public OrderHistoryPanel() {

		setLayout(new BorderLayout(0, GuiTheme.LARGE_SPACING));

		setBackground(GuiTheme.PALE_TEAL);

		setBorder(GuiTheme.createPadding(GuiTheme.LARGE_SPACING));

		JPanel header = new JPanel(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));

		header.setOpaque(false);

		header.add(
				GuiComponents.createPageHeading("Order History", "Review previous purchases, refunds, and receipts."),
				BorderLayout.NORTH);

		header.add(createStatisticsPanel(), BorderLayout.CENTER);

		add(header, BorderLayout.NORTH);

		add(createHistoryCard(), BorderLayout.CENTER);

		configureListeners();
	}

	/**
	 * Displays the totals for all previous orders.
	 */
	private JPanel createStatisticsPanel() {

		GridLayout layout = new GridLayout(1, 4, GuiTheme.MEDIUM_SPACING, GuiTheme.SMALL_SPACING);

		JPanel statistics = new JPanel(layout);

		statistics.setOpaque(false);

		statistics.add(GuiComponents.createCompactStatisticCard("Previous Orders", previousValue, Type.ORDER_HISTORY));

		statistics.add(GuiComponents.createCompactStatisticCard("Completed", completedValue, Type.RECEIPT));

		statistics.add(GuiComponents.createCompactStatisticCard("Cancelled", cancelledValue, Type.ACTIVE_ORDERS));

		statistics.add(GuiComponents.createCompactStatisticCard("Refunded", refundedValue, Type.SALES));

		completedValue.setForeground(GuiTheme.COMPLETED_TEXT);

		cancelledValue.setForeground(GuiTheme.CANCELLED_TEXT);

		refundedValue.setForeground(GuiTheme.REFUNDED_TEXT);

		// Arrange the four cards in two rows when horizontal space is limited.
		int singleRowWidth = statistics.getPreferredSize().width;

		statistics.addComponentListener(new ComponentAdapter() {

			@Override
			public void componentResized(ComponentEvent event) {

				int rows = statistics.getWidth() < singleRowWidth ? 2 : 1;

				if (layout.getRows() != rows) {

					layout.setRows(rows);
					statistics.revalidate();
					statistics.repaint();
				}
			}
		});

		return statistics;
	}

	/**
	 * Creates the previous orders table using the common card, filter, and table
	 * components.
	 */
	private JPanel createHistoryCard() {

		JPanel card = GuiComponents.createRoundedCard();

		card.setLayout(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));

		JPanel topSection = new JPanel(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));

		topSection.setOpaque(false);

		topSection.add(createHistoryHeader(), BorderLayout.NORTH);

		topSection.add(GuiFilterBar.createFilterBar(
				GuiFilterBar.createSearchControl("Search by Order ID or Customer", searchField,
						"Search by order ID or customer name"),
				GuiFilterBar.createDropdownControl("Status", statusFilter, 165),
				GuiFilterBar.createRefreshControl(refreshButton)), BorderLayout.CENTER);

		card.add(topSection, BorderLayout.NORTH);

		card.add(createOrderTable(), BorderLayout.CENTER);

		card.add(orderCount, BorderLayout.SOUTH);

		return card;
	}

	/**
	 * Creates the history heading and order action buttons.
	 */
	private JPanel createHistoryHeader() {

		JPanel header = new JPanel(new BorderLayout(GuiTheme.MEDIUM_SPACING, GuiTheme.SMALL_SPACING));

		header.setOpaque(false);

		JLabel title = GuiTheme.createHeading("Previous Orders");

		JPanel actions = new JPanel(new GridLayout(1, 3, GuiTheme.SMALL_SPACING, 0));

		actions.setOpaque(false);

		for (JButton button : List.of(detailsButton, receiptButton, refundButton)) {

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

		GuiTable.configureStatusColumn(orderTable, 5, Map.of("Completed", GuiTheme.COMPLETED_TEXT, "Cancelled",
				GuiTheme.CANCELLED_TEXT, "Refunded", GuiTheme.REFUNDED_TEXT));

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

		receiptButton.addActionListener(_ -> viewSelectedReceipt());

		refundButton.addActionListener(_ -> refundSelectedOrder());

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
	 * Retrieves previous orders using existing database methods without blocking
	 * the graphical interface. Newest orders appear first.
	 */
	public void refreshOrders() {

		if (loadingOrders) {

			return;
		}

		loadingOrders = true;

		setHistoryControlsEnabled(false);

		orderCount.setText("Loading orders...");

		SwingWorker<List<SavedOrder>, Void> worker = new SwingWorker<>() {

			@Override
			protected List<SavedOrder> doInBackground() throws Exception {

				return orderDAO
						.searchOrders(null, null).stream().filter(order -> !order.isActive()).sorted(Comparator
								.comparing(SavedOrder::orderDate).thenComparingInt(SavedOrder::orderId).reversed())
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

					setHistoryControlsEnabled(true);
				}
			}
		};

		worker.execute();
	}

	/**
	 * Enables or disables the available controls while retrieving orders.
	 */
	private void setHistoryControlsEnabled(boolean enabled) {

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

		long completed = orders.stream().filter(order -> "Completed".equals(order.status())).count();

		long cancelled = orders.stream().filter(order -> "Cancelled".equals(order.status())).count();

		long refunded = orders.stream().filter(order -> "Refunded".equals(order.status())).count();

		previousValue.setText(String.valueOf(orders.size()));

		completedValue.setText(String.valueOf(completed));

		cancelledValue.setText(String.valueOf(cancelled));

		refundedValue.setText(String.valueOf(refunded));
	}

	/**
	 * Filters previous orders by customer name, order ID, and final status.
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

			boolean matchesStatus = "All Previous".equals(status) || order.status().equals(status)
					|| ("All Refunds".equals(status)
							&& ("Cancelled".equals(order.status()) || "Refunded".equals(order.status())));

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

			orderCount.setText("No previous orders");

		} else if (count == 0) {

			orderCount.setText("No matching orders");

		} else {

			orderCount.setText("Showing " + count + " of " + orders.size() + " previous orders");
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
	 * Enables the appropriate actions for the selected previous order.
	 */
	private void updateOrderActions() {

		SavedOrder order = getSelectedOrder();
		boolean available = order != null && !loadingOrders;

		detailsButton.setEnabled(available);
		receiptButton.setEnabled(available);
		refundButton.setEnabled(available && "Completed".equals(order.status()));
	}

	/**
	 * Opens the shared order details dialog.
	 */
	private void viewSelectedOrder() {

		SavedOrder order = getSelectedOrder();

		if (order == null || loadingOrders) {
			return;
		}

		OrderDetailsDialog.showDialog(SwingUtilities.getWindowAncestor(this), order.orderId());

		refreshOrders();
	}

	/**
	 * Opens document options for the selected order.
	 */
	private void viewSelectedReceipt() {

		SavedOrder order = getSelectedOrder();

		if (order == null || loadingOrders) {

			return;
		}

		DocumentOptionsDialog.showReceipt(SwingUtilities.getWindowAncestor(this), order.orderId());
	}

	/**
	 * Opens the shared refund dialog for an eligible completed order.
	 */
	private void refundSelectedOrder() {

		SavedOrder order = getSelectedOrder();

		if (order == null || loadingOrders || !"Completed".equals(order.status())) {
			return;
		}

		OrderRefundDialog.showDialog(SwingUtilities.getWindowAncestor(this), order);

		refreshOrders();
	}

	/**
	 * Clears stale information when order retrieval fails.
	 */
	private void handleLoadError() {

		orders = List.of();

		tableModel.setRowCount(0);

		previousValue.setText("--");

		completedValue.setText("--");

		cancelledValue.setText("--");

		refundedValue.setText("--");

		orderCount.setText("Unable to load orders");

		JOptionPane.showMessageDialog(this,
				"Unable to retrieve previous orders. Please check the database connection and try again.",
				"Order History Error", JOptionPane.ERROR_MESSAGE);
	}
}
