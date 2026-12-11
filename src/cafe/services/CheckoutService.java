package cafe.services;

import java.math.BigDecimal;
import java.sql.SQLException;

import cafe.database.OrderDAO;
import cafe.logging.ApplicationLogger;
import cafe.models.Order;
import cafe.models.Payment;

/**
 * Coordinates payment validation and order checkout. Keeps checkout processing
 * independent of the user interface.
 */
public class CheckoutService {

	private final OrderDAO orderDAO;

	/**
	 * Initializes the checkout service.
	 */
	public CheckoutService() {
		this.orderDAO = new OrderDAO();
	}

	/**
	 * Creates a validated cash payment for an order.
	 */
	public Payment createCashPayment(Order order, BigDecimal amountReceived) {

		validateOrder(order);

		return new Payment("Cash", order.getTotalAmount(), amountReceived);
	}

	/**
	 * Creates a simulated card payment for the exact order total.
	 */
	public Payment createCardPayment(Order order) {

		validateOrder(order);

		return new Payment("Card", order.getTotalAmount(), order.getTotalAmount());
	}

	/**
	 * Processes checkout and saves the order to the database. Returns the generated
	 * order ID.
	 */
	public int checkout(Order order, Payment payment) throws SQLException {

		validateOrder(order);

		// Ensure the payment matches the current order total.
		if (payment == null || payment.getTotalAmount().compareTo(order.getTotalAmount()) != 0) {

			throw new IllegalArgumentException("Payment does not match the current order total.");
		}

		// Save the complete order using a database transaction.
		int orderId = orderDAO.saveOrder(order, payment);

		ApplicationLogger.info("Checkout completed successfully for order ID " + orderId + ".");

		return orderId;
	}

	/**
	 * Validates that an order is eligible for checkout.
	 */
	private void validateOrder(Order order) {

		if (order == null || order.isEmpty()) {

			throw new IllegalArgumentException("Cannot checkout an empty order.");
		}

		if (order.getTotalAmount().signum() <= 0) {

			throw new IllegalArgumentException("Order total must be greater than zero.");
		}
	}
}
