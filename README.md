# Sweet Cream Café

A Java-based order management system designed to streamline café operations through order processing, menu management, customer management, financial reporting, and database integration.

The application supports both console and graphical interfaces, with shared business logic, database functionality, and document generation.

## Implemented Features

### Interactive Dashboard

- Display daily net sales, active orders, today's orders, and active menu products.
- Retrieve current business statistics directly from the database.
- Support manual and automatic refresh.
- Display the most recent refresh timestamp.
- Provide quick-action navigation to all six application features.

### Order Creation and Customization

- Create orders for existing customers, new customers, or guests.
- Browse menu categories and products using custom illustrated cards.
- Load default drink recipes and product-specific customization options.
- Customize beverages individually or together.
- Manage products, quantities, and customizations through a collapsible shopping cart.
- Reorder previous purchases using current pricing and availability.
- Automatically calculate prices, customization charges, and sales tax.

### Payment Processing and Checkout

- Review order details and customer information before checkout.
- Process simulated cash and card payments.
- Validate payment amounts and calculate change.
- Revalidate product availability and active status before completing checkout.
- Save orders, purchased products, customizations, and payment information to the database.
- Display customer receipts after successful checkout.

### Active Orders

- View pending and preparing orders.
- Search and filter active orders.
- Review order details and preparation instructions.
- Manage order statuses and completion timestamps.
- Cancel paid orders and issue full refunds.

### Order History

- View completed, cancelled, and refunded orders.
- Search and filter historical orders.
- Retrieve original purchase details and customer receipts.
- Process full refunds for completed orders.
- Record refund reasons, amounts, payment methods, and processing dates.
- Preserve historical product prices and customization details.

### Menu Management

- View, search, filter, and add menu products.
- Update product information and pricing.
- Manage product availability and active status.
- Automatically assign customization options and default recipes to new beverages.
- Update customization options when a product changes categories.
- Preserve existing recipes when other product information is modified.

### Customer Management

- Register and search customer records.
- Update customer contact information.
- Deactivate and reactivate customer accounts.
- Associate registered customers with orders and previous purchases.

### Reports

- Sales Summary — gross sales, refunds, net sales, and average order value.
- Order Status Report — order counts grouped by status.
- Product Sales Report — quantities sold, refunded quantities, and revenue.
- Order History Report — detailed transaction history.

All reports support predefined and custom date ranges, graphical results, and PDF document generation.

### PDF Documents

- Generate branded PDF reports and customer receipts.
- Display a custom café logo, consistent styling, and color-coded order statuses.
- Include purchase details, customizations, payment totals, and applicable refund information on receipts.
- Preview, save, and print PDF documents.
- Support automatic pagination and page numbering.

### Graphical User Interface

- Java Swing application with custom Sweet Cream Café branding.
- Interactive dashboard and six fully implemented feature screens.
- Collapsible sidebar with icon-based navigation and tooltips.
- Responsive layouts that adjust to available workspace.
- Reusable application theme, components, dialogs, and vector icons.
- Consistent colors, typography, tables, and button styling.
- Custom illustrated menu categories and product images.
- Support for switching between console and graphical interfaces without restarting the application.

### Application Infrastructure

- MySQL database integration using JDBC.
- Prepared statements, database transactions, and data integrity constraints.
- Monetary calculations using BigDecimal.
- Reusable input validation and application utilities.
- Centralized error handling and application logging.
- Separation of presentation, business logic, data models, and database operations.
- Shared application resources and services across both interfaces.

## Technologies

- Java 23
- Java Swing
- Java2D
- MySQL
- JDBC
- Apache PDFBox 3.0.8
- Eclipse IDE
- Java Logging API
- Git and GitHub

## Project Structure

| Package or Directory | Responsibility |
| --- | --- |
| `cafe` | Application entry point |
| `cafe.database` | Database connections and data access |
| `cafe.features` | Console application functionality |
| `cafe.gui` | Graphical interface, application theme, icons, and navigation |
| `cafe.gui.components` | Reusable graphical components |
| `cafe.gui.dialogs` | Interactive forms, dialogs, and document previews |
| `cafe.gui.panels` | Dashboard and graphical feature screens |
| `cafe.models` | Application data models |
| `cafe.navigation` | Console and document navigation |
| `cafe.services` | Business logic and document generation |
| `cafe.logging` | Centralized application logging |
| `cafe.utils` | Reusable utilities and shared branding |
| `src/resources/menu-images` | Custom menu product and category illustrations |
| `sql` | Database setup scripts |
| `lib` | External Java dependencies |

## Application Setup

### External Dependencies

The following libraries are included in the project's `lib/` directory:

- `mysql-connector-j-26.10.0.jar`
- `pdfbox-app-3.0.8.jar`

Ensure both libraries are included in the Java Build Path in Eclipse.

### Database Configuration

The application connects to a local MySQL database named `sweet_cream_cafe`.

For a new database installation, execute the following SQL scripts in MySQL Workbench in the listed order:

1. `sql/Database_Setup.sql`
2. `sql/Orders_Setup.sql`
3. `sql/Refunds_Setup.sql`

These scripts establish the database tables, relationships, menu products, customization options, and default drink recipes.

The initial menu contains 28 products across five categories:

- Coffee
- Tea
- Refreshers
- Bakery
- Holiday

The default database connection uses localhost, port 3306, and the MySQL root account.

Configure the `CAFE_DB_PASSWORD` environment variable with the local MySQL password before running the application.

Existing databases should not have the initial recipe setup script rerun unnecessarily, as it may reset product-specific default recipes.

### Running the Application

1. Import the SweetCreamCafe project into Eclipse.
2. Verify that Java 23 and the required external dependencies are configured.
3. Complete the database configuration.
4. Ensure the MySQL server is running.
5. Run `Main.java` to launch the application.
6. Select the console or graphical interface.

Users can switch between interfaces without restarting the application. Both interfaces provide access to the application's core operations.

### Generated Files

| Directory | Contents |
| --- | --- |
| `logs/` | Application logs |
| `exports/reports/` | Saved PDF reports |
| `exports/receipts/` | Saved PDF customer receipts |
| `bin/` | Compiled Java classes and resources |

These directories are generated locally as needed and excluded from version control.

PDF preview and printing require a supported desktop environment.

## Author

Ariel Blackwell

Developed as part of the Advanced Java Programming course at Rasmussen University.
