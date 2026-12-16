package cafe.utils;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Scanner;

import cafe.logging.ApplicationLogger;

/**
 * Provides reusable input validation methods for the Sweet Cream Cafe Order
 * Management System. Ensures consistent input handling across both the console
 * and graphical interfaces.
 */
public final class InputValidator {

	// Prevent instantiation of this utility class.
	private InputValidator() {
	}

	/**
	 * Validates required text against its maximum permitted length.
	 */
	public static boolean isValidRequiredInput(String input, int maxLength) {

		return input != null && !input.isEmpty() && input.length() <= maxLength;
	}

	/**
	 * Validates an email address.
	 */
	public static boolean isValidEmail(String email) {

		return isValidRequiredInput(email, 100) && email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
	}

	/**
	 * Validates a phone number.
	 */
	public static boolean isValidPhone(String phone) {

		if (!isValidRequiredInput(phone, 20) || !phone.matches("[0-9()+\\- ]+")) {

			return false;
		}

		String digits = phone.replaceAll("[^0-9]", "");

		return digits.length() >= 10 && digits.length() <= 15;
	}

	/**
	 * Prompts users for required text input and validates the input against the
	 * maximum permitted length.
	 */
	public static String getRequiredInput(Scanner scanner, String prompt, int maxLength) {

		while (true) {
			System.out.print(prompt);
			String input = scanner.nextLine().trim();

			if (isValidRequiredInput(input, maxLength)) {
				return input;
			}

			// Validate that the input is not empty.
			if (input.isEmpty()) {
				ApplicationLogger.warning("Required text input was empty.");
				System.out.println("This field cannot be empty.");
			}
			// Validate the maximum permitted length.
			else {
				ApplicationLogger.warning("Text input exceeded maximum length.");
				System.out.println("Please enter no more than " + maxLength + " characters.");
			}
		}
	}

	/**
	 * Prompts users for a valid monetary amount. Validates the amount against the
	 * specified range and permits up to two decimal places.
	 */
	public static BigDecimal getMonetaryAmount(Scanner scanner, String prompt, BigDecimal minAmount,
			BigDecimal maxAmount) {

		while (true) {
			System.out.print(prompt);
			String input = scanner.nextLine().trim();

			try {
				BigDecimal amount = new BigDecimal(input);

				// Validate the amount range and decimal places.
				if (amount.compareTo(minAmount) >= 0 && amount.compareTo(maxAmount) <= 0 && amount.scale() <= 2) {

					return amount.setScale(2);
				}
			} catch (NumberFormatException e) {
				// Invalid numeric input is handled below.
			}

			ApplicationLogger.warning("Invalid monetary amount entered.");
			System.out.printf(
					"Please enter a valid amount between " + "$%.2f and $%.2f with up to two decimal places.%n",
					minAmount, maxAmount);
		}
	}

	/**
	 * Prompts users for a valid integer within a specified range. Continues
	 * prompting until valid input is entered.
	 */
	public static int getIntegerInput(Scanner scanner, String prompt, int minValue, int maxValue) {

		while (true) {
			System.out.print(prompt);
			String input = scanner.nextLine().trim();

			try {
				int value = Integer.parseInt(input);

				// Validate the permitted range.
				if (value >= minValue && value <= maxValue) {
					return value;
				}

			} catch (NumberFormatException e) {
				// Invalid numeric input is handled below.
			}

			ApplicationLogger.warning("Invalid integer input entered.");
			System.out.println("Please enter a whole number between " + minValue + " and " + maxValue + ".");
		}
	}

	/**
	 * Prompts users to confirm or cancel an operation. Accepts Y or N regardless of
	 * capitalization.
	 */
	public static boolean confirmAction(Scanner scanner, String prompt) {

		while (true) {
			System.out.print(prompt);
			String input = scanner.nextLine().trim();

			// Confirm the operation.
			if (input.equalsIgnoreCase("Y")) {
				return true;
			}

			// Cancel the operation.
			if (input.equalsIgnoreCase("N")) {
				return false;
			}

			// Record invalid confirmation responses.
			ApplicationLogger.warning("Invalid confirmation response.");
			System.out.println("Please enter Y or N.");
		}
	}

	/**
	 * Returns the updated value if it differs from the original. Returns null when
	 * the value has not changed.
	 */
	public static <T> T getChangedValue(T original, T updated) {

		// Compare monetary values without considering decimal scale.
		if (original instanceof BigDecimal originalAmount && updated instanceof BigDecimal updatedAmount) {

			return originalAmount.compareTo(updatedAmount) == 0 ? null : updated;
		}

		return Objects.equals(original, updated) ? null : updated;
	}

	/**
	 * Collects and validates an email address.
	 */
	public static String getEmailInput(Scanner scanner, String prompt) {

		while (true) {
			String email = getRequiredInput(scanner, prompt, 100);

			if (isValidEmail(email)) {
				return email;
			}

			ApplicationLogger.warning("Invalid email address entered.");
			System.out.println("Please enter a valid email address.");
		}
	}

	/**
	 * Collects and validates a phone number.
	 */
	public static String getPhoneInput(Scanner scanner, String prompt) {

		while (true) {
			String phone = getRequiredInput(scanner, prompt, 20);

			if (isValidPhone(phone)) {
				return phone;
			}

			ApplicationLogger.warning("Invalid phone number entered.");
			System.out.println("Please enter a valid phone number.");
		}
	}
}
