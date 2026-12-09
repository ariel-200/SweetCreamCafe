package cafe.navigation;

import java.util.Scanner;
import cafe.logging.ApplicationLogger;

/**
 * Reusable menu component for Sweet Cream Cafe.
 * Handles menu formatting, option numbering, and input validation.
 */
public class ConsoleNav {

    private static final int WIDTH = 40;
    private static final String BORDER = "=".repeat(WIDTH);

    private final String title;
    private final String subtitle;
    private final String exitLabel;
    private final String[] options;

    /**
     * Initializes a menu with customizable headings and options.
     */
    public ConsoleNav(String title, String subtitle, String exitLabel,
                String... options) {

        this.title = title;
        this.subtitle = subtitle;
        this.exitLabel = exitLabel;
        this.options = options.clone();
    }

    /**
     * Displays the menu using consistent formatting
     * and automatically numbers the available options.
     */
    public void display() {

        System.out.println("\n" + BORDER);
        printCentered(title);

        // Display a subtitle only when one is provided.
        if (subtitle != null && !subtitle.isBlank()) {
            printCentered(subtitle);
        }

        System.out.println(BORDER);

        for (int i = 0; i < options.length; i++) {
            System.out.println((i + 1) + ". " + options[i]);
        }

        System.out.println("M. Display Menu");
        System.out.println("0. " + exitLabel);
        System.out.println(BORDER);
    }

    /**
     * Centers heading text within the menu border.
     */
    private void printCentered(String text) {

        int padding = Math.max(0, (WIDTH - text.length()) / 2);
        System.out.println(" ".repeat(padding) + text);
    }

    /**
     * Reads and validates employee selections.
     * Invalid input does not cause the menu to be redisplayed.
     * Selecting M redisplays the current menu.
     */
    public String getSelection(Scanner scanner) {

        while (true) {
            System.out.print("Enter your menu selection: ");
            String choice = scanner.nextLine().trim();

            if (choice.equalsIgnoreCase("M")) {
                display();
                continue;
            }

            for (int i = 0; i <= options.length; i++) {
                if (choice.equals(String.valueOf(i))) {
                    return choice;
                }
            }

            // Record invalid menu selections.
            ApplicationLogger.warning("Invalid menu selection in " + title + ".");

            System.out.println("Invalid selection. Please try again.");
        }
    }
}
