package cafe;

import cafe.logging.ApplicationLogger;
import cafe.navigation.NavigationSystem;

/**
 * Sweet Cream Cafe - Order Management System Main entry point for the
 * application. Author: Ariel Blackwell
 */
public class Main {

	public static void main(String[] args) {

		// Initialize the application logging system.
		ApplicationLogger.initialize();
		ApplicationLogger.info("Sweet Cream Cafe application started.");

		try {
			// Initialize and start the application's navigation system.
			NavigationSystem navigation = new NavigationSystem();
			navigation.start();

		} finally {
			// Record application shutdown and close the log file.
			ApplicationLogger.info("Sweet Cream Cafe application closed.");
			ApplicationLogger.shutdown();
		}
	}
}
