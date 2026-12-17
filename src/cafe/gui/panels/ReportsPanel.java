package cafe.gui.panels;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;
import java.awt.Component;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import cafe.gui.GuiComponents;
import cafe.gui.GuiTheme;
import cafe.gui.components.GuiFilterBar;
import cafe.gui.components.GuiTable;
import cafe.gui.dialogs.DocumentOptionsDialog;
import cafe.gui.dialogs.DocumentOptionsDialog.DocumentGenerator;
import cafe.models.SavedOrder;
import cafe.services.ReportDocumentService;
import cafe.services.ReportService;
import cafe.services.ReportService.OrderStatusSummary;
import cafe.services.ReportService.ProductSales;
import cafe.services.ReportService.SalesSummary;

/**
 * Displays business reports and provides PDF actions using shared reporting
 * services.
 */
public class ReportsPanel extends JPanel {

	private static final long serialVersionUID = 1L;

	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MM/dd/uuuu")
			.withResolverStyle(ResolverStyle.STRICT);

	private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a",
			Locale.US);

	private final ReportService reportService = new ReportService();
	private final ReportDocumentService documentService = new ReportDocumentService();

	private final JComboBox<String> reportFilter = new JComboBox<>(
			new String[] { "Sales Summary", "Order Status Report", "Product Sales Report", "Order History Report" });

	private final JComboBox<String> rangeFilter = new JComboBox<>(
			new String[] { "Today", "This Week", "This Month", "All Time", "Custom Date Range" });

	private final JTextField startDateField = new JTextField(LocalDate.now().withDayOfMonth(1).format(DATE_FORMAT));

	private final JTextField endDateField = new JTextField(LocalDate.now().format(DATE_FORMAT));

	private final JPanel customDates = new JPanel(new GridLayout(1, 2, GuiTheme.MEDIUM_SPACING, 0));

	private final JButton generateButton = GuiTheme.createPrimaryButton("Generate Report");
	private final JButton previewButton = GuiTheme.createSecondaryButton("Preview PDF");

	private final JLabel validationMessage = GuiTheme.createMutedLabel(" ");
	private final JLabel resultTitle = GuiTheme.createHeading("Report Results");
	private final JLabel periodLabel = GuiTheme.createMutedLabel(" ");
	private final JLabel resultNote = GuiTheme.createMutedLabel(" ");

	private final JPanel resultsBody = new JPanel(new BorderLayout());

	private ReportResult currentResult;
	private boolean loadingReport;

	/**
	 * Null dates represent All Time.
	 */
	private record DateRange(LocalDate startDate, LocalDate endDate) {

		private String description() {

			if (startDate == null) {
				return "All Time";
			}

			return startDate.equals(endDate) ? startDate.format(DATE_FORMAT)
					: startDate.format(DATE_FORMAT) + " - " + endDate.format(DATE_FORMAT);
		}
	}

	/**
	 * Holds one report snapshot and its corresponding display and PDF actions.
	 */
	private record ReportResult(String title, DateRange range, String note, String filePrefix,
			Supplier<JComponent> display, DocumentGenerator generator) {
	}

	private record SummaryRow(String label, String value, boolean emphasized) {
	}

	public ReportsPanel() {

		setLayout(new BorderLayout(0, GuiTheme.LARGE_SPACING));
		setBackground(GuiTheme.PALE_TEAL);
		setBorder(GuiTheme.createPadding(GuiTheme.LARGE_SPACING));

		JPanel header = new JPanel(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));
		header.setOpaque(false);

		header.add(GuiComponents.createPageHeading("Reports", "Review business performance and generate reports."),
				BorderLayout.NORTH);

		header.add(createFilters(), BorderLayout.CENTER);

		add(header, BorderLayout.NORTH);
		add(createResultsCard(), BorderLayout.CENTER);

		rangeFilter.setSelectedItem("All Time");

		configureListeners();
		updateCustomDates();
		clearReport("Generate a report to view the results.");
	}

	/**
	 * Creates shared report selection and date filtering controls.
	 */
	private JPanel createFilters() {

		JPanel card = GuiComponents.createRoundedCard();
		card.setLayout(new BorderLayout(0, GuiTheme.SMALL_SPACING));

		JPanel filters = new JPanel(new GridLayout(1, 3, GuiTheme.MEDIUM_SPACING, 0));
		filters.setOpaque(false);

		filters.add(GuiFilterBar.createDropdownControl("Report Type", reportFilter, 200));
		filters.add(GuiFilterBar.createDropdownControl("Date Range", rangeFilter, 170));
		filters.add(GuiFilterBar.createButtonControl(generateButton, 180));

		customDates.setOpaque(false);

		customDates.add(GuiFilterBar.createSearchControl("Start Date (MM/DD/YYYY)", startDateField,
				"Enter a valid start date"));

		customDates
				.add(GuiFilterBar.createSearchControl("End Date (MM/DD/YYYY)", endDateField, "Enter a valid end date"));

		validationMessage.setForeground(GuiTheme.DANGER);
		validationMessage.setVisible(false);

		JPanel extraControls = new JPanel(new BorderLayout(0, GuiTheme.SMALL_SPACING));
		extraControls.setOpaque(false);
		extraControls.add(customDates, BorderLayout.NORTH);
		extraControls.add(validationMessage, BorderLayout.SOUTH);

		card.add(filters, BorderLayout.NORTH);
		card.add(extraControls, BorderLayout.CENTER);

		return card;
	}

	/**
	 * Displays the selected report and access to its PDF preview.
	 */
	private JPanel createResultsCard() {

		JPanel card = GuiComponents.createRoundedCard();
		card.setLayout(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));

		JPanel header = new JPanel(new BorderLayout(GuiTheme.SMALL_SPACING, 0));
		header.setOpaque(false);

		JPanel heading = new JPanel(new BorderLayout(0, 4));
		heading.setOpaque(false);
		heading.add(resultTitle, BorderLayout.NORTH);
		heading.add(periodLabel, BorderLayout.SOUTH);

		previewButton.setEnabled(false);

		header.add(heading, BorderLayout.CENTER);
		header.add(previewButton, BorderLayout.EAST);

		resultsBody.setOpaque(false);

		card.add(header, BorderLayout.NORTH);
		card.add(resultsBody, BorderLayout.CENTER);
		card.add(resultNote, BorderLayout.SOUTH);

		return card;
	}

	/**
	 * Configures report generation and filtering events.
	 */
	private void configureListeners() {

		reportFilter.addActionListener(_ -> filtersChanged());

		rangeFilter.addActionListener(_ -> {
			updateCustomDates();
			filtersChanged();
		});

		DocumentListener dateListener = new DocumentListener() {

			@Override
			public void insertUpdate(DocumentEvent event) {
				filtersChanged();
			}

			@Override
			public void removeUpdate(DocumentEvent event) {
				filtersChanged();
			}

			@Override
			public void changedUpdate(DocumentEvent event) {
				filtersChanged();
			}
		};

		startDateField.getDocument().addDocumentListener(dateListener);
		endDateField.getDocument().addDocumentListener(dateListener);

		generateButton.addActionListener(_ -> generateReport());
		previewButton.addActionListener(_ -> previewReport());

		addComponentListener(new ComponentAdapter() {

			@Override
			public void componentShown(ComponentEvent event) {
				generateReport();
			}
		});
	}

	private boolean isCustomRange() {

		return "Custom Date Range".equals(rangeFilter.getSelectedItem());
	}

	private void updateCustomDates() {

		customDates.setVisible(isCustomRange());

		revalidate();
		repaint();
	}

	private void filtersChanged() {

		if (!loadingReport) {

			validationMessage.setVisible(false);
			clearReport("Generate the report to apply your selections.");
		}
	}

	/**
	 * Uses the same reporting periods and calendar validation as the console.
	 */
	private DateRange getDateRange() {

		LocalDate today = LocalDate.now();

		return switch ((String) rangeFilter.getSelectedItem()) {

		case "Today" -> new DateRange(today, today);

		case "This Week" -> new DateRange(today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
				today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)));

		case "This Month" -> new DateRange(today.withDayOfMonth(1), today.with(TemporalAdjusters.lastDayOfMonth()));

		case "All Time" -> new DateRange(null, null);

		case "Custom Date Range" -> {

			LocalDate start = LocalDate.parse(startDateField.getText().trim(), DATE_FORMAT);

			LocalDate end = LocalDate.parse(endDateField.getText().trim(), DATE_FORMAT);

			if (end.isBefore(start)) {
				throw new IllegalArgumentException("End date cannot be before the start date.");
			}

			yield new DateRange(start, end);
		}

		default -> throw new IllegalArgumentException("Select a date range.");
		};
	}

	/**
	 * Retrieves report data in the background so the interface stays responsive.
	 */
	private void generateReport() {

		if (loadingReport) {
			return;
		}

		validationMessage.setVisible(false);

		DateRange range;

		try {

			range = getDateRange();

		} catch (DateTimeParseException exception) {

			showValidation("Enter valid start and end dates in MM/DD/YYYY format.");
			return;

		} catch (IllegalArgumentException exception) {

			showValidation(exception.getMessage());
			return;
		}

		String type = (String) reportFilter.getSelectedItem();

		clearReport("Generating report...");
		setLoading(true);

		SwingWorker<ReportResult, Void> worker = new SwingWorker<>() {

			@Override
			protected ReportResult doInBackground() throws SQLException {

				return retrieveReport(type, range);
			}

			@Override
			protected void done() {

				try {

					displayReport(get());

				} catch (InterruptedException exception) {

					Thread.currentThread().interrupt();
					clearReport("Report generation was interrupted.");

				} catch (ExecutionException exception) {

					clearReport("Unable to generate report. Please try again.");

				} finally {

					setLoading(false);
				}
			}
		};

		worker.execute();
	}

	/**
	 * Creates a report snapshot using the existing service and PDF generator.
	 */
	private ReportResult retrieveReport(String type, DateRange range) throws SQLException {

		LocalDate start = range.startDate();
		LocalDate end = range.endDate();

		return switch (type) {

		case "Sales Summary" -> {

			SalesSummary summary = reportService.generateSalesSummary(start, end);

			yield new ReportResult(type, range,
					"Payments and refunds are counted by their respective transaction dates.", "SalesSummary",
					() -> createSalesSummary(summary),
					destination -> documentService.exportSalesSummary(summary, range.description(), destination));
		}

		case "Order Status Report" -> {

			OrderStatusSummary summary = reportService.generateOrderStatusReport(start, end);

			yield new ReportResult(type, range, "Shows current statuses of orders placed within the selected period.",
					"OrderStatus", () -> createOrderStatusSummary(summary),
					destination -> documentService.exportOrderStatusReport(summary, range.description(), destination));
		}

		case "Product Sales Report" -> {

			List<ProductSales> products = List.copyOf(reportService.generateProductSalesReport(start, end));

			String note = products.isEmpty() ? "No product sales or refunds found."
					: products.size() + (products.size() == 1 ? " product" : " products")
							+ " | Revenue excludes sales tax.";

			yield new ReportResult(type, range, note, "ProductSales", () -> createProductSalesTable(products),
					destination -> documentService.exportProductSalesReport(products, range.description(),
							destination));
		}

		case "Order History Report" -> {

			List<SavedOrder> orders = List.copyOf(reportService.generateOrderHistoryReport(start, end));

			String note = orders.isEmpty() ? "No orders found."
					: orders.size() + (orders.size() == 1 ? " order" : " orders");

			yield new ReportResult(type, range, note, "OrderHistory", () -> createOrderHistoryTable(orders),
					destination -> documentService.exportOrderHistoryReport(orders, range.description(), destination));
		}

		default -> throw new IllegalArgumentException("Unknown report type.");
		};
	}

	private void displayReport(ReportResult report) {

		currentResult = report;

		resultTitle.setText(report.title());
		periodLabel.setText("Reporting Period: " + report.range().description());
		resultNote.setText(report.note());

		resultsBody.removeAll();
		resultsBody.add(report.display().get(), BorderLayout.CENTER);

		resultsBody.revalidate();
		resultsBody.repaint();
	}

	/**
	 * Displays a unified financial report with transaction metrics and a comparison
	 * of gross sales, refunds, and net sales.
	 */
	private JComponent createSalesSummary(SalesSummary summary) {

		JPanel content = new JPanel(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));
		content.setOpaque(false);

		JPanel transactions = new JPanel(new GridLayout(1, 3, GuiTheme.MEDIUM_SPACING, 0));

		transactions.setBackground(GuiTheme.PALE_TEAL);
		transactions.setBorder(GuiTheme.createPadding(12));

		transactions.add(createSalesMetric("Paid Orders", String.valueOf(summary.orderCount())));

		transactions.add(createSalesMetric("Processed Refunds", String.valueOf(summary.refundCount())));

		transactions.add(createSalesMetric("Average Order Value", money(summary.averageOrderValue())));

		content.add(transactions, BorderLayout.NORTH);

		DefaultTableModel model = (DefaultTableModel) GuiTable.createReadOnlyModel(
				new String[] { "Description", "Gross Sales", "Less Refunds", "Net Sales" }, String.class,
				BigDecimal.class, BigDecimal.class, BigDecimal.class);

		model.addRow(new Object[] { "Sales Subtotal", summary.grossSubtotal(),
				summary.grossSubtotal().subtract(summary.netSubtotal()), summary.netSubtotal() });

		model.addRow(new Object[] { "Sales Tax", summary.grossTax(), summary.refundedTax(), summary.netTax() });

		model.addRow(new Object[] { "Total Payments", summary.grossPayments(), summary.refundTotal(),
				summary.netPayments() });

		JTable table = GuiTable.createTable(model);

		table.setRowSelectionAllowed(false);
		table.setFocusable(false);
		table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);

		GuiTable.configureColumn(table, 0, 220, SwingConstants.LEFT);

		for (int column = 1; column < table.getColumnCount(); column++) {

			GuiTable.configureColumn(table, column, 160, SwingConstants.RIGHT);
		}

		DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {

			private static final long serialVersionUID = 1L;

			@Override
			public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
					boolean focused, int row, int column) {

				super.getTableCellRendererComponent(source, value, false, false, row, column);

				boolean totalRow = row == source.getRowCount() - 1;
				boolean netColumn = column == 3;

				setText(value instanceof BigDecimal amount ? money(amount) : String.valueOf(value));

				setHorizontalAlignment(column == 0 ? SwingConstants.LEFT : SwingConstants.RIGHT);

				setBackground(totalRow ? GuiTheme.SOFT_MINT : row % 2 == 0 ? GuiTheme.WHITE : GuiTheme.PALE_TEAL);

				setFont(totalRow || netColumn ? GuiTheme.BOLD_FONT : GuiTheme.BODY_FONT);

				setForeground(totalRow || netColumn ? GuiTheme.DEEP_TEAL : GuiTheme.TEXT_COLOR);

				setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));

				return this;
			}
		};

		for (int column = 0; column < table.getColumnCount(); column++) {

			table.getColumnModel().getColumn(column).setCellRenderer(renderer);
		}

		JPanel financialTable = new JPanel(new BorderLayout());

		financialTable.setBorder(BorderFactory.createLineBorder(GuiTheme.BORDER_COLOR));

		financialTable.add(table.getTableHeader(), BorderLayout.NORTH);
		financialTable.add(table, BorderLayout.CENTER);

		content.add(financialTable, BorderLayout.CENTER);

		return createSummaryScrollPane(content);
	}

	/**
	 * Creates an individual transaction metric within the overview.
	 */
	private JPanel createSalesMetric(String label, String value) {

		JPanel metric = new JPanel(new BorderLayout(0, 4));
		metric.setOpaque(false);

		JLabel metricValue = GuiTheme.createHeading(value);

		metric.add(GuiTheme.createMutedLabel(label), BorderLayout.NORTH);
		metric.add(metricValue, BorderLayout.CENTER);

		return metric;
	}

	private SummaryRow total(String label, String value) {

		return new SummaryRow(label, value, true);
	}

	/**
	 * Creates a compact financial summary card.
	 */
	private JPanel createSummaryCard(String title, SummaryRow... rows) {

		JPanel card = GuiComponents.createRoundedCard();

		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBorder(GuiTheme.createPadding(8));

		JLabel heading = GuiTheme.createHeading(title);

		heading.setAlignmentX(LEFT_ALIGNMENT);
		card.add(heading);
		card.add(Box.createVerticalStrut(2));

		for (SummaryRow item : rows) {

			JPanel line = new JPanel(new BorderLayout(GuiTheme.SMALL_SPACING, 0));

			line.setOpaque(item.emphasized());

			if (item.emphasized()) {
				line.setBackground(GuiTheme.SOFT_MINT);
			}

			line.setBorder(GuiTheme.createPadding(1));

			JLabel label = new JLabel(item.label());
			JLabel value = new JLabel(item.value());

			value.setFont(GuiTheme.BOLD_FONT);

			if (item.emphasized()) {
				label.setFont(GuiTheme.BOLD_FONT);
				value.setForeground(GuiTheme.DEEP_TEAL);
			}

			line.add(label, BorderLayout.CENTER);
			line.add(value, BorderLayout.EAST);
			line.setAlignmentX(LEFT_ALIGNMENT);

			line.setMaximumSize(new Dimension(Integer.MAX_VALUE, line.getPreferredSize().height));

			card.add(line);
		}

		card.add(Box.createVerticalGlue());

		return card;
	}

	/**
	 * Displays color-coded order totals and their relative proportions.
	 */
	private JComponent createOrderStatusSummary(OrderStatusSummary summary) {

		JPanel overview = new JPanel(new BorderLayout(0, GuiTheme.MEDIUM_SPACING));
		overview.setOpaque(false);

		overview.add(createSummaryCard("Order Totals", total("Total Orders", String.valueOf(summary.totalOrders()))),
				BorderLayout.NORTH);

		JPanel statusRows = new JPanel(new GridLayout(5, 1, 0, GuiTheme.SMALL_SPACING));

		statusRows.setOpaque(false);

		statusRows.add(createStatusRow("Pending", summary.pending(), summary.totalOrders()));

		statusRows.add(createStatusRow("Preparing", summary.preparing(), summary.totalOrders()));

		statusRows.add(createStatusRow("Completed", summary.completed(), summary.totalOrders()));

		statusRows.add(createStatusRow("Cancelled", summary.cancelled(), summary.totalOrders()));

		statusRows.add(createStatusRow("Refunded", summary.refunded(), summary.totalOrders()));

		overview.add(statusRows, BorderLayout.CENTER);

		return createSummaryScrollPane(overview);
	}

	private JPanel createStatusRow(String status, int count, int total) {

		JPanel row = new JPanel(new BorderLayout(GuiTheme.MEDIUM_SPACING, 0));
		row.setOpaque(false);

		Color color = GuiTheme.getStatusForeground(status);

		JLabel name = new JLabel(status);
		name.setFont(GuiTheme.BOLD_FONT);
		name.setForeground(color);
		name.setPreferredSize(new Dimension(110, 24));

		JProgressBar bar = new JProgressBar(0, Math.max(1, total));
		bar.setValue(count);
		bar.setForeground(color);
		bar.setBackground(GuiTheme.PALE_TEAL);
		bar.setBorderPainted(false);
		bar.setPreferredSize(new Dimension(240, 18));

		bar.getAccessibleContext().setAccessibleName(status + " orders");

		JLabel value = new JLabel(String.valueOf(count), SwingConstants.RIGHT);
		value.setFont(GuiTheme.BOLD_FONT);
		value.setPreferredSize(new Dimension(50, 24));

		row.add(name, BorderLayout.WEST);
		row.add(bar, BorderLayout.CENTER);
		row.add(value, BorderLayout.EAST);

		return row;
	}

	private JScrollPane createSummaryScrollPane(JComponent content) {

		JPanel wrapper = new JPanel(new BorderLayout());
		wrapper.setBackground(GuiTheme.WHITE);
		wrapper.add(content, BorderLayout.NORTH);

		JScrollPane scrollPane = new JScrollPane(wrapper);

		scrollPane.setBorder(BorderFactory.createEmptyBorder());
		scrollPane.getVerticalScrollBar().setUnitIncrement(16);
		scrollPane.getHorizontalScrollBar().setUnitIncrement(16);

		return scrollPane;
	}

	/**
	 * Displays quantities and revenue, including processed refunds.
	 */
	private JScrollPane createProductSalesTable(List<ProductSales> products) {

		DefaultTableModel model = (DefaultTableModel) GuiTable.createReadOnlyModel(
				new String[] { "Product", "Sold", "Refunded", "Net", "Gross Revenue", "Refunds", "Net Revenue" },
				String.class, Integer.class, Integer.class, Integer.class, BigDecimal.class, BigDecimal.class,
				BigDecimal.class);

		for (ProductSales product : products) {

			model.addRow(new Object[] { product.productName(), product.quantitySold(), product.quantityRefunded(),
					product.netQuantity(), product.grossRevenue(), product.refundedRevenue(), product.netRevenue() });
		}

		JTable table = GuiTable.createTable(model);

		GuiTable.configureColumn(table, 0, 210, SwingConstants.LEFT);
		GuiTable.configureColumn(table, 1, 65, SwingConstants.CENTER);
		GuiTable.configureColumn(table, 2, 100, SwingConstants.CENTER);
		GuiTable.configureColumn(table, 3, 65, SwingConstants.CENTER);

		for (int column = 4; column <= 6; column++) {

			GuiTable.configureColumn(table, column, 130, SwingConstants.RIGHT);

			GuiTable.configureFormattedColumn(table, column, SwingConstants.RIGHT, value -> money((BigDecimal) value));
		}

		return createReportTableScrollPane(table);
	}

	/**
	 * Displays all orders placed within the selected reporting period.
	 */
	private JScrollPane createOrderHistoryTable(List<SavedOrder> orders) {

		DefaultTableModel model = (DefaultTableModel) GuiTable.createReadOnlyModel(
				new String[] { "ID", "Customer", "Order Date/Time", "Total", "Payment", "Status" }, Integer.class,
				String.class, LocalDateTime.class, BigDecimal.class, String.class, String.class);

		for (SavedOrder order : orders) {

			model.addRow(new Object[] { order.orderId(), order.customerName(), order.orderDate(), order.totalAmount(),
					order.paymentMethod(), order.status() });
		}

		JTable table = GuiTable.createTable(model);

		GuiTable.configureColumn(table, 0, 55, 75, SwingConstants.CENTER);
		GuiTable.configureColumn(table, 1, 190, SwingConstants.LEFT);
		GuiTable.configureColumn(table, 2, 205, SwingConstants.LEFT);
		GuiTable.configureColumn(table, 3, 105, SwingConstants.RIGHT);
		GuiTable.configureColumn(table, 4, 100, SwingConstants.CENTER);
		GuiTable.configureColumn(table, 5, 130, SwingConstants.CENTER);

		GuiTable.configureFormattedColumn(table, 2, SwingConstants.LEFT,
				value -> ((LocalDateTime) value).format(DATE_TIME_FORMAT));

		GuiTable.configureFormattedColumn(table, 3, SwingConstants.RIGHT, value -> money((BigDecimal) value));

		GuiTable.configureStatusColumn(table, 5,
				Map.of("Pending", GuiTheme.PENDING_TEXT, "Preparing", GuiTheme.PREPARING_TEXT, "Completed",
						GuiTheme.COMPLETED_TEXT, "Cancelled", GuiTheme.CANCELLED_TEXT, "Refunded",
						GuiTheme.REFUNDED_TEXT));

		return createReportTableScrollPane(table);
	}

	/**
	 * Allows horizontal scrolling on narrow displays while filling wider displays.
	 */
	private JScrollPane createReportTableScrollPane(JTable table) {

		for (int column = 0; column < table.getColumnCount(); column++) {

			table.getColumnModel().getColumn(column)
					.setWidth(table.getColumnModel().getColumn(column).getPreferredWidth());
		}

		int minimumWidth = table.getColumnModel().getTotalColumnWidth();

		JScrollPane scrollPane = GuiTable.createScrollPane(table);

		scrollPane.getViewport().addComponentListener(new ComponentAdapter() {

			@Override
			public void componentResized(ComponentEvent event) {

				boolean narrow = scrollPane.getViewport().getWidth() < minimumWidth;

				int mode = narrow ? JTable.AUTO_RESIZE_OFF : JTable.AUTO_RESIZE_ALL_COLUMNS;

				if (table.getAutoResizeMode() != mode) {

					table.setAutoResizeMode(mode);

					if (narrow) {

						for (int column = 0; column < table.getColumnCount(); column++) {

							table.getColumnModel().getColumn(column)
									.setWidth(table.getColumnModel().getColumn(column).getPreferredWidth());
						}
					}

					table.revalidate();
				}
			}
		});

		return scrollPane;
	}

	/**
	 * Generates the PDF from the same snapshot shown in the results area.
	 */
	private void previewReport() {

		ReportResult report = currentResult;

		if (report == null || loadingReport) {
			return;
		}

		DocumentOptionsDialog.showDialog(SwingUtilities.getWindowAncestor(this), "Report",
				report.title() + " | " + report.range().description(), "reports", report.filePrefix(),
				report.generator());
	}

	private void clearReport(String message) {

		currentResult = null;

		previewButton.setEnabled(false);

		resultTitle.setText("Report Results");
		periodLabel.setText(" ");
		resultNote.setText(" ");

		resultsBody.removeAll();

		JLabel placeholder = GuiTheme.createMutedLabel(message);
		placeholder.setHorizontalAlignment(SwingConstants.CENTER);

		resultsBody.add(placeholder, BorderLayout.CENTER);

		resultsBody.revalidate();
		resultsBody.repaint();
	}

	private void showValidation(String message) {

		clearReport("Generate a report to view the results.");

		validationMessage.setText(message);
		validationMessage.setVisible(true);

		revalidate();
		repaint();
	}

	private void setLoading(boolean loading) {

		loadingReport = loading;

		reportFilter.setEnabled(!loading);
		rangeFilter.setEnabled(!loading);
		startDateField.setEnabled(!loading);
		endDateField.setEnabled(!loading);
		generateButton.setEnabled(!loading);
		previewButton.setEnabled(!loading && currentResult != null);
	}

	private String money(BigDecimal amount) {

		return String.format(Locale.US, "$%,.2f", amount);
	}
}
