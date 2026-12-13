package cafe.services;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import cafe.models.SavedOrder;
import cafe.services.PdfService.Column;
import cafe.services.PdfService.Section;
import cafe.services.PdfService.TableRow;
import cafe.services.ReportService.OrderStatusSummary;
import cafe.services.ReportService.ProductSales;
import cafe.services.ReportService.SalesSummary;

/**
 * Organizes report data into formatted PDF documents. Uses existing report
 * calculations without recalculating financial totals. Supports both temporary
 * previews and permanent exports.
 */
public class ReportDocumentService {

	private final PdfService pdfService = new PdfService();

	private static final DateTimeFormatter DISPLAY_DATE_FORMAT = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a");

	// Shared columns for summary reports.
	private static final List<Column> SUMMARY_COLUMNS = List.of(new Column("Description", 3, false),
			new Column("Amount", 1, true));

	/**
	 * Generates a PDF containing the calculated sales summary.
	 */
	public Path exportSalesSummary(SalesSummary summary, String dateRange, Path destination) throws IOException {

		List<Section> sections = List.of(

				new Section("Transaction Overview",
						List.of(new Column("Description", 3, false), new Column("Count", 1, true)),
						List.of(row("Paid Orders", summary.orderCount()),
								row("Processed Refunds", summary.refundCount()))),

				new Section("Gross Sales", SUMMARY_COLUMNS,
						List.of(row("Gross Sales Subtotal", money(summary.grossSubtotal())),
								row("Sales Tax Collected", money(summary.grossTax())),
								highlightedRow("Gross Payments", money(summary.grossPayments())),
								row("Average Order Value", money(summary.averageOrderValue())))),

				new Section("Refunds", SUMMARY_COLUMNS,
						List.of(row("Total Refunds", money(summary.refundTotal())),
								row("Refunded Tax", money(summary.refundedTax())))),

				new Section("Net Sales", SUMMARY_COLUMNS,
						List.of(row("Net Sales Subtotal", money(summary.netSubtotal())),
								row("Net Sales Tax", money(summary.netTax())),
								highlightedRow("Net Payments", money(summary.netPayments())))));

		return exportReport(destination, "Sales Summary Report", dateRange, sections, false);
	}

	/**
	 * Generates a PDF containing color-coded order status totals.
	 */
	public Path exportOrderStatusReport(OrderStatusSummary summary, String dateRange, Path destination)
			throws IOException {

		Section section = new Section("Order Status Summary",
				List.of(new Column("Order Status", 3, false, true), new Column("Order Count", 1, true)),
				List.of(row("Pending", summary.pending()), row("Preparing", summary.preparing()),
						row("Completed", summary.completed()), row("Cancelled", summary.cancelled()),
						row("Refunded", summary.refunded()), highlightedRow("Total Orders", summary.totalOrders())));

		return exportReport(destination, "Order Status Report", dateRange, List.of(section), false);
	}

	/**
	 * Generates a PDF containing product sales and refund information.
	 */
	public Path exportProductSalesReport(List<ProductSales> products, String dateRange, Path destination)
			throws IOException {

		List<Column> columns = List.of(new Column("Product", 2.5f, false), new Column("Sold", 0.8f, true),
				new Column("Refunded", 1, true), new Column("Net", 0.8f, true), new Column("Gross Revenue", 1.5f, true),
				new Column("Refunds", 1.3f, true), new Column("Net Revenue", 1.5f, true));

		List<TableRow> rows = new ArrayList<>();

		for (ProductSales product : products) {

			rows.add(row(product.productName(), product.quantitySold(), product.quantityRefunded(),
					product.netQuantity(), money(product.grossRevenue()), money(product.refundedRevenue()),
					money(product.netRevenue())));
		}

		if (rows.isEmpty()) {
			rows.add(row("No matching transactions", "-", "-", "-", "-", "-", "-"));
		}

		Section section = new Section("Product Sales and Refunds", columns, rows);

		return exportReport(destination, "Product Sales Report", dateRange, List.of(section), true);
	}

	/**
	 * Generates a PDF containing saved order history with color-coded order
	 * statuses.
	 */
	public Path exportOrderHistoryReport(List<SavedOrder> orders, String dateRange, Path destination)
			throws IOException {

		List<Column> columns = List.of(new Column("Order ID", 0.9f, true), new Column("Customer", 2, false),
				new Column("Order Date", 2.2f, false), new Column("Status", 1.3f, false, true),
				new Column("Payment", 1.1f, false), new Column("Total", 1.2f, true));

		List<TableRow> rows = new ArrayList<>();

		for (SavedOrder order : orders) {

			rows.add(row(order.orderId(), order.customerName(), order.orderDate().format(DISPLAY_DATE_FORMAT),
					order.status(), order.paymentMethod(), money(order.totalAmount())));
		}

		if (rows.isEmpty()) {
			rows.add(row("-", "No matching orders", "-", "-", "-", "-"));
		}

		Section section = new Section("Order History - Total Orders: " + orders.size(), columns, rows);

		return exportReport(destination, "Order History Report", dateRange, List.of(section), true);
	}

	/**
	 * Generates a report at the specified destination. Supports both temporary
	 * previews and permanent exports.
	 */
	private Path exportReport(Path destination, String title, String dateRange, List<Section> sections,
			boolean landscape) throws IOException {

		return pdfService.generatePdf(destination, title, "Reporting Period: " + dateRange, sections, landscape);
	}

	/**
	 * Creates a standard table row.
	 */
	private TableRow row(Object... values) {

		return createRow(false, values);
	}

	/**
	 * Creates an emphasized table row.
	 */
	private TableRow highlightedRow(Object... values) {

		return createRow(true, values);
	}

	/**
	 * Converts table values into displayable strings.
	 */
	private TableRow createRow(boolean highlighted, Object... values) {

		List<String> textValues = new ArrayList<>();

		for (Object value : values) {
			textValues.add(String.valueOf(value));
		}

		return new TableRow(textValues, highlighted);
	}

	/**
	 * Formats monetary values consistently.
	 */
	private String money(BigDecimal amount) {

		return String.format(java.util.Locale.US, "$%.2f", amount);
	}
}
