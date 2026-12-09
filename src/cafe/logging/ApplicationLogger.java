package cafe.logging;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.LogManager;
import java.util.logging.SimpleFormatter;

/**
 * Manages application logging for Sweet Cream Cafe.
 * Records application events, warnings, and errors
 * in a centralized log file.
 */
public class ApplicationLogger {

    private static final Logger logger =
            Logger.getLogger(ApplicationLogger.class.getName());

    private static FileHandler fileHandler;

    /**
     * Configures the application logging system.
     */
    public static void initialize() {

        try {
            // Create the logs directory if it does not exist.
            Files.createDirectories(Path.of("logs"));

            // Access the logging manager and configure the logging level.       
            LogManager logManager = LogManager.getLogManager();
            logManager.getLogger(logger.getName()).setLevel(Level.INFO);


            // Prevent log messages from appearing in the console.
            logger.setUseParentHandlers(false);

            // Create a file handler that preserves existing logs.
            fileHandler = new FileHandler(
                    "logs/sweetcreamcafe.log", true);

            fileHandler.setLevel(Level.INFO);

            // Format log messages as readable text.
            fileHandler.setFormatter(new SimpleFormatter());

            // Attach the file handler to the logger.
            logger.addHandler(fileHandler);

        } catch (IOException | SecurityException e) {
            System.err.println("Unable to initialize application logging.");
        }
    }

    /**
     * Records general application information.
     */
    public static void info(String message) {
        logger.info(message);
    }

    /**
     * Records application warnings.
     */
    public static void warning(String message) {
        logger.warning(message);
    }

    /**
     * Records serious application errors.
     */
    public static void severe(String message) {
        logger.severe(message);
    }

    /**
     * Closes the logging file when the application exits.
     */
    public static void shutdown() {
        if (fileHandler != null) {
            logger.removeHandler(fileHandler);
            fileHandler.close();
            fileHandler = null;
        }
    }
}
