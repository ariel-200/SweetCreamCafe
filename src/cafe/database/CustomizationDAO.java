package cafe.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import cafe.logging.ApplicationLogger;
import cafe.models.CustomizationOption;

/**
 * Handles database operations related to product customizations. Retrieves
 * available customization options, pricing, and product-specific default recipe
 * quantities.
 */
public class CustomizationDAO {

	/**
	 * Retrieves all active customization options available for the specified menu
	 * item.
	 */
	public List<CustomizationOption> getCustomizationOptions(int menuItemId) throws SQLException {

		List<CustomizationOption> options = new ArrayList<>();

		// Retrieve customization information and default quantities.
		String sql = """
				SELECT c.customization_id,
				       c.customization_type,
				       c.name,
				       c.additional_price,
				       mic.default_quantity
				FROM customization_options c
				INNER JOIN menu_item_customizations mic
				    ON c.customization_id = mic.customization_id
				WHERE mic.menu_item_id = ?
				    AND c.is_active = TRUE
				ORDER BY FIELD(c.customization_type,
				    'Size', 'Temperature', 'Refresher Base',
				    'Milk', 'Sweetness', 'Ice', 'Espresso Shot',
				    'Syrup', 'Cold Foam', 'Drizzle', 'Topping'),
				    c.customization_id
				""";

		// Establish the database connection and prepare the query.
		try (Connection connection = DatabaseConnection.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setInt(1, menuItemId);

			// Execute the query and construct customization objects.
			try (ResultSet results = statement.executeQuery()) {

				while (results.next()) {
					CustomizationOption option = new CustomizationOption(results.getInt("customization_id"),
							results.getString("customization_type"), results.getString("name"),
							results.getBigDecimal("additional_price"), results.getInt("default_quantity"));

					options.add(option);
				}
			}
		}

		// Record the successful retrieval.
		ApplicationLogger.info("Successfully retrieved " + options.size() + " customization options for menu item ID "
				+ menuItemId + ".");

		return options;
	}

	/**
	 * Replaces a product's customization options with the defaults for its
	 * category. Uses the caller's transaction so the product and recipe are saved
	 * together.
	 */
	void replaceCategoryCustomizations(Connection connection, int menuItemId, String category) throws SQLException {

		if (!List.of("Coffee", "Tea", "Refreshers", "Bakery", "Holiday").contains(category)) {
			throw new IllegalArgumentException("Invalid product category.");
		}

		String deleteSql = "DELETE FROM menu_item_customizations WHERE menu_item_id = ?";

		try (PreparedStatement statement = connection.prepareStatement(deleteSql)) {
			statement.setInt(1, menuItemId);
			statement.executeUpdate();
		}

		// Bakery products have no drink customizations.
		if ("Bakery".equals(category)) {
			return;
		}

		String selectSql = """
				SELECT customization_id, customization_type, name
				FROM customization_options
				WHERE is_active = TRUE
				""";

		String insertSql = """
				INSERT INTO menu_item_customizations
				    (menu_item_id, customization_id, default_quantity)
				VALUES (?, ?, ?)
				""";

		List<String> requiredDefaults = new ArrayList<>(List.of("Size", "Temperature", "Sweetness"));

		if ("Refreshers".equals(category)) {
			requiredDefaults.addAll(List.of("Refresher Base", "Ice"));
		} else if ("Holiday".equals(category)) {
			requiredDefaults.add("Milk");
		}

		try (PreparedStatement select = connection.prepareStatement(selectSql);
				PreparedStatement insert = connection.prepareStatement(insertSql)) {

			try (ResultSet results = select.executeQuery()) {

				while (results.next()) {

					String type = results.getString("customization_type");
					String name = results.getString("name");

					if (!isCategoryOption(category, type, name)) {
						continue;
					}

					boolean selected = isCategoryDefault(category, type, name);

					insert.setInt(1, menuItemId);
					insert.setInt(2, results.getInt("customization_id"));
					insert.setInt(3, selected ? 1 : 0);
					insert.addBatch();

					if (selected) {
						requiredDefaults.remove(type);
					}
				}
			}

			if (!requiredDefaults.isEmpty()) {
				throw new SQLException("Missing default customization options: " + requiredDefaults);
			}

			insert.executeBatch();
		}
	}

	/**
	 * Determines which customization options are available to a new product.
	 */
	private boolean isCategoryOption(String category, String type, String name) {

		return switch (type) {
		case "Size", "Milk", "Sweetness", "Ice", "Syrup", "Cold Foam", "Drizzle", "Topping" -> true;
		case "Temperature" -> !"Refreshers".equals(category) || "Iced".equals(name);
		case "Refresher Base" -> "Refreshers".equals(category);
		case "Espresso Shot" -> "Coffee".equals(category) || "Holiday".equals(category);
		default -> false;
		};
	}

	/**
	 * Determines which selections are included in the standard category recipe.
	 */
	private boolean isCategoryDefault(String category, String type, String name) {

		return switch (type) {
		case "Size" -> "Small (12 oz)".equals(name);
		case "Temperature" -> ("Refreshers".equals(category) ? "Iced" : "Hot").equals(name);
		case "Milk" -> "Holiday".equals(category) && "Whole Milk".equals(name);
		case "Refresher Base" -> "Refreshers".equals(category) && "Water".equals(name);
		case "Sweetness" -> "Regular".equals(name);
		case "Ice" -> "Refreshers".equals(category) && "Regular".equals(name);
		default -> false;
		};
	}
}
