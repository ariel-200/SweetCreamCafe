package cafe.features;

import java.util.Scanner;
import cafe.navigation.ConsoleNav;

/**
 * Manages the order creation process, including customer
 * selection, product customization, pricing, and checkout.
 */
public class CreateOrder {

    private final ConsoleNav navigation = new ConsoleNav(
        "CREATE NEW ORDER",
        null,
        "Cancel Order",
        "Select Existing Customer",
        "Register New Customer",
        "Continue as Guest"
    );

    /**
     * Begins order creation by identifying the customer.
     * Product selection and checkout will be implemented
     * in future development phases.
     */
    public void start(Scanner scanner) {

        navigation.display();

        String choice;

        do {
            choice = navigation.getSelection(scanner);

            switch (choice) {
                case "1":
                    // Search for an existing customer.
                    System.out.println("Select Existing Customer - Coming Soon!");
                    break;
                case "2":
                    // Register a customer before creating the order.
                    System.out.println("Register New Customer - Coming Soon!");
                    break;
                case "3":
                    // Allow purchases without customer registration.
                    System.out.println("Guest Order - Coming Soon!");
                    break;
                case "0":
                    System.out.println("Order creation cancelled.");
                    break;
            }

        } while (!choice.equals("0"));
    }
}
