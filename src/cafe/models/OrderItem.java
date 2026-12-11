package cafe.models;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents an individual item within a customer's order. Manages product
 * information, quantity, selected customizations, and item pricing.
 */
public class OrderItem {

	private final MenuItem menuItem;
	private int quantity;
	private final List<SelectedCustomization> customizations;

	/**
	 * Initializes an order item and applies the product's default recipe.
	 */
	public OrderItem(MenuItem menuItem, int quantity, List<CustomizationOption> availableOptions) {

		this.menuItem = menuItem;
		this.customizations = new ArrayList<>();

		setQuantity(quantity);

		// Initialize customization selections using default quantities.
		for (CustomizationOption option : availableOptions) {
			customizations.add(new SelectedCustomization(option, option.getDefaultQuantity()));
		}
	}

	// Getter methods provide access to order item information.

	public MenuItem getMenuItem() {
		return menuItem;
	}

	public int getQuantity() {
		return quantity;
	}

	public List<SelectedCustomization> getCustomizations() {
		return Collections.unmodifiableList(customizations);
	}

	/**
	 * Updates the number of products on this order line.
	 */
	public void setQuantity(int quantity) {
		if (quantity < 1) {
			throw new IllegalArgumentException("Order item quantity must be at least one.");
		}

		this.quantity = quantity;
	}

	/**
	 * Retrieves a customization by its unique identifier.
	 */
	public SelectedCustomization getCustomization(int customizationId) {
		for (SelectedCustomization customization : customizations) {
			if (customization.getOption().getCustomizationId() == customizationId) {
				return customization;
			}
		}

		return null;
	}

	/**
	 * Updates the quantity of an available customization.
	 */
	public void setCustomizationQuantity(int customizationId, int quantity) {

		SelectedCustomization customization = getCustomization(customizationId);

		if (customization == null) {
			throw new IllegalArgumentException("Customization is not available for this product.");
		}

		customization.setQuantity(quantity);
	}

	/**
	 * Restores all customizations to their default recipe quantities.
	 */
	public void resetCustomizations() {
		for (SelectedCustomization customization : customizations) {
			customization.setQuantity(customization.getOption().getDefaultQuantity());
		}
	}

	/**
	 * Calculates the combined customization charge per product.
	 */
	public BigDecimal getCustomizationTotal() {
		BigDecimal total = BigDecimal.ZERO;

		for (SelectedCustomization customization : customizations) {
			total = total.add(customization.getAdditionalCharge());
		}

		return total;
	}

	/**
	 * Calculates the price of one product with its customizations.
	 */
	public BigDecimal getUnitPrice() {
		return menuItem.getBasePrice().add(getCustomizationTotal());
	}

	/**
	 * Calculates the total price for the entire order line.
	 */
	public BigDecimal getLineTotal() {
		return getUnitPrice().multiply(BigDecimal.valueOf(quantity));
	}
}
