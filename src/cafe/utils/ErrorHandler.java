package cafe.utils;

import java.sql.SQLException;

import cafe.logging.ApplicationLogger;

/**
 * Provides centralized error handling for the Sweet Cream Cafe Order Management
 * System. Maintains consistent error logging and user notifications.
 */
public final class ErrorHandler {

	// Prevent instantiation of this utility class.
	private ErrorHandler() {
	}

	/**
	 * Records database operation failures in the application log.
	 */
	public static void logDatabaseError(String message, SQLException e) {
		ApplicationLogger.severe(message + " SQLState: " + e.getSQLState() + ", Error code: " + e.getErrorCode());
	}

	/**
	 * Records database failures and displays a user-friendly error message within
	 * the console interface.
	 */
	public static void handleDatabaseError(String message, SQLException e) {
		logDatabaseError(message, e);

		System.out.println(message);
		System.out.println("Please contact technical support.");
	}
}
