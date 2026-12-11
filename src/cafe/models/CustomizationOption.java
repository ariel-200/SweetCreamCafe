package cafe.models;

import java.math.BigDecimal;

/**
 * Represents a customization option available for a menu item. Stores
 * customization information, additional pricing, and the quantity included in
 * the product's default recipe.
 */
public class CustomizationOption {

	private final int customizationId;
	private final String customizationType;
	private final String name;
	private final BigDecimal additionalPrice;
	private final int defaultQuantity;

	/**
	 * Initializes a customization option with its information and product-specific
	 * default quantity.
	 */
	public CustomizationOption(int customizationId, String customizationType, String name, BigDecimal additionalPrice,
			int defaultQuantity) {

		this.customizationId = customizationId;
		this.customizationType = customizationType;
		this.name = name;
		this.additionalPrice = additionalPrice;
		this.defaultQuantity = defaultQuantity;
	}

	// Getter methods provide access to customization information.

	public int getCustomizationId() {
		return customizationId;
	}

	public String getCustomizationType() {
		return customizationType;
	}

	public String getName() {
		return name;
	}

	public BigDecimal getAdditionalPrice() {
		return additionalPrice;
	}

	public int getDefaultQuantity() {
		return defaultQuantity;
	}
}
