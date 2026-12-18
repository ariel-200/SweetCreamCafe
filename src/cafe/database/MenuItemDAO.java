package cafe.database;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import cafe.logging.ApplicationLogger;
import cafe.models.MenuItem;

/**
 * Handles database operations related to cafe menu items. Separates SQL
 * operations from the application's user interface.
 */
public class MenuItemDAO {

	/**
	 * Retrieves menu items using optional search filters. Null parameters are
	 * ignored, allowing employees to retrieve all products or search using multiple
	 * criteria.
	 */

	private final CustomizationDAO customizationDAO = new CustomizationDAO();

	public List<MenuItem> getMenuItems(String name, Integer menuItemId, String category, Boolean available,
			Boolean active) throws SQLException {

		List<MenuItem> menuItems = new ArrayList<>();

		// Establish the base query and parameter collection.
		StringBuilder sql = new StringBuilder("SELECT * FROM menu_items WHERE 1 = 1");

		List<Object> parameters = new ArrayList<>();

		// Apply the provided search filters.
		if (name != null) {
			sql.append(" AND name LIKE ?");
			parameters.add("%" + name + "%");
		}

		if (menuItemId != null) {
			sql.append(" AND menu_item_id = ?");
			parameters.add(menuItemId);
		}

		if (category != null) {
			sql.append(" AND category = ?");
			parameters.add(category);
		}

		if (available != null) {
			sql.append(" AND is_available = ?");
			parameters.add(available);
		}

		if (active != null) {
			sql.append(" AND is_active = ?");
			parameters.add(active);
		}

		// Maintain the cafe's preferred category and product order.
		sql.append(" ORDER BY FIELD(category, 'Coffee', 'Tea', " + "'Refreshers', 'Bakery', 'Holiday'), menu_item_id");

		// Establish the database connection and prepare the query.
		try (Connection connection = DatabaseConnection.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql.toString())) {

			// Assign each parameter to its corresponding placeholder.
			for (int i = 0; i < parameters.size(); i++) {
				statement.setObject(i + 1, parameters.get(i));
			}

			// Execute the query and construct menu item objects.
			try (ResultSet results = statement.executeQuery()) {

				while (results.next()) {
					MenuItem item = new MenuItem(results.getInt("menu_item_id"), results.getString("name"),
							results.getString("description"), results.getString("category"),
							results.getBigDecimal("base_price"), results.getBoolean("is_available"),
							results.getBoolean("is_active"));

					menuItems.add(item);
				}
			}
		}

		// Record the successful retrieval.
		ApplicationLogger.info("Successfully retrieved " + menuItems.size() + " menu items from the database.");

		return menuItems;
	}

	/**
	 * Retrieves all menu items from the database.
	 */
	public List<MenuItem> getAllMenuItems() throws SQLException {
		return getMenuItems(null, null, null, null, null);
	}

	/**
	 * Retrieves menu items by full or partial product name.
	 */
	public List<MenuItem> searchMenuItems(String searchTerm) throws SQLException {
		return getMenuItems(searchTerm, null, null, null, null);
	}

	/**
	 * Retrieves an individual menu item by its unique ID. Returns null if the
	 * requested product does not exist.
	 */
	public MenuItem getMenuItemById(int menuItemId) throws SQLException {
		List<MenuItem> menuItems = getMenuItems(null, menuItemId, null, null, null);

		return menuItems.isEmpty() ? null : menuItems.get(0);
	}

	/**
	 * Checks whether a product name already exists, optionally excluding a specific
	 * menu item.
	 */
	public boolean menuItemExists(String name, Integer excludedId) throws SQLException {

		StringBuilder sql = new StringBuilder("SELECT 1 FROM menu_items WHERE LOWER(name) = LOWER(?)");

		// Exclude the current product when updating an existing item.
		if (excludedId != null) {
			sql.append(" AND menu_item_id <> ?");
		}

		try (Connection connection = DatabaseConnection.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql.toString())) {

			statement.setString(1, name);

			if (excludedId != null) {
				statement.setInt(2, excludedId);
			}

			try (ResultSet results = statement.executeQuery()) {
				return results.next();
			}
		}
	}

	/**
	 * Checks whether a product name already exists without excluding any menu
	 * items.
	 */
	public boolean menuItemExists(String name) throws SQLException {
		return menuItemExists(name, null);
	}

	/**
	 * Adds a new menu item and its category recipe in one transaction. New products
	 * are available and active by default.
	 */
	public boolean addMenuItem(String name, String description, String category, BigDecimal basePrice)
			throws SQLException {

		String sql = "INSERT INTO menu_items (name, description, category, base_price) VALUES (?, ?, ?, ?)";

		try (Connection connection = DatabaseConnection.getConnection()) {

			connection.setAutoCommit(false);

			try {

				int menuItemId;

				try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

					statement.setString(1, name);
					statement.setString(2, description);
					statement.setString(3, category);
					statement.setBigDecimal(4, basePrice);

					if (statement.executeUpdate() == 0) {
						connection.rollback();
						return false;
					}

					try (ResultSet keys = statement.getGeneratedKeys()) {

						if (!keys.next()) {
							throw new SQLException("Unable to retrieve the new product ID.");
						}

						menuItemId = keys.getInt(1);
					}
				}

				customizationDAO.replaceCategoryCustomizations(connection, menuItemId, category);

				connection.commit();

				ApplicationLogger.info("New menu item added successfully: " + name + ".");
				return true;

			} catch (SQLException | RuntimeException exception) {
				rollbackTransaction(connection, exception);
				throw exception;
			}
		}
	}

	/**
	 * Updates an existing menu item using optional parameters. Null parameters
	 * leave the corresponding database fields unchanged.
	 */
	public boolean updateMenuItem(int menuItemId, String name, String description, String category,
			BigDecimal basePrice, Boolean available, Boolean active) throws SQLException {

		List<String> updates = new ArrayList<>();
		List<Object> parameters = new ArrayList<>();

		// Include only the fields being updated.
		if (name != null) {
			updates.add("name = ?");
			parameters.add(name);
		}

		if (description != null) {
			updates.add("description = ?");
			parameters.add(description);
		}

		if (category != null) {
			updates.add("category = ?");
			parameters.add(category);
		}

		if (basePrice != null) {
			updates.add("base_price = ?");
			parameters.add(basePrice);
		}

		if (available != null) {
			updates.add("is_available = ?");
			parameters.add(available);
		}

		if (active != null) {
			updates.add("is_active = ?");
			parameters.add(active);
		}

		// Prevent execution when no updates were provided.
		if (updates.isEmpty()) {
			ApplicationLogger.warning("No menu item updates provided.");
			return false;
		}

		// Construct the update query and identify the target product.
		String sql = "UPDATE menu_items SET " + String.join(", ", updates) + " WHERE menu_item_id = ?";

		parameters.add(menuItemId);

		try (Connection connection = DatabaseConnection.getConnection()) {

			connection.setAutoCommit(false);

			try {

				// Preserve existing recipes unless the category actually changes.
				boolean categoryChanged = category != null
						&& !category.equals(getCurrentCategory(connection, menuItemId));

				int rowsUpdated;

				try (PreparedStatement statement = connection.prepareStatement(sql)) {

					for (int i = 0; i < parameters.size(); i++) {
						statement.setObject(i + 1, parameters.get(i));
					}

					rowsUpdated = statement.executeUpdate();
				}

				if (rowsUpdated == 0) {
					connection.rollback();
					ApplicationLogger.warning("Menu item update affected no rows. ID: " + menuItemId);
					return false;
				}

				if (categoryChanged) {
					customizationDAO.replaceCategoryCustomizations(connection, menuItemId, category);
				}

				connection.commit();

				ApplicationLogger.info("Menu item ID " + menuItemId + " updated successfully.");
				return true;

			} catch (SQLException | RuntimeException exception) {
				rollbackTransaction(connection, exception);
				throw exception;
			}
		}
	}

	/**
	 * Retrieves and locks the current product category during an update.
	 */
	private String getCurrentCategory(Connection connection, int menuItemId) throws SQLException {

		String sql = "SELECT category FROM menu_items WHERE menu_item_id = ? FOR UPDATE";

		try (PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setInt(1, menuItemId);

			try (ResultSet results = statement.executeQuery()) {
				return results.next() ? results.getString("category") : null;
			}
		}
	}

	/**
	 * Rolls back an unsuccessful menu update without losing the original error.
	 */
	private void rollbackTransaction(Connection connection, Exception exception) {

		try {
			connection.rollback();
		} catch (SQLException rollbackException) {
			exception.addSuppressed(rollbackException);
		}
	}
}
