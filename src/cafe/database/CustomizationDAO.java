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
}
