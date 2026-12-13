package cafe.models;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Represents a saved customer order retrieved from the database. Preserves
 * original pricing, payment information, and order details.
 */
public record SavedOrder(int orderId, Integer customerId, String customerName, LocalDateTime orderDate,
		LocalDateTime completedAt, String status, BigDecimal subtotal, BigDecimal taxAmount, BigDecimal totalAmount,
		String paymentMethod, BigDecimal amountReceived, BigDecimal changeDue) {

	/**
	 * Determines whether an order is still being processed.
	 */
	public boolean isActive() {
		return status.equals("Pending") || status.equals("Preparing");
	}

	/**
	 * Determines the next valid preparation status.
	 */
	public String getNextStatus() {
		return switch (status) {
		case "Pending" -> "Preparing";
		case "Preparing" -> "Completed";
		default -> null;
		};
	}

	/**
	 * Represents a purchased product and its original pricing and customizations.
	 */
	public record SavedOrderItem(int orderItemId, int menuItemId, String itemName, int quantity, BigDecimal basePrice,
			BigDecimal unitPrice, BigDecimal lineTotal, List<SavedCustomization> customizations) {

		public SavedOrderItem {
			customizations = List.copyOf(customizations);
		}
	}

	/**
	 * Represents a saved customization and its original charge.
	 */
	public record SavedCustomization(String customizationType, String customizationName, int quantity,
			BigDecimal chargedPrice) {
	}

	/**
	 * Represents a full refund associated with a saved order. Preserves the
	 * original refund transaction information.
	 */
	public record Refund(int refundId, int orderId, BigDecimal refundAmount, String refundMethod, String refundReason,
			LocalDateTime refundDate) {
	}

}
