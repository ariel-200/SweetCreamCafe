package cafe.features;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

import cafe.database.MenuItemDAO;
import cafe.logging.ApplicationLogger;
import cafe.models.MenuItem;
import cafe.navigation.ConsoleNav;
import cafe.utils.ConsoleDisplay;
import cafe.utils.ConsoleSelector;
import cafe.utils.ErrorHandler;
import cafe.utils.InputValidator;

/**
 * Manages menu item operations, including viewing, searching, adding, and
 * updating product information, availability, and active status.
 */

public class MenuManagement {

	// Main navigation options for menu management.
	private final ConsoleNav navigation = new ConsoleNav("MENU MANAGEMENT", null, "Return to Main Menu",
			"View Menu Items", "Search Menu Items", "Add Menu Item", "Update Menu Item");

	// Navigation options for editing an existing menu item.
	private final ConsoleNav updateNavigation = new ConsoleNav("UPDATE MENU ITEM", null, "Cancel Changes",
			"Update Product Name", "Update Description", "Update Category", "Update Base Price", "Update Availability",
			"Update Active Status", "Review Changes and Save");

	// Provides access to menu item database operations.
	private final MenuItemDAO menuItemDAO = new MenuItemDAO();

	/**
	 * Handles employee selections within Menu Management.
	 */
	public void start(Scanner scanner) {

		navigation.display();

		String choice;

		do {
			choice = navigation.getSelection(scanner);

			switch (choice) {
			case "1":
				viewMenuItems();
				break;
			case "2":
				searchMenuItems(scanner);
				break;
			case "3":
				addMenuItem(scanner);
				break;
			case "4":
				updateMenuItem(scanner);
				break;
			case "0":
				break;
			}

		} while (!choice.equals("0"));
	}

	/**
	 * Retrieves and displays all cafe menu items. Organizes products by category
	 * and displays pricing, availability, and active status.
	 */
	private void viewMenuItems() {
		try {
			List<MenuItem> menuItems = menuItemDAO.getAllMenuItems();

			// Check whether the database contains any products.
			if (menuItems.isEmpty()) {
				System.out.println("No menu items found.");
				return;
			}

			// Display products grouped by category.
			ConsoleDisplay.displayMenuItems(menuItems, "SWEET CREAM CAFÉ - MENU ITEMS", "Total menu items", true);

		} catch (SQLException e) {
			ErrorHandler.handleDatabaseError("Unable to retrieve menu items.", e);
		}
	}

	/**
	 * Allows employees to search for menu items by name. Validates search input and
	 * displays matching products.
	 */
	private void searchMenuItems(Scanner scanner) {

		// Collect and validate the product search term.
		String searchTerm = InputValidator.getRequiredInput(scanner, "\nEnter product name to search: ", 100);

		try {
			List<MenuItem> menuItems = menuItemDAO.searchMenuItems(searchTerm);

			// Check whether any matching products were found.
			if (menuItems.isEmpty()) {
				System.out.println("No matching menu items found.");
				return;
			}

			// Display matching products without category grouping.
			ConsoleDisplay.displayMenuItems(menuItems, "SWEET CREAM CAFÉ - SEARCH RESULTS", "Matching menu items",
					false);

		} catch (SQLException e) {
			ErrorHandler.handleDatabaseError("Unable to search menu items.", e);
		}
	}

	/**
	 * Allows employees to add a new product to the menu. Validates product
	 * information, prevents duplicate names, and requires confirmation before
	 * saving to the database.
	 */
	private void addMenuItem(Scanner scanner) {
		ConsoleDisplay.printHeading("ADD MENU ITEM", 40);

		try {
			// Collect and validate a unique product name.
			String name = getUniqueProductName(scanner, null);

			// Collect and validate the remaining product information.
			String description = InputValidator.getRequiredInput(scanner, "Enter product description: ", 255);

			String category = ConsoleSelector.selectCategory(scanner);

			BigDecimal basePrice = InputValidator.getMonetaryAmount(scanner, "Enter base price: ", BigDecimal.ZERO,
					new BigDecimal("9999.99"));

			// Display product information for employee review.
			ConsoleDisplay.printHeading("REVIEW NEW MENU ITEM", 40);

			ConsoleDisplay.displayMenuItemDetails(name, description, category, basePrice, true, true);

			ConsoleDisplay.printDivider("=", 40);

			// Require confirmation before inserting the product.
			if (!InputValidator.confirmAction(scanner, "Confirm new menu item (Y/N): ")) {

				ApplicationLogger.info("Menu item addition cancelled.");
				System.out.println("\nMenu item addition cancelled.");
				return;
			}

			// Save the new product to the database.
			if (menuItemDAO.addMenuItem(name, description, category, basePrice)) {

				System.out.println("\nMenu item added successfully.");
			} else {
				System.out.println("\nUnable to add menu item.");
			}

		} catch (SQLException e) {
			ErrorHandler.handleDatabaseError("Unable to add menu item.", e);
		}
	}

	/**
	 * Allows employees to select an existing menu item and modify its product
	 * information before saving.
	 */
	private void updateMenuItem(Scanner scanner) {

		try {
			// Select an existing product.
			MenuItem item = ConsoleSelector.selectMenuItem(scanner, menuItemDAO);

			if (item == null) {
				ApplicationLogger.info("Menu item update cancelled.");
				System.out.println("\nMenu item update cancelled.");
				return;
			}

			// Display the selected product's current information.
			ConsoleDisplay.printHeading("CURRENT PRODUCT DETAILS", 40);
			System.out.println("Product ID: " + item.getMenuItemId());
			ConsoleDisplay.displayMenuItemDetails(item);
			ConsoleDisplay.printDivider("=", 40);

			// Store editable product information separately
			// to preserve the original database values.
			String name = item.getName();
			String description = item.getDescription();
			String category = item.getCategory();
			BigDecimal basePrice = item.getBasePrice();
			boolean available = item.isAvailable();
			boolean active = item.isActive();

			// Display the available editing options.
			updateNavigation.display();

			String choice;

			do {
				choice = updateNavigation.getSelection(scanner);

				switch (choice) {
				case "1":
					ConsoleDisplay.printHeading("UPDATE PRODUCT NAME", 40);
					System.out.println("Current name: " + name);

					name = getUniqueProductName(scanner, item.getMenuItemId());

					System.out.println("Pending name: " + name);
					break;

				case "2":
					ConsoleDisplay.printHeading("UPDATE DESCRIPTION", 40);
					System.out.println("Current description: " + description);

					description = InputValidator.getRequiredInput(scanner, "Enter new description: ", 255);

					System.out.println("Pending description: " + description);
					break;

				case "3":
					ConsoleDisplay.printHeading("UPDATE CATEGORY", 40);
					System.out.println("Current category: " + category);

					category = ConsoleSelector.selectCategory(scanner);

					System.out.println("Pending category: " + category);
					break;

				case "4":
					ConsoleDisplay.printHeading("UPDATE BASE PRICE", 40);
					System.out.printf("Current base price: $%.2f%n", basePrice);

					basePrice = InputValidator.getMonetaryAmount(scanner, "Enter new base price: ", BigDecimal.ZERO,
							new BigDecimal("9999.99"));

					System.out.printf("Pending base price: $%.2f%n", basePrice);
					break;
				case "5":
					ConsoleDisplay.printHeading("UPDATE AVAILABILITY", 40);
					System.out.println("Current availability: " + (available ? "Available" : "Unavailable"));

					System.out.println("\n1. Available");
					System.out.println("2. Unavailable");

					available = InputValidator.getIntegerInput(scanner, "Enter availability selection: ", 1, 2) == 1;

					System.out.println("Pending availability: " + (available ? "Available" : "Unavailable"));
					break;

				case "6":
					ConsoleDisplay.printHeading("UPDATE ACTIVE STATUS", 40);
					System.out.println("Current status: " + (active ? "Active" : "Inactive"));

					System.out.println("\n1. Active");
					System.out.println("2. Inactive");

					active = InputValidator.getIntegerInput(scanner, "Enter status selection: ", 1, 2) == 1;

					System.out.println("Pending status: " + (active ? "Active" : "Inactive"));
					break;

				case "7":
					if (reviewAndSaveMenuItem(scanner, item, name, description, category, basePrice, available,
							active)) {
						return;
					}
					break;
				case "0":
					ApplicationLogger.info("Menu item update cancelled.");
					System.out.println("\nMenu item update cancelled.");
					break;
				}

			} while (!choice.equals("0"));

		} catch (SQLException e) {
			ErrorHandler.handleDatabaseError("Unable to update menu item.", e);
		}
	}

	/**
	 * Reviews pending product changes and saves confirmed modifications to the
	 * database. Returns true when the update is successfully saved.
	 */
	private boolean reviewAndSaveMenuItem(Scanner scanner, MenuItem item, String name, String description,
			String category, BigDecimal basePrice, boolean available, boolean active) throws SQLException {

		// Identify which product fields have changed.
		String updatedName = InputValidator.getChangedValue(item.getName(), name);

		String updatedDescription = InputValidator.getChangedValue(item.getDescription(), description);

		String updatedCategory = InputValidator.getChangedValue(item.getCategory(), category);

		BigDecimal updatedPrice = InputValidator.getChangedValue(item.getBasePrice(), basePrice);

		Boolean updatedAvailability = InputValidator.getChangedValue(item.isAvailable(), available);

		Boolean updatedStatus = InputValidator.getChangedValue(item.isActive(), active);

		// Prevent unnecessary database updates.
		if (updatedName == null && updatedDescription == null && updatedCategory == null && updatedPrice == null
				&& updatedAvailability == null && updatedStatus == null) {

			System.out.println("\nNo changes have been made.");
			return false;
		}

		// Display the proposed product information.
		ConsoleDisplay.printHeading("REVIEW PRODUCT CHANGES", 40);
		System.out.println("Product ID: " + item.getMenuItemId());

		ConsoleDisplay.displayMenuItemDetails(name, description, category, basePrice, available, active);

		ConsoleDisplay.printDivider("=", 40);

		if (updatedCategory != null) {
			System.out.println(
					"Changing the category will reset the product's customization options and default recipe.");
		}

		// Require confirmation before saving changes.
		if (!InputValidator.confirmAction(scanner, "Save product changes (Y/N): ")) {

			ApplicationLogger.info("Menu item update not confirmed.");
			System.out.println("\nChanges have not been saved.");
			return false;
		}

		// Update only the modified product fields.
		if (menuItemDAO.updateMenuItem(item.getMenuItemId(), updatedName, updatedDescription, updatedCategory,
				updatedPrice, updatedAvailability, updatedStatus)) {

			System.out.println("\nMenu item updated successfully.");
			return true;
		}

		System.out.println("\nUnable to update menu item.");
		return false;
	}

	/**
	 * Collects and validates a unique product name. Optionally excludes an existing
	 * product when checking for duplicate names during an update.
	 */
	private String getUniqueProductName(Scanner scanner, Integer excludedId) throws SQLException {

		while (true) {
			String name = InputValidator.getRequiredInput(scanner, "Enter product name: ", 100);

			// Verify that another product does not use this name.
			if (!menuItemDAO.menuItemExists(name, excludedId)) {
				return name;
			}

			ApplicationLogger.warning("Duplicate menu item name entered.");
			System.out.println("A menu item with this name already exists.");
			System.out.println("Please enter a different product name.");
		}
	}

}
