package cafe.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import cafe.database.OrderDAO;
import cafe.models.SavedOrder;
import cafe.models.SavedOrder.Refund;
import cafe.models.SavedOrder.SavedOrderItem;

/**
 * Generates reports using saved order and refund information. Reporting
 * calculations are shared across application interfaces.
 */
public class ReportService {

	private final OrderDAO orderDAO = new OrderDAO();

	/**
	 * Stores calculated sales summary information.
	 */
	public record SalesSummary(int orderCount, int refundCount, BigDecimal grossSubtotal, BigDecimal grossTax,
			BigDecimal grossPayments, BigDecimal refundTotal, BigDecimal refundedTax, BigDecimal netSubtotal,
			BigDecimal netTax, BigDecimal netPayments, BigDecimal averageOrderValue) {
	}

	/**
	 * Stores the number of orders in each status.
	 */
	public record OrderStatusSummary(int pending, int preparing, int completed, int cancelled, int refunded) {

		public int totalOrders() {
			return pending + preparing + completed + cancelled + refunded;
		}
	}

	/**
	 * Stores calculated sales information for an individual product.
	 */
	public record ProductSales(String productName, int quantitySold, int quantityRefunded, BigDecimal grossRevenue,
			BigDecimal refundedRevenue) {

		public int netQuantity() {
			return quantitySold - quantityRefunded;
		}

		public BigDecimal netRevenue() {
			return grossRevenue.subtract(refundedRevenue);
		}
	}

	/**
	 * Accumulates product sales and refunds during report generation.
	 */
	private static class ProductTotals {

		private int quantitySold;
		private int quantityRefunded;
		private BigDecimal grossRevenue = BigDecimal.ZERO;
		private BigDecimal refundedRevenue = BigDecimal.ZERO;
	}

	/**
	 * Generates a sales summary using payments received and refunds processed
	 * during the selected date range.
	 */
	public SalesSummary generateSalesSummary(LocalDate startDate, LocalDate endDate) throws SQLException {

		List<SavedOrder> orders = orderDAO.getOrdersByDateRange(startDate, endDate);
		List<Refund> refunds = orderDAO.getRefundsByDateRange(startDate, endDate);

		BigDecimal grossSubtotal = BigDecimal.ZERO;
		BigDecimal grossTax = BigDecimal.ZERO;
		BigDecimal grossPayments = BigDecimal.ZERO;

		BigDecimal refundTotal = BigDecimal.ZERO;
		BigDecimal refundedTax = BigDecimal.ZERO;
		BigDecimal refundedSubtotal = BigDecimal.ZERO;

		// Calculate payments using the original saved order amounts.
		for (SavedOrder order : orders) {
			grossSubtotal = grossSubtotal.add(order.subtotal());
			grossTax = grossTax.add(order.taxAmount());
			grossPayments = grossPayments.add(order.totalAmount());
		}

		// Calculate full refunds using the original purchase information.
		for (Refund refund : refunds) {

			SavedOrder originalOrder = orderDAO.getOrderById(refund.orderId());

			if (originalOrder == null) {
				throw new SQLException("Unable to retrieve original refunded order.");
			}

			refundTotal = refundTotal.add(refund.refundAmount());
			refundedTax = refundedTax.add(originalOrder.taxAmount());
			refundedSubtotal = refundedSubtotal.add(originalOrder.subtotal());
		}

		BigDecimal netSubtotal = grossSubtotal.subtract(refundedSubtotal);
		BigDecimal netTax = grossTax.subtract(refundedTax);
		BigDecimal netPayments = grossPayments.subtract(refundTotal);

		// Avoid division by zero when no orders exist.
		BigDecimal averageOrderValue = orders.isEmpty() ? BigDecimal.ZERO
				: grossPayments.divide(BigDecimal.valueOf(orders.size()), 2, RoundingMode.HALF_UP);

		return new SalesSummary(orders.size(), refunds.size(), grossSubtotal, grossTax, grossPayments, refundTotal,
				refundedTax, netSubtotal, netTax, netPayments, averageOrderValue);
	}

	/**
	 * Generates a summary of current order statuses for orders placed within the
	 * selected date range.
	 */
	public OrderStatusSummary generateOrderStatusReport(LocalDate startDate, LocalDate endDate) throws SQLException {

		List<SavedOrder> orders = orderDAO.getOrdersByDateRange(startDate, endDate);

		int pending = 0;
		int preparing = 0;
		int completed = 0;
		int cancelled = 0;
		int refunded = 0;

		for (SavedOrder order : orders) {

			switch (order.status()) {
			case "Pending" -> pending++;
			case "Preparing" -> preparing++;
			case "Completed" -> completed++;
			case "Cancelled" -> cancelled++;
			case "Refunded" -> refunded++;
			default -> throw new SQLException("Unrecognized order status: " + order.status());
			}
		}

		return new OrderStatusSummary(pending, preparing, completed, cancelled, refunded);
	}

	/**
	 * Generates product sales using original purchase prices. Refunds are
	 * calculated using their processing dates.
	 */
	public List<ProductSales> generateProductSalesReport(LocalDate startDate, LocalDate endDate) throws SQLException {

		List<SavedOrder> orders = orderDAO.getOrdersByDateRange(startDate, endDate);
		List<Refund> refunds = orderDAO.getRefundsByDateRange(startDate, endDate);

		// Keep products sorted alphabetically.
		Map<String, ProductTotals> productTotals = new TreeMap<>();

		// Accumulate purchased products.
		for (SavedOrder order : orders) {
			accumulateProductTotals(productTotals, order.orderId(), false);
		}

		// Accumulate products associated with full refunds.
		for (Refund refund : refunds) {
			accumulateProductTotals(productTotals, refund.orderId(), true);
		}

		List<ProductSales> products = new ArrayList<>();

		// Convert accumulated totals into report records.
		for (Map.Entry<String, ProductTotals> entry : productTotals.entrySet()) {

			ProductTotals totals = entry.getValue();

			products.add(new ProductSales(entry.getKey(), totals.quantitySold, totals.quantityRefunded,
					totals.grossRevenue, totals.refundedRevenue));
		}

		return products;
	}

	/**
	 * Accumulates purchased or refunded product quantities and revenue.
	 */
	private void accumulateProductTotals(Map<String, ProductTotals> productTotals, int orderId, boolean refunded)
			throws SQLException {

		for (SavedOrderItem item : orderDAO.getOrderItems(orderId)) {

			ProductTotals totals = productTotals.computeIfAbsent(item.itemName(), _ -> new ProductTotals());

			if (refunded) {
				totals.quantityRefunded += item.quantity();
				totals.refundedRevenue = totals.refundedRevenue.add(item.lineTotal());
			} else {
				totals.quantitySold += item.quantity();
				totals.grossRevenue = totals.grossRevenue.add(item.lineTotal());
			}
		}
	}

	/**
	 * Retrieves historical orders placed within the selected date range.
	 */
	public List<SavedOrder> generateOrderHistoryReport(LocalDate startDate, LocalDate endDate) throws SQLException {

		return orderDAO.getOrdersByDateRange(startDate, endDate);
	}
}
