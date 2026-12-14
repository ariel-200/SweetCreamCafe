package cafe.gui.panels;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.SwingWorker;

import cafe.database.MenuItemDAO;
import cafe.gui.GuiComponents;
import cafe.gui.GuiIcons.Type;
import cafe.gui.GuiTheme;
import cafe.services.ReportService;
import cafe.services.ReportService.OrderStatusSummary;
import cafe.services.ReportService.SalesSummary;

/**
 * Provides the graphical application dashboard. Displays current business
 * statistics and quick access to the main application features.
 */
public class DashboardPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	private static final DateTimeFormatter REFRESH_FORMAT = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a");

	// Responsive layout width thresholds.
	private static final int WIDE_LAYOUT_WIDTH = 1000;

	private static final int MEDIUM_LAYOUT_WIDTH = 700;

	private static final int SECTION_SPACING = 16;

	// Shared database and reporting functionality.
	private final ReportService reportService = new ReportService();

	private final MenuItemDAO menuItemDAO = new MenuItemDAO();

	// Connects dashboard actions to application navigation.
	private final Consumer<String> navigationHandler;

	// Dashboard statistics.
	private final JLabel salesValue = new JLabel("--");

	private final JLabel activeOrdersValue = new JLabel("--");

	private final JLabel dailyOrdersValue = new JLabel("--");

	private final JLabel menuProductsValue = new JLabel("--");

	// Responsive card layouts.
	private final GridLayout statisticsLayout = new GridLayout(0, 4, SECTION_SPACING, SECTION_SPACING);

	private final GridLayout actionsLayout = new GridLayout(0, 3, SECTION_SPACING, SECTION_SPACING);

	private final JPanel statisticsPanel = new JPanel(statisticsLayout);

	private final JPanel actionsPanel = new JPanel(actionsLayout);

	// Refresh controls and status information.
	private final JButton refreshButton = GuiTheme.createSecondaryButton("Refresh");

	private final JLabel refreshStatus = GuiTheme.createMutedLabel("Dashboard not yet refreshed.");

	private boolean refreshing;

	/**
	 * Stores the database statistics retrieved for the dashboard.
	 */
	private record DashboardStatistics(BigDecimal netSales, int activeOrders, int dailyOrders, int menuProducts) {
	}

	/**
	 * Creates the dashboard and its navigation controls.
	 */
	public DashboardPanel(Consumer<String> navigationHandler) {

		this.navigationHandler = navigationHandler;

		initializeLayout();
	}

	/**
	 * Builds the dashboard layout.
	 */
	private void initializeLayout() {

		setLayout(new BorderLayout());

		setBackground(GuiTheme.PALE_TEAL);

		DashboardContent content = new DashboardContent();

		content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

		content.setBackground(GuiTheme.PALE_TEAL);

		content.setBorder(GuiTheme.createPadding(GuiTheme.LARGE_SPACING));

		JPanel header = createDashboardHeader();

		JPanel statistics = createStatisticsPanel();

		JPanel quickActions = createQuickActionsPanel();

		header.setAlignmentX(LEFT_ALIGNMENT);

		statistics.setAlignmentX(LEFT_ALIGNMENT);

		quickActions.setAlignmentX(LEFT_ALIGNMENT);

		content.add(header);

		content.add(Box.createVerticalStrut(SECTION_SPACING));

		content.add(statistics);

		content.add(Box.createVerticalStrut(SECTION_SPACING));

		content.add(quickActions);

		content.add(Box.createVerticalStrut(SECTION_SPACING));

		refreshStatus.setAlignmentX(LEFT_ALIGNMENT);

		content.add(refreshStatus);

		content.add(Box.createVerticalGlue());

		// Keep scrolling available for smaller windows.
		JScrollPane scrollPane = new JScrollPane(content);

		scrollPane.setBorder(null);

		// Maintain a seamless workspace background.
		scrollPane.setBackground(GuiTheme.PALE_TEAL);

		scrollPane.getViewport().setBackground(GuiTheme.PALE_TEAL);

		scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

		scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

		scrollPane.getVerticalScrollBar().setUnitIncrement(16);

		// Rearrange the dashboard cards when the window is resized.
		scrollPane.getViewport().addComponentListener(new ComponentAdapter() {

			@Override
			public void componentResized(ComponentEvent event) {

				updateResponsiveLayout(scrollPane.getViewport().getWidth());
			}
		});

		add(scrollPane, BorderLayout.CENTER);
	}

	/**
	 * Creates the dashboard heading, development notice, and refresh control.
	 */
	private JPanel createDashboardHeader() {

		JPanel header = new JPanel(new BorderLayout(GuiTheme.MEDIUM_SPACING, 0));

		header.setOpaque(false);

		JPanel heading = GuiComponents.createPageHeading("Dashboard", "Welcome to Sweet Cream Café!");

		// Temporary notice during graphical development.
		JLabel developmentNotice = GuiTheme.createMutedLabel("<html>Graphical features are under development. "
				+ "Please use the console interface for other operations.</html>");

		developmentNotice.setAlignmentX(LEFT_ALIGNMENT);

		heading.add(Box.createVerticalStrut(GuiTheme.SMALL_SPACING));

		heading.add(developmentNotice);

		header.add(heading, BorderLayout.CENTER);

		GuiComponents.addButtonIcon(refreshButton, Type.REFRESH);

		refreshButton.addActionListener(_ -> refreshStatistics());

		JPanel controls = new JPanel(new BorderLayout());

		controls.setOpaque(false);

		controls.add(refreshButton, BorderLayout.NORTH);

		header.add(controls, BorderLayout.EAST);

		return header;
	}

	/**
	 * Creates the four business statistics cards.
	 */
	private JPanel createStatisticsPanel() {

		statisticsPanel.setOpaque(false);

		statisticsPanel.add(GuiComponents.createStatisticCard("Today's Net Sales", salesValue, "Payments after refunds",
				Type.SALES));

		statisticsPanel.add(GuiComponents.createStatisticCard("Active Orders", activeOrdersValue,
				"Pending and preparing", Type.ACTIVE_ORDERS));

		statisticsPanel.add(GuiComponents.createStatisticCard("Today's Orders", dailyOrdersValue, "Orders placed today",
				Type.RECEIPT));

		statisticsPanel.add(GuiComponents.createStatisticCard("Menu Products", menuProductsValue,
				"Active menu products", Type.MENU));

		return statisticsPanel;
	}

	/**
	 * Creates the quick-action section for application navigation.
	 */
	private JPanel createQuickActionsPanel() {

		JPanel section = new JPanel(new BorderLayout(0, SECTION_SPACING));

		section.setOpaque(false);

		section.add(GuiTheme.createHeading("Quick Actions"), BorderLayout.NORTH);

		actionsPanel.setOpaque(false);

		actionsPanel.add(createAction("Menu Management", "Manage products and pricing.", Type.MENU, "menu"));

		actionsPanel
				.add(createAction("Customer Management", "Manage customer information.", Type.CUSTOMERS, "customers"));

		actionsPanel
				.add(createAction("Create New Order", "Build and process orders.", Type.CREATE_ORDER, "createOrder"));

		actionsPanel
				.add(createAction("Active Orders", "Manage order fulfillment.", Type.ACTIVE_ORDERS, "activeOrders"));

		actionsPanel.add(
				createAction("Order History", "Review purchases and receipts.", Type.ORDER_HISTORY, "orderHistory"));

		actionsPanel.add(createAction("Reports", "Review business performance.", Type.REPORTS, "reports"));

		section.add(actionsPanel, BorderLayout.CENTER);

		return section;
	}

	/**
	 * Creates a quick-action card connected to a named screen.
	 */
	private JButton createAction(String title, String description, Type iconType, String screenName) {

		return GuiComponents.createActionCard(title, description, iconType, () -> navigationHandler.accept(screenName));
	}

	/**
	 * Adjusts the number of dashboard columns according to the available content
	 * width.
	 */
	private void updateResponsiveLayout(int width) {

		if (width <= 0) {
			return;
		}

		int statisticColumns;

		int actionColumns;

		if (width >= WIDE_LAYOUT_WIDTH) {

			statisticColumns = 4;
			actionColumns = 3;

		} else if (width >= MEDIUM_LAYOUT_WIDTH) {

			statisticColumns = 2;
			actionColumns = 2;

		} else {

			statisticColumns = 2;
			actionColumns = 1;
		}

		// Only update layouts when the column count changes.
		if (statisticsLayout.getColumns() != statisticColumns || actionsLayout.getColumns() != actionColumns) {

			statisticsLayout.setColumns(statisticColumns);

			actionsLayout.setColumns(actionColumns);

			statisticsPanel.revalidate();

			actionsPanel.revalidate();

			revalidate();

			repaint();
		}
	}

	/**
	 * Retrieves current database statistics on a background thread. Prevents
	 * database operations from blocking the graphical interface.
	 */
	public void refreshStatistics() {

		// Prevent overlapping database refresh operations.
		if (refreshing) {
			return;
		}

		refreshing = true;

		refreshButton.setEnabled(false);

		refreshButton.setText("Refreshing...");

		refreshStatus.setForeground(GuiTheme.MUTED_TEXT);

		refreshStatus.setText("Retrieving dashboard information...");

		SwingWorker<DashboardStatistics, Void> worker = new SwingWorker<>() {

			@Override
			protected DashboardStatistics doInBackground() throws Exception {

				LocalDate today = LocalDate.now();

				// Retrieve today's sales and order information.
				SalesSummary sales = reportService.generateSalesSummary(today, today);

				// Include active orders from all dates.
				OrderStatusSummary statuses = reportService.generateOrderStatusReport(null, null);

				int activeOrders = statuses.pending() + statuses.preparing();

				// Include all active menu products.
				int menuProducts = menuItemDAO.getMenuItems(null, null, null, null, true).size();

				return new DashboardStatistics(sales.netPayments(), activeOrders, sales.orderCount(), menuProducts);
			}

			@Override
			protected void done() {

				try {

					displayStatistics(get());

					refreshStatus.setForeground(GuiTheme.MUTED_TEXT);

					refreshStatus.setText("Last refreshed: " + LocalDateTime.now().format(REFRESH_FORMAT));

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();

					displayRefreshError();

				} catch (ExecutionException exception) {

					displayRefreshError();

				} finally {

					refreshing = false;

					refreshButton.setEnabled(true);

					refreshButton.setText("Refresh");
				}
			}
		};

		worker.execute();
	}

	/**
	 * Updates the dashboard cards with retrieved database information.
	 */
	private void displayStatistics(DashboardStatistics statistics) {

		salesValue.setText(String.format(Locale.US, "$%,.2f", statistics.netSales()));

		activeOrdersValue.setText(String.valueOf(statistics.activeOrders()));

		dailyOrdersValue.setText(String.valueOf(statistics.dailyOrders()));

		menuProductsValue.setText(String.valueOf(statistics.menuProducts()));
	}

	/**
	 * Displays an error message when statistics cannot be retrieved. Clears
	 * outdated values to avoid presenting inaccurate information.
	 */
	private void displayRefreshError() {

		salesValue.setText("--");

		activeOrdersValue.setText("--");

		dailyOrdersValue.setText("--");

		menuProductsValue.setText("--");

		refreshStatus.setForeground(GuiTheme.DANGER);

		refreshStatus.setText("Unable to retrieve dashboard information. Please try again.");
	}

	/**
	 * Provides scrollable dashboard content that automatically follows the
	 * available viewport width.
	 */
	private static class DashboardContent extends JPanel implements Scrollable {

		private static final long serialVersionUID = 1L;

		@Override
		public Dimension getPreferredScrollableViewportSize() {

			return getPreferredSize();
		}

		@Override
		public int getScrollableUnitIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {

			return 16;
		}

		@Override
		public int getScrollableBlockIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {

			return Math.max(16, visibleRect.height - 16);
		}

		@Override
		public boolean getScrollableTracksViewportWidth() {

			return true;
		}

		@Override
		public boolean getScrollableTracksViewportHeight() {

			return false;
		}
	}
}
