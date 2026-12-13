
# Sweet Cream Café

A Java-based order management system designed to streamline café operations through menu management, customer management, order processing, financial reporting, and database integration.

## Implemented Features

### Menu Management

- View, search, and add menu items.
- Update product information and pricing.
- Manage product availability and active status.

### Customer Management

- Register and search customer records.
- Update customer information.
- Deactivate and reactivate customer accounts.

### Order Creation and Customization

- Create orders for existing customers, new customers, or guests.
- Load default drink recipes and product-specific customization options.
- Customize beverages individually or together.
- Manage shopping cart products, quantities, and customizations.
- Reorder previous purchases using current pricing and availability.
- Automatically calculate prices, customization charges, and sales tax.

### Payment Processing and Checkout

- Process cash and simulated card payments.
- Validate payment amounts and calculate change.
- Save completed transactions to the database.
- Display customer receipts after successful checkout.

### Active Orders

- View pending and preparing orders.
- Review order details and preparation instructions.
- Manage order statuses and completion timestamps.
- Cancel paid orders and issue full refunds.

### Order History

- View completed, cancelled, and refunded orders.
- Search previous orders by customer name.
- Retrieve original purchase details and customer receipts.
- Process full refunds for completed orders.
- Record refund reasons, amounts, payment methods, and processing dates.

### Reports

- Sales Summary — gross sales, refunds, net sales, and average order value.
- Order Status Report — order counts grouped by status.
- Product Sales Report — quantities sold, refunded quantities, and revenue.
- Order History Report — detailed transaction history.

All reports support predefined and custom date ranges.

### PDF Documents

- Generate branded PDF reports and customer receipts.
- Display a custom café logo, consistent styling, and color-coded order statuses.
- Include purchase details, customizations, payment totals, and applicable refund information on receipts.
- Preview, save, and print documents.
- Support automatic pagination and page numbering.

### Application Infrastructure

- MySQL database integration using JDBC.
- Prepared statements, database transactions, and data integrity constraints.
- Reusable input validation and console utilities.
- Centralized error handling and application logging.
- Separation of application functionality, business logic, and database operations.

## Planned Features

- Java Swing graphical user interface (GUI).
- Support for both console and graphical interfaces.
- Interactive dashboard, forms, and tables.
- Visual reporting with charts and graphical summaries.
- Usability improvements and code optimization.
- Comprehensive application testing.

## Technologies

- Java 23
- MySQL
- JDBC
- Apache PDFBox 3.0.8
- Eclipse IDE
- Java Logging API
- Git and GitHub

## Project Structure

| Package | Responsibility |
| --- | --- |
| `cafe` | Application entry point |
| `cafe.database` | Database connections and data access |
| `cafe.features` | Application functionality |
| `cafe.models` | Data models |
| `cafe.navigation` | Application and document navigation |
| `cafe.services` | Business logic and document generation |
| `cafe.logging` | Centralized application logging |
| `cafe.utils` | Reusable utility classes |

## Application Setup

### External Dependencies

The following libraries are included in the project's `lib/` directory:

- `mysql-connector-j-26.10.0.jar`
- `pdfbox-app-3.0.8.jar`

Ensure both libraries are included in the Java Build Path in Eclipse.

### Database Configuration

The application connects to a local MySQL database named `sweet_cream_cafe`.

Execute the following SQL scripts in MySQL Workbench in the listed order:

1. `sql/Database_Setup.sql`
2. `sql/Orders_Setup.sql`
3. `sql/Refunds_Setup.sql`

Configure the `CAFE_DB_PASSWORD` environment variable with the local MySQL password before running the application.

### Running the Application

1. Import the SweetCreamCafe project into Eclipse.
2. Verify the Java version and external dependencies.
3. Complete the database configuration.
4. Run `Main.java` to launch the application.

### Generated Files

| Directory | Contents |
| --- | --- |
| `logs/` | Application logs |
| `exports/reports/` | Saved PDF reports |
| `exports/receipts/` | Saved PDF customer receipts |

These directories are generated locally as needed and excluded from version control.

PDF preview and printing require a supported desktop environment.

## Development Status

**Module 05 - Development Phase: Develop the Back-End Database**

The core console-based application and supporting database functionality have been implemented and tested. Future development will focus on graphical interface development, visual reporting, usability improvements, and final application testing.

Developed as part of the Advanced Java Programming course at Rasmussen University.

## Author

Ariel Blackwell
