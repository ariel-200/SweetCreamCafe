package cafe.models;

import java.time.LocalDateTime;

/**
 * Represents a registered customer in the Sweet Cream Cafe Order Management
 * System.
 */
public class Customer {

	private final int customerId;
	private final String firstName;
	private final String lastName;
	private final String email;
	private final String phone;
	private final LocalDateTime createdAt;
	private final boolean active;

	/**
	 * Initializes a customer using information retrieved from the database.
	 */
	public Customer(int customerId, String firstName, String lastName, String email, String phone,
			LocalDateTime createdAt, boolean active) {

		this.customerId = customerId;
		this.firstName = firstName;
		this.lastName = lastName;
		this.email = email;
		this.phone = phone;
		this.createdAt = createdAt;
		this.active = active;
	}

	public int getCustomerId() {
		return customerId;
	}

	public String getFirstName() {
		return firstName;
	}

	public String getLastName() {
		return lastName;
	}

	public String getEmail() {
		return email;
	}

	public String getPhone() {
		return phone;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public boolean isActive() {
		return active;
	}

	/**
	 * Returns the customer's full name for display throughout the application.
	 */
	public String getFullName() {
		return firstName + " " + lastName;
	}
}
