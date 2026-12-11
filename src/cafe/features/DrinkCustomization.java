package cafe.features;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import cafe.models.OrderItem;
import cafe.models.SelectedCustomization;
import cafe.navigation.ConsoleNav;
import cafe.services.CustomizationService;
import cafe.utils.ConsoleDisplay;
import cafe.utils.InputValidator;

/**
 * Manages the console interface for customizing beverages and displaying their
 * current recipes and pricing.
 */
public class DrinkCustomization {

	private final Scanner scanner;
	private final CustomizationService customizationService = new CustomizationService();

	public DrinkCustomization(Scanner scanner) {

		this.scanner = scanner;
	}

	/**
	 * Displays applicable customization categories and allows the employee to
	 * modify or reset the current recipe.
	 */
	public void customizeDrink(OrderItem item) {

		customizationService.applyDependentRules(item);

		if (item.getCustomizations().isEmpty()) {
			return;
		}

		while (true) {

			displayCurrentRecipe(item);

			List<String> types = customizationService.getCustomizationTypes(item);

			// Build navigation options from applicable customization categories.
			List<String> menuOptions = new ArrayList<>(types);
			menuOptions.add("Reset to Default Recipe");

			ConsoleNav customizationNavigation = new ConsoleNav("CUSTOMIZATION MENU", null, "Finish Customizing",
					menuOptions.toArray(new String[0]));

			customizationNavigation.display();

			int choice = Integer.parseInt(customizationNavigation.getSelection(scanner));

			if (choice == 0) {
				return;
			}

			if (choice == menuOptions.size()) {

				if (InputValidator.confirmAction(scanner, "Reset to default recipe (Y/N): ")) {

					customizationService.resetCustomizations(item);

					System.out.println("Default recipe restored.");
				}

			} else {

				customizeType(item, types.get(choice - 1));
			}
		}
	}

	/**
	 * Displays available options for a selected customization category and applies
	 * the appropriate selection method.
	 */
	private void customizeType(OrderItem item, String type) {

		while (true) {

			List<SelectedCustomization> options = customizationService.getOptionsByType(item, type);

			if (options.isEmpty()) {
				return;
			}

			// Skip unnecessary option selection for a single quantity-based ingredient.
			if (customizationService.isQuantityBasedType(type) && options.size() == 1) {

				ConsoleDisplay.printHeading(type.toUpperCase(), 40);

				updateQuantity(item, options.get(0));
				return;
			}

			// Generate menu labels using current ingredient selections.
			String[] menuOptions = new String[options.size()];

			for (int i = 0; i < options.size(); i++) {

				menuOptions[i] = getCustomizationLabel(options.get(i));
			}

			ConsoleNav optionNavigation = new ConsoleNav(type.toUpperCase(), null, "Back to Customization Menu",
					menuOptions);

			optionNavigation.display();

			int choice = Integer.parseInt(optionNavigation.getSelection(scanner));

			if (choice == 0) {
				return;
			}

			SelectedCustomization selected = options.get(choice - 1);

			if (customizationService.isSingleSelectionType(type)) {

				updateSingleSelection(item, selected);
				return;

			} else if (customizationService.isToggleSelectionType(type)) {

				toggleSelection(item, selected);

			} else if (customizationService.isQuantityBasedType(type)) {

				updateQuantity(item, selected);
			}
		}
	}

	/**
	 * Builds a descriptive menu label containing the ingredient name, selection
	 * status, included quantity, and additional pricing.
	 */
	private String getCustomizationLabel(SelectedCustomization customization) {

		String type = customization.getOption().getCustomizationType();
		String name = customization.getOption().getName();

		int quantity = customization.getQuantity();
		int defaultQuantity = customization.getOption().getDefaultQuantity();

		StringBuilder label = new StringBuilder();

		if (customizationService.isToggleSelectionType(type)) {

			label.append(quantity > 0 ? "Remove " : "Add ");
			label.append(name);

			if (defaultQuantity > 0) {

				label.append(" [Included]");
			}

		} else {

			label.append(name);

			if (customizationService.isQuantityBasedType(type)) {

				label.append(" | Included: ").append(defaultQuantity);
				label.append(" | Selected: ").append(quantity);

			} else {

				label.append(quantity > 0 ? " [Selected]" : " [Not Selected]");

				if (defaultQuantity > 0) {

					label.append(" [Included]");
				}
			}
		}

		if (customization.getOption().getAdditionalPrice().signum() > 0) {

			label.append(String.format(" | Extra: $%.2f", customization.getOption().getAdditionalPrice()));

		} else {

			label.append(" | No Extra Charge");
		}

		return label.toString();
	}

	/**
	 * Updates a single-selection customization category. Optional milk selections
	 * may also be removed.
	 */
	private void updateSingleSelection(OrderItem item, SelectedCustomization customization) {

		String type = customization.getOption().getCustomizationType();

		int quantity = 1;

		// Milk may be removed from beverages other than refreshers.
		if ("Milk".equals(type) && customization.getQuantity() > 0
				&& !"Refreshers".equals(item.getMenuItem().getCategory())) {

			if (InputValidator.confirmAction(scanner, "Remove selected milk (Y/N): ")) {

				quantity = 0;
			}
		}

		updateSelection(item, customization, quantity);
	}

	/**
	 * Displays ingredient pricing and collects the requested total quantity for
	 * quantity-based customizations.
	 */
	private void updateQuantity(OrderItem item, SelectedCustomization customization) {

		System.out.println("\n" + customization.getOption().getName());

		System.out.println("Included Quantity: " + customization.getOption().getDefaultQuantity());
		System.out.println("Current Quantity: " + customization.getQuantity());

		System.out.printf("Price per Extra: $%.2f%n", customization.getOption().getAdditionalPrice());

		ConsoleDisplay.printDivider("-", 40);

		int quantity = InputValidator.getIntegerInput(scanner, "Enter total quantity (0-10): ", 0, 10);

		updateSelection(item, customization, quantity);
	}

	/**
	 * Adds or removes an optional ingredient without requiring a quantity
	 * selection.
	 */
	private void toggleSelection(OrderItem item, SelectedCustomization customization) {

		boolean wasSelected = customization.getQuantity() > 0;

		try {

			customizationService.toggleCustomization(item, customization.getOption().getCustomizationId());

			System.out.println(customization.getOption().getName() + (wasSelected ? " removed." : " added."));

		} catch (IllegalArgumentException e) {

			System.out.println(e.getMessage());
		}
	}

	/**
	 * Applies a customization selection through the service layer.
	 */
	private void updateSelection(OrderItem item, SelectedCustomization customization, int quantity) {

		try {

			customizationService.updateCustomization(item, customization.getOption().getCustomizationId(), quantity);

			System.out.println("Customization updated.");

		} catch (IllegalArgumentException e) {

			System.out.println(e.getMessage());
		}
	}

	/**
	 * Displays the current recipe and updated item pricing.
	 */
	public void displayCurrentRecipe(OrderItem item) {

		ConsoleDisplay.printHeading(item.getMenuItem().getName().toUpperCase(), 40);

		System.out.println("Quantity: " + item.getQuantity());
		System.out.println("\nCurrent Recipe:");

		ConsoleDisplay.displaySelectedCustomizations(item, "  ", true);

		ConsoleDisplay.printDivider("-", 40);

		System.out.printf("Base Price:       $%.2f%n", item.getMenuItem().getBasePrice());
		System.out.printf("Customizations:   $%.2f%n", item.getCustomizationTotal());
		System.out.printf("Unit Price:       $%.2f%n", item.getUnitPrice());
		System.out.printf("Line Total:       $%.2f%n", item.getLineTotal());
	}
}
