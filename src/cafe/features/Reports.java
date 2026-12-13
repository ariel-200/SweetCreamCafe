package cafe.features;

import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Scanner;

import cafe.models.SavedOrder;
import cafe.navigation.ConsoleNav;
import cafe.navigation.DocumentNavigation;
import cafe.services.ReportDocumentService;
import cafe.services.ReportService;
import cafe.services.ReportService.OrderStatusSummary;
import cafe.services.ReportService.ProductSales;
import cafe.services.ReportService.SalesSummary;
import cafe.utils.ConsoleDisplay;
import cafe.utils.ErrorHandler;
import cafe.utils.InputValidator;

/**
 * Handles employee report selections, date filtering, console display, and PDF
 * document actions. Report calculations are performed by the shared
 * ReportService.
 */
public class Reports {

	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MM/dd/uuuu")
			.withResolverStyle(ResolverStyle.STRICT);

	private final ReportService reportService = new ReportService();

	private final ReportDocumentService reportDocumentService = new ReportDocumentService();

	private final DocumentNavigation documentNavigation = new DocumentNavigation();

	private final ConsoleNav navigation = new ConsoleNav("REPORTS", null, "Return to Main Menu", "Sales Summary",
			"Order Status Report", "Product Sales Report", "Order History Report");

	private final ConsoleNav dateNavigation = new ConsoleNav("SELECT DATE RANGE", null, "Return to Reports", "Today",
			"This Week", "This Month", "All Time", "Custom Date Range");

	/**
	 * Stores the selected reporting period. Null dates represent an unrestricted
	 * date range.
	 */
	private record DateRange(LocalDate startDate, LocalDate endDate) {

		public String getDescription() {

			if (startDate == null && endDate == null) {
				return "All Time";
			}

			if (startDate.equals(endDate)) {
				return startDate.format(DATE_FORMAT);
			}

			return startDate.format(DATE_FORMAT) + " - " + endDate.format(DATE_FORMAT);
		}
	}

	/**
	 * Handles employee report selections.
	 */
	public void start(Scanner scanner) {

		navigation.display();

		String choice;

		do {

			choice = navigation.getSelection(scanner);

			if (choice.equals("0")) {
				break;
			}

			DateRange range = selectDateRange(scanner);

			// Return to Reports if date selection was cancelled.
			if (range == null) {

				navigation.display();
				continue;
			}

			try {

				switch (choice) {

				case "1":
					displaySalesSummary(scanner, range);
					break;

				case "2":
					displayOrderStatusReport(scanner, range);
					break;

				case "3":
					displayProductSalesReport(scanner, range);
					break;

				case "4":
					displayOrderHistoryReport(scanner, range);
					break;
				}

			} catch (SQLException e) {

				ErrorHandler.handleDatabaseError("Unable to generate report.", e);
			}

			// Redisplay Reports after returning from document options.
			navigation.display();

		} while (!choice.equals("0"));
	}

	/**
	 * Allows employees to select a predefined or custom reporting period.
	 */
	private DateRange selectDateRange(Scanner scanner) {

		dateNavigation.display();

		String choice = dateNavigation.getSelection(scanner);

		LocalDate today = LocalDate.now();

		return switch (choice) {

		case "1" -> new DateRange(today, today);

		case "2" -> new DateRange(today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
				today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)));

		case "3" -> new DateRange(today.withDayOfMonth(1), today.with(TemporalAdjusters.lastDayOfMonth()));

		case "4" -> new DateRange(null, null);

		case "5" -> getCustomDateRange(scanner);

		default -> null;
		};
	}

	/**
	 * Collects and validates a custom reporting period.
	 */
	private DateRange getCustomDateRange(Scanner scanner) {

		ConsoleDisplay.printHeading("CUSTOM DATE RANGE", 40);

		LocalDate startDate = getDateInput(scanner, "Enter start date");

		if (startDate == null) {
			return null;
		}

		while (true) {

			LocalDate endDate = getDateInput(scanner, "Enter end date");

			if (endDate == null) {
				return null;
			}

			if (endDate.isBefore(startDate)) {

				System.out.println("End date cannot be before the start date.");
				continue;
			}

			return new DateRange(startDate, endDate);
		}
	}

	/**
	 * Collects a valid calendar date or allows the employee to cancel.
	 */
	private LocalDate getDateInput(Scanner scanner, String prompt) {

		while (true) {

			String input = InputValidator.getRequiredInput(scanner, prompt + " (MM/DD/YYYY or 0 to cancel): ", 10);

			if (input.equals("0")) {
				return null;
			}

			try {

				return LocalDate.parse(input, DATE_FORMAT);

			} catch (DateTimeParseException e) {

				System.out.println("Invalid date. Please enter a valid calendar date.");
			}
		}
	}

	/**
	 * Displays a report heading and its selected reporting period.
	 */
	private void displayReportHeading(String title, DateRange range, int width) {

		ConsoleDisplay.printHeading(title, width);

		System.out.println("Date Range: " + range.getDescription());

		ConsoleDisplay.printDivider("-", width);
	}

	/**
	 * Displays payments, refunds, taxes, and net sales. Provides PDF actions using
	 * the same calculated report data.
	 */
	private void displaySalesSummary(Scanner scanner, DateRange range) throws SQLException {

		SalesSummary summary = reportService.generateSalesSummary(range.startDate(), range.endDate());

		displayReportHeading("SALES SUMMARY", range, 60);

		System.out.println("Paid Orders: " + summary.orderCount());
		System.out.println("Processed Refunds: " + summary.refundCount());

		ConsoleDisplay.printDivider("-", 60);

		System.out.printf("%-30s $%12.2f%n", "Gross Sales Subtotal:", summary.grossSubtotal());
		System.out.printf("%-30s $%12.2f%n", "Sales Tax Collected:", summary.grossTax());
		System.out.printf("%-30s $%12.2f%n", "Gross Payments:", summary.grossPayments());
		System.out.printf("%-30s $%12.2f%n", "Average Order Value:", summary.averageOrderValue());

		ConsoleDisplay.printDivider("-", 60);

		System.out.printf("%-30s $%12.2f%n", "Total Refunds:", summary.refundTotal());
		System.out.printf("%-30s $%12.2f%n", "Refunded Tax:", summary.refundedTax());

		ConsoleDisplay.printDivider("-", 60);

		System.out.printf("%-30s $%12.2f%n", "Net Sales Subtotal:", summary.netSubtotal());
		System.out.printf("%-30s $%12.2f%n", "Net Sales Tax:", summary.netTax());
		System.out.printf("%-30s $%12.2f%n", "Net Payments:", summary.netPayments());

		ConsoleDisplay.printDivider("=", 60);

		displayDocumentOptions(scanner, "SalesSummary",
				destination -> reportDocumentService.exportSalesSummary(summary, range.getDescription(), destination));
	}

	/**
	 * Displays current order statuses for the selected purchase dates. Provides PDF
	 * actions using the same calculated report data.
	 */
	private void displayOrderStatusReport(Scanner scanner, DateRange range) throws SQLException {

		OrderStatusSummary summary = reportService.generateOrderStatusReport(range.startDate(), range.endDate());

		displayReportHeading("ORDER STATUS REPORT", range, 60);

		System.out.printf("%-25s %d%n", "Pending Orders:", summary.pending());
		System.out.printf("%-25s %d%n", "Preparing Orders:", summary.preparing());
		System.out.printf("%-25s %d%n", "Completed Orders:", summary.completed());
		System.out.printf("%-25s %d%n", "Cancelled Orders:", summary.cancelled());
		System.out.printf("%-25s %d%n", "Refunded Orders:", summary.refunded());

		ConsoleDisplay.printDivider("-", 60);

		System.out.printf("%-25s %d%n", "Total Orders:", summary.totalOrders());

		ConsoleDisplay.printDivider("=", 60);

		displayDocumentOptions(scanner, "OrderStatus", destination -> reportDocumentService
				.exportOrderStatusReport(summary, range.getDescription(), destination));
	}

	/**
	 * Displays purchased and refunded product quantities and revenue. Provides PDF
	 * actions using the same calculated report data.
	 */
	private void displayProductSalesReport(Scanner scanner, DateRange range) throws SQLException {

		List<ProductSales> products = reportService.generateProductSalesReport(range.startDate(), range.endDate());

		displayReportHeading("PRODUCT SALES REPORT", range, 110);

		if (products.isEmpty()) {

			System.out.println("No product sales or refunds found.");

		} else {

			System.out.printf("%-30s %6s %8s %6s %16s %16s %16s%n", "Product", "Sold", "Refunded", "Net",
					"Gross Revenue", "Refunds", "Net Revenue");

			ConsoleDisplay.printDivider("-", 110);

			for (ProductSales product : products) {

				System.out.printf("%-30s %6d %8d %6d %16s %16s %16s%n", product.productName(), product.quantitySold(),
						product.quantityRefunded(), product.netQuantity(),
						String.format("$%.2f", product.grossRevenue()),
						String.format("$%.2f", product.refundedRevenue()),
						String.format("$%.2f", product.netRevenue()));
			}
		}

		ConsoleDisplay.printDivider("=", 110);

		displayDocumentOptions(scanner, "ProductSales", destination -> reportDocumentService
				.exportProductSalesReport(products, range.getDescription(), destination));
	}

	/**
	 * Displays saved orders using the shared order table. Provides PDF actions
	 * using the same retrieved order records.
	 */
	private void displayOrderHistoryReport(Scanner scanner, DateRange range) throws SQLException {

		List<SavedOrder> orders = reportService.generateOrderHistoryReport(range.startDate(), range.endDate());

		ConsoleDisplay.displayOrders(orders, "ORDER HISTORY REPORT - " + range.getDescription());

		displayDocumentOptions(scanner, "OrderHistory", destination -> reportDocumentService
				.exportOrderHistoryReport(orders, range.getDescription(), destination));
	}

	/**
	 * Allows employees to review the console report before displaying the shared
	 * PDF viewing, saving, and printing options.
	 */
	private void displayDocumentOptions(Scanner scanner, String filePrefix,
			DocumentNavigation.DocumentGenerator generator) {

		System.out.print("\nPress Enter to continue...");
		scanner.nextLine();

		documentNavigation.start(scanner, "Report", "Return to Reports", "reports", filePrefix, generator);
	}

}
