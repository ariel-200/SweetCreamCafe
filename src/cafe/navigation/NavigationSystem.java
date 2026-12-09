package cafe.navigation;

import java.util.Scanner;
import cafe.features.MenuManagement;
import cafe.features.CustomerManagement;
import cafe.features.CreateOrder;
import cafe.features.ActiveOrders;
import cafe.features.OrderHistory;

/**
 * Controls the main navigation of Sweet Cream Cafe.
 * Directs employees to the appropriate application features.
 */
public class NavigationSystem {

    private final Scanner scanner = new Scanner(System.in);

    private final ConsoleNav mainNav = new ConsoleNav(
        "SWEET CREAM CAFÉ",
        "Order Management System",
        "Exit",
        "Menu Management",
        "Customer Management",
        "Create New Order",
        "Active Orders",
        "Order History"
    );

    // Initialize application feature classes.
    private final MenuManagement menuManagement = new MenuManagement();
    private final CustomerManagement customerManagement = new CustomerManagement();
    private final CreateOrder createOrder = new CreateOrder();
    private final ActiveOrders activeOrders = new ActiveOrders();
    private final OrderHistory orderHistory = new OrderHistory();

    /**
     * Runs the application until the employee chooses to exit.
     */
    public void start() {

        mainNav.display();

        String choice;

        do {
            choice = mainNav.getSelection(scanner);

            switch (choice) {
                case "1":
                    menuManagement.start(scanner);
                    mainNav.display();
                    break;
                case "2":
                    customerManagement.start(scanner);
                    mainNav.display();
                    break;
                case "3":
                    createOrder.start(scanner);
                    mainNav.display();
                    break;
                case "4":
                    activeOrders.start(scanner);
                    mainNav.display();
                    break;
                case "5":
                    orderHistory.start(scanner);
                    mainNav.display();
                    break;
                case "0":
                    System.out.println("Thank you for using Sweet Cream Cafe!");
                    break;
            }

        } while (!choice.equals("0"));

        scanner.close();
    }
}
