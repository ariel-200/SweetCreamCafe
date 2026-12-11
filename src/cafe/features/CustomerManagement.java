
package cafe.features;

import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

import cafe.database.CustomerDAO;
import cafe.logging.ApplicationLogger;
import cafe.models.Customer;
import cafe.navigation.ConsoleNav;
import cafe.utils.ConsoleDisplay;
import cafe.utils.ConsoleSelector;
import cafe.utils.ErrorHandler;
import cafe.utils.InputValidator;

/**
 * Manages customer registration, searching, information updates, and active
 * status.
 */
public class CustomerManagement {

	// Main customer management navigation.
	private final ConsoleNav navigation = new ConsoleNav("CUSTOMER MANAGEMENT", null, "Return to Main Menu",
			"Register Customer", "Search Customers", "Update Customer");

	// Navigation options for editing an existing customer.
	private final ConsoleNav updateNavigation = new ConsoleNav("UPDATE CUSTOMER", null, "Cancel Changes",
			"Update First Name", "Update Last Name", "Update Email Address", "Update Phone Number",
			"Update Active Status", "Review Changes and Save");

	private final CustomerDAO customerDAO = new CustomerDAO();

	/**
	 * Displays customer management navigation and processes employee selections.
	 */
	public void start(Scanner scanner) {

		navigation.display();

		String choice;

		do {
			choice = navigation.getSelection(scanner);

			switch (choice) {
			case "1":
				registerCustomer(scanner);
				break;

			case "2":
				searchCustomers(scanner);
				break;

			case "3":
				updateCustomer(scanner);
				break;

			case "0":
				break;
			}

		} while (!choice.equals("0"));
	}

	/**
	 * Collects, validates, and confirms customer information before registering a
	 * new customer. Returns the registered customer or null if registration is
	 * cancelled or unsuccessful.
	 */
	public Customer registerCustomer(Scanner scanner) {

		ConsoleDisplay.printHeading("REGISTER CUSTOMER", 40);

		try {
			String firstName = InputValidator.getRequiredInput(scanner, "Enter first name: ", 50);

			String lastName = InputValidator.getRequiredInput(scanner, "Enter last name: ", 50);

			String email = getUniqueCustomerEmail(scanner, null);

			String phone = InputValidator.getPhoneInput(scanner, "Enter phone number: ");

			// Review customer information before registration.
			ConsoleDisplay.printHeading("REVIEW NEW CUSTOMER", 40);

			ConsoleDisplay.displayCustomerDetails(firstName, lastName, email, phone, true);

			ConsoleDisplay.printDivider("=", 40);

			if (!InputValidator.confirmAction(scanner, "Confirm customer registration (Y/N): ")) {

				ApplicationLogger.info("Customer registration cancelled.");

				System.out.println("\nCustomer registration cancelled.");

				return null;
			}

			// Insert the confirmed customer into the database.
			if (customerDAO.addCustomer(firstName, lastName, email, phone)) {

				System.out.println("\nCustomer registered successfully.");

				// Retrieve the newly registered customer for reuse.
				Customer customer = customerDAO.getCustomerByEmail(email);

				if (customer == null) {
					System.out.println("Customer saved, but unable to retrieve details.");
				}

				return customer;

			} else {
				System.out.println("\nUnable to register customer.");
			}

		} catch (SQLException e) {
			ErrorHandler.handleDatabaseError("Unable to complete customer registration.", e);
		}

		return null;
	}

	/**
	 * Searches active and inactive customers by name, email, or phone number.
	 */
	private void searchCustomers(Scanner scanner) {

		ConsoleDisplay.printHeading("SEARCH CUSTOMERS", 40);

		String searchTerm = InputValidator.getRequiredInput(scanner, "Enter customer name, email, or phone: ", 101);

		try {
			List<Customer> customers = customerDAO.searchCustomers(searchTerm);

			if (customers.isEmpty()) {
				System.out.println("No matching customers found.");
				return;
			}

			ConsoleDisplay.displayCustomers(customers, "SWEET CREAM CAFÉ - CUSTOMER SEARCH RESULTS",
					"Matching customers");

		} catch (SQLException e) {
			ErrorHandler.handleDatabaseError("Unable to search customers.", e);
		}
	}

	/**
	 * Allows an employee to edit customer information and manage active status.
	 */
	private void updateCustomer(Scanner scanner) {

		try {
			Customer customer = ConsoleSelector.selectCustomer(scanner, customerDAO, null);

			if (customer == null) {
				return;
			}

			// Display the original customer information.
			ConsoleDisplay.printHeading("CURRENT CUSTOMER DETAILS", 40);

			ConsoleDisplay.displayCustomerDetails(customer);
			ConsoleDisplay.printDivider("=", 40);

			// Store pending changes separately from original values.
			String firstName = customer.getFirstName();
			String lastName = customer.getLastName();
			String email = customer.getEmail();
			String phone = customer.getPhone();
			boolean active = customer.isActive();

			updateNavigation.display();

			String choice;

			do {
				choice = updateNavigation.getSelection(scanner);

				switch (choice) {
				case "1":
					ConsoleDisplay.printHeading("UPDATE FIRST NAME", 40);

					System.out.println("Current first name: " + firstName);

					firstName = InputValidator.getRequiredInput(scanner, "Enter new first name: ", 50);

					System.out.println("Pending first name: " + firstName);
					break;

				case "2":
					ConsoleDisplay.printHeading("UPDATE LAST NAME", 40);

					System.out.println("Current last name: " + lastName);

					lastName = InputValidator.getRequiredInput(scanner, "Enter new last name: ", 50);

					System.out.println("Pending last name: " + lastName);
					break;

				case "3":
					ConsoleDisplay.printHeading("UPDATE EMAIL ADDRESS", 40);

					System.out.println("Current email: " + email);

					email = getUniqueCustomerEmail(scanner, customer.getCustomerId());

					System.out.println("Pending email: " + email);
					break;

				case "4":
					ConsoleDisplay.printHeading("UPDATE PHONE NUMBER", 40);

					System.out.println("Current phone: " + phone);

					phone = InputValidator.getPhoneInput(scanner, "Enter new phone number: ");

					System.out.println("Pending phone: " + phone);
					break;

				case "5":
					ConsoleDisplay.printHeading("UPDATE ACTIVE STATUS", 40);

					System.out.println("Current status: " + (active ? "Active" : "Inactive"));

					System.out.println("\n1. Active");
					System.out.println("2. Inactive");

					active = InputValidator.getIntegerInput(scanner, "Enter status selection: ", 1, 2) == 1;

					System.out.println("Pending status: " + (active ? "Active" : "Inactive"));
					break;

				case "6":
					if (reviewAndSaveCustomer(scanner, customer, firstName, lastName, email, phone, active)) {

						return;
					}
					break;

				case "0":
					ApplicationLogger.info("Customer update cancelled.");

					System.out.println("\nCustomer update cancelled.");
					break;
				}

			} while (!choice.equals("0"));

		} catch (SQLException e) {
			ErrorHandler.handleDatabaseError("Unable to update customer.", e);
		}
	}

	/**
	 * Reviews pending changes and saves only modified customer fields after
	 * employee confirmation.
	 */
	private boolean reviewAndSaveCustomer(Scanner scanner, Customer customer, String firstName, String lastName,
			String email, String phone, boolean active) throws SQLException {

		// Identify which customer fields have changed.
		String updatedFirstName = InputValidator.getChangedValue(customer.getFirstName(), firstName);

		String updatedLastName = InputValidator.getChangedValue(customer.getLastName(), lastName);

		String updatedEmail = InputValidator.getChangedValue(customer.getEmail(), email);

		String updatedPhone = InputValidator.getChangedValue(customer.getPhone(), phone);

		Boolean updatedStatus = InputValidator.getChangedValue(customer.isActive(), active);

		// Prevent unnecessary database updates.
		if (updatedFirstName == null && updatedLastName == null && updatedEmail == null && updatedPhone == null
				&& updatedStatus == null) {

			System.out.println("\nNo changes have been made.");
			return false;
		}

		// Display the proposed customer information.
		ConsoleDisplay.printHeading("REVIEW CUSTOMER CHANGES", 40);

		System.out.println("Customer ID: " + customer.getCustomerId());

		ConsoleDisplay.displayCustomerDetails(firstName, lastName, email, phone, active);

		ConsoleDisplay.printDivider("=", 40);

		if (!InputValidator.confirmAction(scanner, "Save customer changes (Y/N): ")) {

			ApplicationLogger.info("Customer update not confirmed.");

			System.out.println("\nChanges have not been saved.");
			return false;
		}

		// Update only the modified customer fields.
		if (customerDAO.updateCustomer(customer.getCustomerId(), updatedFirstName, updatedLastName, updatedEmail,
				updatedPhone, updatedStatus)) {

			System.out.println("\nCustomer updated successfully.");

			return true;
		}

		System.out.println("\nUnable to update customer.");
		return false;
	}

	/**
	 * Collects a valid and unique customer email address. Excludes the current
	 * customer when editing an account.
	 */
	private String getUniqueCustomerEmail(Scanner scanner, Integer excludedId) throws SQLException {

		while (true) {
			String email = InputValidator.getEmailInput(scanner, "Enter email address: ");

			if (!customerDAO.customerExists(email, excludedId)) {
				return email;
			}

			ApplicationLogger.warning("Duplicate customer email entered.");

			System.out.println("A customer with this email already exists.");

			System.out.println("Please enter a different email address.");
		}
	}
}
