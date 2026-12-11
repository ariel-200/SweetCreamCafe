package cafe.models;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Represents payment information for a customer order. Validates payment
 * amounts and calculates change due.
 */
public class Payment {

	private final String paymentMethod;
	private final BigDecimal totalAmount;
	private final BigDecimal amountReceived;
	private final BigDecimal changeDue;

	/**
	 * Initializes and validates a cash or card payment.
	 */
	public Payment(String paymentMethod, BigDecimal totalAmount, BigDecimal amountReceived) {

		// Validate the payment method.
		if (!"Cash".equals(paymentMethod) && !"Card".equals(paymentMethod)) {
			throw new IllegalArgumentException("Invalid payment method.");
		}

		// Validate the order total.
		if (totalAmount == null || totalAmount.signum() <= 0) {
			throw new IllegalArgumentException("Order total must be greater than zero.");
		}

		// Validate the received payment amount.
		if (amountReceived == null || amountReceived.signum() < 0) {
			throw new IllegalArgumentException("Invalid payment amount.");
		}

		this.paymentMethod = paymentMethod;
		this.totalAmount = totalAmount.setScale(2, RoundingMode.UNNECESSARY);
		this.amountReceived = amountReceived.setScale(2, RoundingMode.UNNECESSARY);

		// Ensure the payment covers the order total.
		if (this.amountReceived.compareTo(this.totalAmount) < 0) {
			throw new IllegalArgumentException("Payment amount is insufficient.");
		}

		// Card payments must match the exact order total.
		if ("Card".equals(paymentMethod) && this.amountReceived.compareTo(this.totalAmount) != 0) {
			throw new IllegalArgumentException("Card payment must match the order total.");
		}

		// Calculate change due to the customer.
		this.changeDue = this.amountReceived.subtract(this.totalAmount);
	}

	// Getter methods provide access to payment information.

	public String getPaymentMethod() {
		return paymentMethod;
	}

	public BigDecimal getTotalAmount() {
		return totalAmount;
	}

	public BigDecimal getAmountReceived() {
		return amountReceived;
	}

	public BigDecimal getChangeDue() {
		return changeDue;
	}
}
