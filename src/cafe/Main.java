package cafe;

import java.util.Scanner;
import java.util.concurrent.CompletableFuture;

import javax.swing.SwingUtilities;

import cafe.gui.CafeFrame;
import cafe.gui.GuiTheme;
import cafe.logging.ApplicationLogger;
import cafe.navigation.ConsoleNav;
import cafe.navigation.NavigationSystem;

/**
 * Sweet Cream Cafe - Order Management System Main entry point for the
 * application.
 *
 * Manages interface selection, application switching, logging, and resource
 * cleanup.
 *
 * Author: Ariel Blackwell
 */
public class Main {

	private enum InterfaceMode {
		CONSOLE, GRAPHICAL, EXIT
	}

	public static void main(String[] args) {

		// Initialize the application logging system.
		ApplicationLogger.initialize();
		ApplicationLogger.info("Sweet Cream Cafe application started.");

		// Maintain one Scanner throughout the application lifecycle.
		try (Scanner scanner = new Scanner(System.in)) {

			InterfaceMode mode = selectInterface(scanner);

			// Continue running until the employee chooses to exit.
			while (mode != InterfaceMode.EXIT) {

				mode = switch (mode) {

				case CONSOLE -> startConsole(scanner);

				case GRAPHICAL -> startGraphical();

				case EXIT -> InterfaceMode.EXIT;
				};
			}

			System.out.println("\nThank you for using Sweet Cream Cafe!");

		} finally {

			// Record application shutdown and close the log file.
			ApplicationLogger.info("Sweet Cream Cafe application closed.");

			ApplicationLogger.shutdown();
		}
	}

	/**
	 * Displays the initial application interface selection menu.
	 */
	private static InterfaceMode selectInterface(Scanner scanner) {

		ConsoleNav interfaceNav = new ConsoleNav("SWEET CREAM CAFÉ", "Select Application Interface", "Exit Application",
				"Console Interface", "Graphical Interface");

		interfaceNav.display();

		return switch (interfaceNav.getSelection(scanner)) {

		case "1" -> InterfaceMode.CONSOLE;

		case "2" -> InterfaceMode.GRAPHICAL;

		default -> InterfaceMode.EXIT;
		};
	}

	/**
	 * Starts the console interface and returns the next requested application mode.
	 */
	private static InterfaceMode startConsole(Scanner scanner) {

		ApplicationLogger.info("Console interface started.");

		NavigationSystem navigation = new NavigationSystem();

		boolean switchInterface = navigation.start(scanner);

		if (switchInterface) {

			ApplicationLogger.info("Switching from console to graphical interface.");

			return InterfaceMode.GRAPHICAL;
		}

		return InterfaceMode.EXIT;
	}

	/**
	 * Starts the graphical interface on the Swing event dispatch thread and waits
	 * for an interface change or application shutdown.
	 */
	private static InterfaceMode startGraphical() {

		ApplicationLogger.info("Graphical interface started.");

		CompletableFuture<InterfaceMode> nextMode = new CompletableFuture<>();

		SwingUtilities.invokeLater(() -> {

			try {

				// Apply the shared theme before creating components.
				GuiTheme.applyDefaults();

				CafeFrame frame = new CafeFrame(switchToConsole -> {

					if (switchToConsole) {

						ApplicationLogger.info("Switching from graphical to console interface.");

						nextMode.complete(InterfaceMode.CONSOLE);

					} else {

						nextMode.complete(InterfaceMode.EXIT);
					}
				});

				frame.setVisible(true);

			} catch (RuntimeException exception) {

				nextMode.completeExceptionally(exception);
			}
		});

		// Wait on the main thread without blocking the graphical interface.
		return nextMode.join();
	}
}
