package cafe.features;

import java.util.Scanner;
import cafe.navigation.ConsoleNav;

/**
 * Manages active customer orders and tracks
 * their progress through the preparation process.
 */
public class ActiveOrders {

    private final ConsoleNav navigation = new ConsoleNav(
        "ACTIVE ORDERS",
        null,
        "Return to Main Menu",
        "View Pending Orders",
        "View Preparing Orders",
        "Update Order Status"
    );

    /**
     * Handles employee selections for active orders.
     * Order retrieval and status updates will be
     * implemented in future development phases.
     */
    public void start(Scanner scanner) {

        navigation.display();

        String choice;

        do {
            choice = navigation.getSelection(scanner);

            switch (choice) {
                case "1":
                    // Retrieve orders waiting to be prepared.
                    System.out.println("View Pending Orders - Coming Soon!");
                    break;
                case "2":
                    // Retrieve orders currently being prepared.
                    System.out.println("View Preparing Orders - Coming Soon!");
                    break;
                case "3":
                    // Update an order's preparation status.
                    System.out.println("Update Order Status - Coming Soon!");
                    break;
                case "0":
                    break;
            }

        } while (!choice.equals("0"));
    }
}
