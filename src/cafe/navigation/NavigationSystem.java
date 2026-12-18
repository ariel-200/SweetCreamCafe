package cafe.navigation;

import java.util.Scanner;

import cafe.features.ActiveOrders;
import cafe.features.CreateOrder;
import cafe.features.CustomerManagement;
import cafe.features.MenuManagement;
import cafe.features.OrderHistory;
import cafe.features.Reports;

/**
 * Controls the console navigation of Sweet Cream Cafe. Directs employees to
 * application features and supports switching to the graphical interface.
 */
public class NavigationSystem {

	private final ConsoleNav mainNav = new ConsoleNav("SWEET CREAM CAFÉ", "Order Management System", "Exit Application",
			"Create New Order", "Active Orders", "Order History", "Menu Management", "Customer Management", "Reports",
			"Switch to Graphical Interface");

	// Initialize application feature classes.
	private final MenuManagement menuManagement = new MenuManagement();
	private final CustomerManagement customerManagement = new CustomerManagement();
	private final CreateOrder createOrder = new CreateOrder();
	private final ActiveOrders activeOrders = new ActiveOrders();
	private final OrderHistory orderHistory = new OrderHistory();
	private final Reports reports = new Reports();

	/**
	 * Runs the console interface until the employee chooses to switch interfaces or
	 * exit the application.
	 *
	 * @return true to switch to the graphical interface, false to exit the
	 *         application
	 */
	public boolean start(Scanner scanner) {

		mainNav.display();

		while (true) {

			String choice = mainNav.getSelection(scanner);

			switch (choice) {

			case "1":
				createOrder.start(scanner);
				break;

			case "2":
				activeOrders.start(scanner);
				break;

			case "3":
				orderHistory.start(scanner);
				break;

			case "4":
				menuManagement.start(scanner);
				break;

			case "5":
				customerManagement.start(scanner);
				break;

			case "6":
				reports.start(scanner);
				break;

			case "7":
				System.out.print("Switch to the graphical interface? (Y/N): ");

				if (confirmSelection(scanner)) {
					return true;
				}

				break;

			case "0":
				return false;
			}

			mainNav.display();
		}
	}

	/**
	 * Confirms an interface change before leaving the console.
	 */
	private boolean confirmSelection(Scanner scanner) {

		while (true) {

			String selection = scanner.nextLine().trim();

			if (selection.equalsIgnoreCase("Y")) {
				return true;
			}

			if (selection.equalsIgnoreCase("N")) {
				return false;
			}

			System.out.print("Please enter Y or N: ");
		}
	}
}
