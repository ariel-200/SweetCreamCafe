
package cafe.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import cafe.logging.ApplicationLogger;
import cafe.models.Customer;

/**
 * Handles customer database operations, including retrieval, searching,
 * registration, and updates.
 */
public class CustomerDAO {

	/**
	 * Retrieves customers using optional search, ID, and active status filters.
	 */
	public List<Customer> getCustomers(String searchTerm, Integer customerId, Boolean active) throws SQLException {

		List<Customer> customers = new ArrayList<>();

		StringBuilder sql = new StringBuilder("SELECT * FROM customers WHERE 1 = 1");

		List<Object> parameters = new ArrayList<>();

		// Search by name, email, or phone number.
		if (searchTerm != null) {
			sql.append(" AND (CONCAT(first_name, ' ', last_name) LIKE ?" + " OR email LIKE ? OR phone LIKE ?)");

			String searchPattern = "%" + searchTerm + "%";

			parameters.add(searchPattern);
			parameters.add(searchPattern);
			parameters.add(searchPattern);
		}

		// Apply optional customer ID filter.
		if (customerId != null) {
			sql.append(" AND customer_id = ?");
			parameters.add(customerId);
		}

		// Apply optional active status filter.
		if (active != null) {
			sql.append(" AND is_active = ?");
			parameters.add(active);
		}

		sql.append(" ORDER BY last_name, first_name, customer_id");

		try (Connection connection = DatabaseConnection.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql.toString())) {

			// Assign values to the prepared statement.
			for (int i = 0; i < parameters.size(); i++) {
				statement.setObject(i + 1, parameters.get(i));
			}

			try (ResultSet results = statement.executeQuery()) {

				// Convert database records into Customer objects.
				while (results.next()) {
					Customer customer = new Customer(results.getInt("customer_id"), results.getString("first_name"),
							results.getString("last_name"), results.getString("email"), results.getString("phone"),
							results.getTimestamp("created_at").toLocalDateTime(), results.getBoolean("is_active"));

					customers.add(customer);
				}
			}
		}

		ApplicationLogger.info("Successfully retrieved " + customers.size() + " customers from the database.");

		return customers;
	}

	/**
	 * Retrieves all registered customers.
	 */
	public List<Customer> getAllCustomers() throws SQLException {
		return getCustomers(null, null, null);
	}

	/**
	 * Searches registered customers using a search term.
	 */
	public List<Customer> searchCustomers(String searchTerm) throws SQLException {

		return getCustomers(searchTerm, null, null);
	}

	/**
	 * Retrieves a specific customer by ID. Returns null if the customer does not
	 * exist.
	 */
	public Customer getCustomerById(int customerId) throws SQLException {

		List<Customer> customers = getCustomers(null, customerId, null);

		return customers.isEmpty() ? null : customers.get(0);
	}

	/**
	 * Retrieves a specific customer by their unique email address. Returns null if
	 * the customer does not exist.
	 */
	public Customer getCustomerByEmail(String email) throws SQLException {

		List<Customer> customers = searchCustomers(email);

		for (Customer customer : customers) {
			if (customer.getEmail().equalsIgnoreCase(email)) {
				return customer;
			}
		}

		return null;
	}

	/**
	 * Checks whether a customer email already exists, optionally excluding a
	 * specific customer ID.
	 */
	public boolean customerExists(String email, Integer excludedId) throws SQLException {

		StringBuilder sql = new StringBuilder("SELECT 1 FROM customers WHERE LOWER(email) = LOWER(?)");

		// Allow existing customers to retain their own email.
		if (excludedId != null) {
			sql.append(" AND customer_id <> ?");
		}

		try (Connection connection = DatabaseConnection.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql.toString())) {

			statement.setString(1, email);

			if (excludedId != null) {
				statement.setInt(2, excludedId);
			}

			try (ResultSet results = statement.executeQuery()) {
				return results.next();
			}
		}
	}

	/**
	 * Checks for an existing customer email during registration.
	 */
	public boolean customerExists(String email) throws SQLException {
		return customerExists(email, null);
	}

	/**
	 * Registers a new customer in the database. New customers are active by
	 * default.
	 */
	public boolean addCustomer(String firstName, String lastName, String email, String phone) throws SQLException {

		String sql = "INSERT INTO customers " + "(first_name, last_name, email, phone) " + "VALUES (?, ?, ?, ?)";

		try (Connection connection = DatabaseConnection.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setString(1, firstName);
			statement.setString(2, lastName);
			statement.setString(3, email);
			statement.setString(4, phone);

			if (statement.executeUpdate() > 0) {
				ApplicationLogger.info("New customer registered successfully.");

				return true;
			}
		}

		ApplicationLogger.warning("Customer insertion affected no rows.");

		return false;
	}

	/**
	 * Updates only the supplied customer fields. Null values indicate fields that
	 * should remain unchanged.
	 */
	public boolean updateCustomer(int customerId, String firstName, String lastName, String email, String phone,
			Boolean active) throws SQLException {

		List<String> updates = new ArrayList<>();
		List<Object> parameters = new ArrayList<>();

		// Include only modified customer fields.
		if (firstName != null) {
			updates.add("first_name = ?");
			parameters.add(firstName);
		}

		if (lastName != null) {
			updates.add("last_name = ?");
			parameters.add(lastName);
		}

		if (email != null) {
			updates.add("email = ?");
			parameters.add(email);
		}

		if (phone != null) {
			updates.add("phone = ?");
			parameters.add(phone);
		}

		if (active != null) {
			updates.add("is_active = ?");
			parameters.add(active);
		}

		// Prevent unnecessary database updates.
		if (updates.isEmpty()) {
			return false;
		}

		String sql = "UPDATE customers SET " + String.join(", ", updates) + " WHERE customer_id = ?";

		parameters.add(customerId);

		try (Connection connection = DatabaseConnection.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql)) {

			for (int i = 0; i < parameters.size(); i++) {
				statement.setObject(i + 1, parameters.get(i));
			}

			if (statement.executeUpdate() > 0) {
				ApplicationLogger.info("Customer updated successfully. ID: " + customerId);

				return true;
			}
		}

		ApplicationLogger.warning("Customer update affected no rows. ID: " + customerId);

		return false;
	}
}
