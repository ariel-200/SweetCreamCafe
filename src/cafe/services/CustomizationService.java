package cafe.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import cafe.models.OrderItem;
import cafe.models.SelectedCustomization;

/**
 * Manages product customization rules and dependent selections. Keeps
 * customization logic independent of the user interface.
 */
public class CustomizationService {

	// Customization types that allow only one selected option.
	private static final Set<String> SINGLE_SELECTION_TYPES = Set.of("Size", "Temperature", "Refresher Base", "Milk",
			"Sweetness", "Ice");

	// Customization types that support adjustable quantities.
	private static final Set<String> QUANTITY_BASED_TYPES = Set.of("Espresso Shot", "Syrup");

	// Optional customizations that can be added or removed.
	private static final Set<String> TOGGLE_SELECTION_TYPES = Set.of("Cold Foam", "Drizzle", "Topping");

	/**
	 * Retrieves customization options that are currently applicable to an order
	 * item.
	 */
	public List<SelectedCustomization> getApplicableCustomizations(OrderItem item) {

		List<SelectedCustomization> options = new ArrayList<>();

		for (SelectedCustomization customization : item.getCustomizations()) {

			if (isApplicable(item, customization)) {
				options.add(customization);
			}
		}

		return options;
	}

	/**
	 * Retrieves applicable customization categories without returning duplicate
	 * category names.
	 */
	public List<String> getCustomizationTypes(OrderItem item) {

		List<String> types = new ArrayList<>();

		for (SelectedCustomization customization : getApplicableCustomizations(item)) {

			String type = customization.getOption().getCustomizationType();

			if (!types.contains(type)) {
				types.add(type);
			}
		}

		return types;
	}

	/**
	 * Retrieves applicable customization options belonging to a specific category.
	 */
	public List<SelectedCustomization> getOptionsByType(OrderItem item, String type) {

		List<SelectedCustomization> options = new ArrayList<>();

		for (SelectedCustomization customization : getApplicableCustomizations(item)) {

			if (type.equals(customization.getOption().getCustomizationType())) {
				options.add(customization);
			}
		}

		return options;
	}

	/**
	 * Formats the current recipe for the graphical order and cart.
	 */
	public String getRecipeSummary(OrderItem item) {

		List<String> parts = new ArrayList<>();

		for (String type : getCustomizationTypes(item)) {

			List<SelectedCustomization> options = getOptionsByType(item, type);

			for (SelectedCustomization selection : options) {

				String name = selection.getOption().getName();

				name = switch (type) {
				case "Refresher Base" -> name + " Base";
				case "Sweetness" -> "None".equals(name) ? "No Sweetness" : name + " Sweetness";
				case "Ice" -> "None".equals(name) ? "No Ice" : name + " Ice";
				case "Syrup", "Cold Foam", "Drizzle" -> name + " " + type;
				default -> name;
				};

				if (selection.getQuantity() > 0) {

					parts.add(name + (isQuantityBasedType(type) ? " x" + selection.getQuantity() : ""));

				} else if (selection.getOption().getDefaultQuantity() > 0
						&& (isQuantityBasedType(type) || isToggleSelectionType(type))) {

					parts.add("No " + name);
				}
			}

			if ("Milk".equals(type) && options.stream().noneMatch(option -> option.getQuantity() > 0)) {

				parts.add("No Milk");
			}
		}

		return String.join(" · ", parts);
	}

	/**
	 * Determines whether a customization type permits only one selected option.
	 */
	public boolean isSingleSelectionType(String type) {
		return SINGLE_SELECTION_TYPES.contains(type);
	}

	/**
	 * Determines whether a customization type supports adjustable quantities.
	 */
	public boolean isQuantityBasedType(String type) {
		return QUANTITY_BASED_TYPES.contains(type);
	}

	/**
	 * Determines whether a customization can be added or removed without specifying
	 * a quantity.
	 */
	public boolean isToggleSelectionType(String type) {
		return TOGGLE_SELECTION_TYPES.contains(type);
	}

	/**
	 * Determines whether a customization is applicable based on the item's current
	 * selections.
	 */
	public boolean isApplicable(OrderItem item, SelectedCustomization customization) {

		String type = customization.getOption().getCustomizationType();

		// Ice and cold foam are available only for iced drinks.
		if ("Ice".equals(type) || "Cold Foam".equals(type)) {
			return hasSelection(item, "Temperature", "Iced");
		}

		// Refreshers allow milk only when using a milk base.
		if ("Milk".equals(type) && isRefresher(item)) {
			return hasSelection(item, "Refresher Base", "Milk");
		}

		return true;
	}

	/**
	 * Updates a customization and applies any dependent rules.
	 */
	public void updateCustomization(OrderItem item, int customizationId, int quantity) {

		SelectedCustomization customization = item.getCustomization(customizationId);

		// Validate the requested customization.
		if (customization == null) {
			throw new IllegalArgumentException("Customization is not available for this product.");
		}

		if (quantity < 0) {
			throw new IllegalArgumentException("Customization quantity cannot be negative.");
		}

		if (!isApplicable(item, customization)) {
			throw new IllegalArgumentException("Customization is not applicable to this drink.");
		}

		String type = customization.getOption().getCustomizationType();

		// Validate quantity-based customizations.
		if (isQuantityBasedType(type) && quantity > 10) {
			throw new IllegalArgumentException("Customization quantity must be between 0 and 10.");
		}

		// Optional toppings can only be added or removed.
		if (isToggleSelectionType(type) && quantity > 1) {
			throw new IllegalArgumentException(type + " can only be added or removed.");
		}

		// Apply mutually exclusive customization selections.
		if (isSingleSelectionType(type)) {

			if (quantity > 1) {
				throw new IllegalArgumentException("Only one selection is allowed for " + type + ".");
			}

			if (quantity == 0 && isRequiredSelection(item, type)) {
				throw new IllegalArgumentException("A selection is required for " + type + ".");
			}

			if (quantity == 1) {
				clearType(item, type);
			}
		}

		item.setCustomizationQuantity(customizationId, quantity);

		// Update customizations affected by the new selection.
		applyDependentRules(item);
	}

	/**
	 * Adds or removes an optional customization based on its current selection.
	 */
	public void toggleCustomization(OrderItem item, int customizationId) {

		SelectedCustomization customization = item.getCustomization(customizationId);

		if (customization == null) {
			throw new IllegalArgumentException("Customization is not available for this product.");
		}

		String type = customization.getOption().getCustomizationType();

		if (!isToggleSelectionType(type)) {
			throw new IllegalArgumentException("This customization does not support add/remove selection.");
		}

		int quantity = customization.getQuantity() > 0 ? 0 : 1;

		// Reuse the existing validation and dependent rules.
		updateCustomization(item, customizationId, quantity);
	}

	/**
	 * Determines whether a customization type requires a selection.
	 */
	private boolean isRequiredSelection(OrderItem item, String type) {

		if ("Milk".equals(type)) {
			return isRefresher(item) && hasSelection(item, "Refresher Base", "Milk");
		}

		return isSingleSelectionType(type);
	}

	/**
	 * Applies rules for temperature and refresher base selections.
	 */
	public void applyDependentRules(OrderItem item) {

		// Remove ice and cold foam from hot drinks.
		if (hasSelection(item, "Temperature", "Hot")) {

			clearType(item, "Ice");
			clearType(item, "Cold Foam");

		} else if (hasSelection(item, "Temperature", "Iced")) {

			// Apply regular ice if no ice option is selected.
			if (!hasTypeSelection(item, "Ice")) {
				selectOption(item, "Ice", "Regular");
			}
		}

		// Manage milk selections for refreshers.
		if (isRefresher(item)) {

			if (hasSelection(item, "Refresher Base", "Milk")) {

				// Apply whole milk unless another milk is selected.
				if (!hasTypeSelection(item, "Milk")) {
					selectOption(item, "Milk", "Whole Milk");
				}

			} else {
				clearType(item, "Milk");
			}
		}
	}

	/**
	 * Restores the item's original recipe and dependent selections.
	 */
	public void resetCustomizations(OrderItem item) {
		item.resetCustomizations();
		applyDependentRules(item);
	}

	/**
	 * Determines whether an order item is a refresher.
	 */
	private boolean isRefresher(OrderItem item) {
		return "Refreshers".equals(item.getMenuItem().getCategory());
	}

	/**
	 * Determines whether a specific customization is selected.
	 */
	private boolean hasSelection(OrderItem item, String type, String name) {

		for (SelectedCustomization customization : item.getCustomizations()) {

			if (type.equals(customization.getOption().getCustomizationType())
					&& name.equals(customization.getOption().getName()) && customization.getQuantity() > 0) {

				return true;
			}
		}

		return false;
	}

	/**
	 * Determines whether any option of a customization type is currently selected.
	 */
	private boolean hasTypeSelection(OrderItem item, String type) {

		for (SelectedCustomization customization : item.getCustomizations()) {

			if (type.equals(customization.getOption().getCustomizationType()) && customization.getQuantity() > 0) {

				return true;
			}
		}

		return false;
	}

	/**
	 * Clears all selections belonging to a customization type.
	 */
	private void clearType(OrderItem item, String type) {

		for (SelectedCustomization customization : item.getCustomizations()) {

			if (type.equals(customization.getOption().getCustomizationType())) {

				customization.setQuantity(0);
			}
		}
	}

	/**
	 * Selects an available option using its type and name.
	 */
	private void selectOption(OrderItem item, String type, String name) {

		for (SelectedCustomization customization : item.getCustomizations()) {

			if (type.equals(customization.getOption().getCustomizationType())
					&& name.equals(customization.getOption().getName())) {

				clearType(item, type);
				customization.setQuantity(1);
				return;
			}
		}
	}
}
