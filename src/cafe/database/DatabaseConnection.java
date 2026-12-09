package cafe.database;

import cafe.logging.ApplicationLogger;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Manages connections to the Sweet Cream Cafe MySQL database.
 * Provides a centralized connection method for database operations.
 */
public class DatabaseConnection {

    private static final String URL =
        "jdbc:mysql://localhost:3306/sweet_cream_cafe";

    private static final String USER = "root";
    private static final String PASSWORD = System.getenv("CAFE_DB_PASSWORD");

    /**
     * Establishes and returns a connection to the database.
     */
    public static Connection getConnection() throws SQLException {

        Connection connection =
                DriverManager.getConnection(URL, USER, PASSWORD);

        // Record successful database connections.
        ApplicationLogger.info("Database connection established successfully.");

        return connection;
    }
}
