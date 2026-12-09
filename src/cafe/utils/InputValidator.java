package cafe.utils;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Scanner;

import cafe.logging.ApplicationLogger;

/**
 * Provides reusable input validation methods for the Sweet Cream Cafe Order
 * Management System. Ensures consistent input handling across application
 * features.
 */
public final class InputValidator {

	// Prevent instantiation of this utility class.
	private InputValidator() {
	}

	/**
	 * Prompts users for required text input and validates the input against the
	 * maximum permitted length.
	 */
	public static String getRequiredInput(Scanner scanner, String prompt, int maxLength) {

		while (true) {
			System.out.print(prompt);
			String input = scanner.nextLine().trim();

			// Validate that the input is not empty.
			if (input.isEmpty()) {
				ApplicationLogger.warning("Required text input was empty.");
				System.out.println("This field cannot be empty.");
			}
			// Validate the maximum permitted length.
			else if (input.length() > maxLength) {
				ApplicationLogger.warning("Text input exceeded maximum length.");
				System.out.println("Please enter no more than " + maxLength + " characters.");
			} else {
				return input;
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

			if (email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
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

			if (phone.matches("[0-9()+\\- ]+")) {
				String digits = phone.replaceAll("[^0-9]", "");

				if (digits.length() >= 10 && digits.length() <= 15) {
					return phone;
				}
			}

			ApplicationLogger.warning("Invalid phone number entered.");
			System.out.println("Please enter a valid phone number.");
		}
	}

}
