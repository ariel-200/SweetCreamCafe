package cafe.services;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import cafe.database.OrderDAO;
import cafe.models.SavedOrder;
import cafe.models.SavedOrder.Refund;
import cafe.models.SavedOrder.SavedCustomization;
import cafe.models.SavedOrder.SavedOrderItem;
import cafe.services.PdfService.Column;
import cafe.services.PdfService.Section;
import cafe.services.PdfService.TableRow;

/**
 * Generates customer receipts using original purchase, payment, customization,
 * and refund information retrieved from the database.
 */
public class ReceiptDocumentService {

	private final OrderDAO orderDAO = new OrderDAO();
	private final PdfService pdfService = new PdfService();
	private final CustomizationService customizationService = new CustomizationService();

	private static final DateTimeFormatter DISPLAY_DATE_FORMAT = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a");

	// Maximum number of customizations grouped on one detail row.
	private static final int CUSTOMIZATIONS_PER_ROW = 3;

	// Shared columns for receipt information and totals.
	private static final List<Column> DETAIL_COLUMNS = List.of(new Column("Description", 1.5f, false),
			new Column("Details", 2.5f, false, true));

	private static final List<Column> PAYMENT_COLUMNS = List.of(new Column("Description", 3, false),
			new Column("Amount", 1, true));

	private static final List<Column> ITEM_COLUMNS = List.of(new Column("Item", 3.5f, false),
			new Column("Qty", 0.6f, true), new Column("Price", 1, true), new Column("Total", 1, true));

	/**
	 * Retrieves a saved order and generates its customer receipt at the requested
	 * destination.
	 */
	public Path exportReceipt(int orderId, Path destination) throws SQLException, IOException {

		SavedOrder order = orderDAO.getOrderById(orderId);

		if (order == null) {

			throw new SQLException("Order #" + orderId + " could not be found.");
		}

		List<SavedOrderItem> items = orderDAO.getOrderItems(orderId);

		Refund refund = orderDAO.getRefund(orderId);

		List<Section> sections = new ArrayList<>();

		sections.add(createOrderDetails(order));
		sections.add(createPurchasedItems(items));
		sections.add(createPaymentDetails(order));

		// Include refund information only when a refund exists.
		if (refund != null) {

			sections.add(createRefundDetails(order, refund));
		}

		String subtitle = "Order #" + order.orderId() + " | " + order.orderDate().format(DISPLAY_DATE_FORMAT);

		return pdfService.generateReceipt(destination, "Customer Receipt", subtitle, sections);
	}

	/**
	 * Organizes customer and order information. The order number and date are
	 * displayed in the receipt header.
	 */
	private Section createOrderDetails(SavedOrder order) {

		return new Section("Order Details", DETAIL_COLUMNS, List.of(row("Customer", order.customerName()),
				row("Order Status", order.status()), row("Payment Method", order.paymentMethod())), false);
	}

	/**
	 * Organizes purchased products and their original prices. Customizations appear
	 * in compact detail rows beneath their associated product.
	 */
	private Section createPurchasedItems(List<SavedOrderItem> items) {

		List<TableRow> rows = new ArrayList<>();

		for (SavedOrderItem item : items) {

			// Emphasize each purchased product.
			rows.add(
					highlightedRow(item.itemName(), item.quantity(), money(item.unitPrice()), money(item.lineTotal())));

			addCustomizationRows(rows, item.customizations());
		}

		if (rows.isEmpty()) {

			rows.add(row("No purchased items", "", "", ""));
		}

		return new Section("Purchased Items", ITEM_COLUMNS, rows);
	}

	/**
	 * Groups saved customizations into compact, full-width detail rows to reduce
	 * receipt length.
	 */
	private void addCustomizationRows(List<TableRow> rows, List<SavedCustomization> customizations) {

		List<String> details = new ArrayList<>();

		for (SavedCustomization customization : customizations) {

			details.add(formatCustomization(customization));

			if (details.size() == CUSTOMIZATIONS_PER_ROW) {

				rows.add(detailRow(String.join(" · ", details)));

				details.clear();
			}
		}

		// Include any remaining customizations.
		if (!details.isEmpty()) {

			rows.add(detailRow(String.join(" · ", details)));
		}
	}

	/**
	 * Formats saved customization information using concise, customer-friendly
	 * descriptions without recalculating charges.
	 */
	private String formatCustomization(SavedCustomization customization) {

		String type = customization.customizationType();
		String name = customization.customizationName();

		String description = switch (type) {

		case "Size", "Temperature", "Milk" -> name;

		case "Sweetness" -> name + " Sweetness";

		case "Ice" -> name.equalsIgnoreCase("No Ice") ? name : name + " Ice";

		case "Espresso Shot" -> name;

		case "Syrup", "Cold Foam", "Drizzle", "Topping" ->
			name.toLowerCase(Locale.ROOT).endsWith(type.toLowerCase(Locale.ROOT)) ? name : name + " " + type;

		default -> type + ": " + name;
		};

		if (customizationService.isQuantityBasedType(type)) {

			description += " x" + customization.quantity();
		}

		return description;
	}

	/**
	 * Displays original payment totals and cash payment details when applicable.
	 */
	private Section createPaymentDetails(SavedOrder order) {

		List<TableRow> rows = new ArrayList<>();

		rows.add(row("Subtotal", money(order.subtotal())));
		rows.add(row("Sales Tax", money(order.taxAmount())));

		rows.add(highlightedRow("Total Paid", money(order.totalAmount())));

		if ("Cash".equalsIgnoreCase(order.paymentMethod())) {

			rows.add(row("Amount Received", money(order.amountReceived())));

			rows.add(row("Change Due", money(order.changeDue())));
		}

		return new Section("Payment Summary", PAYMENT_COLUMNS, rows, false);
	}

	/**
	 * Displays the original refund transaction while preserving the customer's
	 * original purchase information.
	 */
	private Section createRefundDetails(SavedOrder order, Refund refund) {

		BigDecimal remainingPayment = order.totalAmount().subtract(refund.refundAmount());

		return new Section("Refund Information", DETAIL_COLUMNS,
				List.of(row("Refund Number", "#" + refund.refundId()),
						row("Refund Date", refund.refundDate().format(DISPLAY_DATE_FORMAT)),
						row("Refund Method", refund.refundMethod()), row("Refund Reason", refund.refundReason()),
						row("Refund Amount", money(refund.refundAmount())),
						highlightedRow("Net Payment", money(remainingPayment))),
				false);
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
	 * Creates a compact customization row spanning the full width of the purchased
	 * items table.
	 */
	private TableRow detailRow(String description) {

		return new TableRow(List.of(description, "", "", ""), false, true);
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

		return String.format(Locale.US, "$%.2f", amount);
	}
}
