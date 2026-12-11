# Sweet Cream Café

A Java-based order management system designed to streamline café operations through menu management, customer management, order processing, and database integration.

## Implemented Features

### Menu Management
- View and search menu items.
- Add new products.
- Update product information and pricing.
- Manage product availability and active status.

### Customer Management
- Register new customers.
- Search customer records.
- Update customer information.
- Deactivate and reactivate customer accounts.

### Order Creation and Customization
- Create orders for existing customers, new customers, or guests.
- Load default drink recipes and product-specific customization options.
- Customize beverages individually or together.
- Manage shopping cart quantities, customizations, and product selections.
- Automatically calculate prices, customization charges, and sales tax.

### Payment Processing and Checkout
- Process cash and simulated card payments.
- Validate payment amounts and calculate change.
- Display customer receipts.
- Save orders, purchased products, and customizations using database transactions.

### Active Orders
- View pending and preparing orders.
- Review order details and preparation instructions.
- Update order statuses from Pending to Preparing to Completed.
- Record order completion timestamps.

### Order History
- View completed orders.
- Search previous orders by customer name.
- Retrieve original purchase details, customizations, and payment information.

### Reports
- Sales Summary
- Order Status Report
- Product Sales Report
- Order History Report

### Application Infrastructure
- MySQL database integration.
- Reusable input validation and console utilities.
- Centralized error handling.
- Application logging using INFO, WARNING, and SEVERE levels.
- Prepared statements for database operations.
- Reusable business logic and data access methods.

## Planned Features

- Graphical user interface (GUI).
- Reordering previous purchases.
- Post-payment order cancellation and refunds.
- Additional database integration and final application testing.

## Technologies

- Java 23
- MySQL
- JDBC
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
| `cafe.navigation` | Application navigation |
| `cafe.services` | Business logic and order processing |
| `cafe.logging` | Centralized application logging |
| `cafe.utils` | Reusable utility classes |

## Database Configuration

The application connects to a local MySQL database named `sweet_cream_cafe`.

Execute the following SQL scripts in MySQL Workbench in the listed order:

1. `sql/Database_Setup.sql`
2. `sql/Orders_Setup.sql`

Configure the `CAFE_DB_PASSWORD` environment variable with the local MySQL password before running the application.

## Development Status

Module 04 - Development Phase: Include Version Control

The core console-based order management functionality has been implemented and tested. Future development will focus on the graphical user interface, remaining functionality, and final application testing.

Developed as part of the Advanced Java Programming course at Rasmussen University.

## Author

Ariel Blackwell
