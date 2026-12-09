package cafe.features;

import java.util.Scanner;
import cafe.navigation.ConsoleNav;

/**
 * Manages completed customer orders, historical
 * purchases, and reordering functionality.
 */
public class OrderHistory {

    private final ConsoleNav navigation = new ConsoleNav(
        "ORDER HISTORY",
        null,
        "Return to Main Menu",
        "View Completed Orders",
        "Search Previous Orders",
        "View Order Details",
        "Reorder Previous Purchase"
    );

    /**
     * Handles employee selections for order history.
     * Historical order retrieval and reordering will
     * be implemented in future development phases.
     */
    public void start(Scanner scanner) {

        navigation.display();

        String choice;

        do {
            choice = navigation.getSelection(scanner);

            switch (choice) {
                case "1":
                    // Retrieve completed orders from the database.
                    System.out.println("View Completed Orders - Coming Soon!");
                    break;
                case "2":
                    // Search historical orders using customer or order information.
                    System.out.println("Search Previous Orders - Coming Soon!");
                    break;
                case "3":
                    // Display products, customizations, and pricing.
                    System.out.println("View Order Details - Coming Soon!");
                    break;
                case "4":
                    // Create a new order based on a previous purchase.
                    System.out.println("Reorder Previous Purchase - Coming Soon!");
                    break;
                case "0":
                    break;
            }

        } while (!choice.equals("0"));
    }
}
