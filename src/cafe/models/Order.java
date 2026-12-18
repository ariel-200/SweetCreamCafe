package cafe.models;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a customer's order during the ordering process. Manages customer
 * information, order items, and pricing.
 */
public class Order {

	// Configurable sales tax rate of 8%.
	private static final BigDecimal TAX_RATE = new BigDecimal("0.0800");

	private Customer customer;
	private final List<OrderItem> items;

	/**
	 * Initializes an empty order for a registered customer or guest.
	 */
	public Order(Customer customer) {
		this.customer = customer;
		this.items = new ArrayList<>();
	}

	// Getter methods provide access to order information.

	public Customer getCustomer() {
		return customer;
	}

	public List<OrderItem> getItems() {
		return Collections.unmodifiableList(items);
	}

	public BigDecimal getTaxRate() {
		return TAX_RATE;
	}

	/**
	 * Updates the customer associated with the order. A null customer represents a
	 * guest order.
	 */
	public void setCustomer(Customer customer) {
		this.customer = customer;
	}

	/**
	 * Determines whether the order belongs to a guest.
	 */
	public boolean isGuest() {
		return customer == null;
	}

	/**
	 * Returns the customer's display name.
	 */
	public String getCustomerName() {
		return isGuest() ? "Guest" : customer.getFullName();
	}

	/**
	 * Adds an item to the order.
	 */
	public void addItem(OrderItem item) {
		if (item == null) {
			throw new IllegalArgumentException("Order item cannot be null.");
		}

		items.add(item);
	}

	/**
	 * Replaces an order line with one or more configured items.
	 */
	public void replaceItem(OrderItem original, List<OrderItem> replacements) {

		int index = items.indexOf(original);

		List<OrderItem> newItems = List.copyOf(replacements);

		if (index < 0 || newItems.isEmpty()) {

			throw new IllegalArgumentException("Invalid order item replacement.");
		}

		items.remove(index);
		items.addAll(index, newItems);
	}

	/**
	 * Removes an item from the order.
	 */
	public boolean removeItem(OrderItem item) {
		return items.remove(item);
	}

	/**
	 * Removes all items from the order.
	 */
	public void clearItems() {
		items.clear();
	}

	/**
	 * Determines whether the order contains any items.
	 */
	public boolean isEmpty() {
		return items.isEmpty();
	}

	/**
	 * Returns the total quantity of products in the order.
	 */
	public int getTotalQuantity() {
		int total = 0;

		for (OrderItem item : items) {
			total += item.getQuantity();
		}

		return total;
	}

	/**
	 * Calculates the order subtotal before sales tax.
	 */
	public BigDecimal getSubtotal() {
		BigDecimal subtotal = BigDecimal.ZERO;

		for (OrderItem item : items) {
			subtotal = subtotal.add(item.getLineTotal());
		}

		return subtotal.setScale(2, RoundingMode.HALF_UP);
	}

	/**
	 * Calculates the sales tax for the order.
	 */
	public BigDecimal getTaxAmount() {
		return getSubtotal().multiply(TAX_RATE).setScale(2, RoundingMode.HALF_UP);
	}

	/**
	 * Calculates the final order total including sales tax.
	 */
	public BigDecimal getTotalAmount() {
		return getSubtotal().add(getTaxAmount());
	}
}
