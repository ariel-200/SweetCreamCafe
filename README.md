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

### Application Infrastructure
- MySQL database integration.
- Reusable input validation and console utilities.
- Centralized error handling.
- Application logging using INFO, WARNING, and SEVERE levels.
- Prepared statements for database operations.

## Planned Features

- Graphical user interface (GUI).
- Order creation and product customization.
- Checkout and price calculation.
- Active order tracking.
- Order history and reordering.

## Technologies

- Java
- MySQL
- JDBC
- Eclipse IDE
- Java Logging API
- Git and GitHub

## Project Structure

| Package           | Responsibility                       |
| ----------------- | ------------------------------------ |
| `cafe`            | Application entry point              |
| `cafe.database`   | Database connections and data access |
| `cafe.features`   | Application functionality            |
| `cafe.models`     | Data models                          |
| `cafe.navigation` | Application navigation               |
| `cafe.logging`    | Centralized application logging      |
| `cafe.utils`      | Reusable utility classes             |

## Database Configuration

The application connects to a local MySQL database named `sweet_cream_cafe`. The database password is supplied through the `CAFE_DB_PASSWORD` environment variable.

## Development Status

Currently in development as part of the Advanced Java Programming course at Rasmussen University.

## Author

Ariel Blackwell
