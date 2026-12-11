package cafe.models;

import java.math.BigDecimal;

/**
 * Represents a customization selected for an order item. Stores the selected
 * option and its requested quantity.
 */
public class SelectedCustomization {

	private final CustomizationOption option;
	private int quantity;

	/**
	 * Initializes a selected customization.
	 */
	public SelectedCustomization(CustomizationOption option, int quantity) {
		this.option = option;
		setQuantity(quantity);
	}

	// Getter methods provide access to customization information.

	public CustomizationOption getOption() {
		return option;
	}

	public int getQuantity() {
		return quantity;
	}

	/**
	 * Updates the selected quantity. A quantity of zero represents a removed
	 * customization.
	 */
	public void setQuantity(int quantity) {
		if (quantity < 0) {
			throw new IllegalArgumentException("Customization quantity cannot be negative.");
		}

		this.quantity = quantity;
	}

	/**
	 * Calculates the additional charge for quantities exceeding the product's
	 * included default quantity.
	 */
	public BigDecimal getAdditionalCharge() {
		int chargeableQuantity = Math.max(0, quantity - option.getDefaultQuantity());

		return option.getAdditionalPrice().multiply(BigDecimal.valueOf(chargeableQuantity));
	}
}
