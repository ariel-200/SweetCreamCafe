package cafe.models;

import java.math.BigDecimal;

/**
 * Represents an individual product on the cafe menu.
 * Stores product information retrieved from the database.
 */
public class MenuItem {

    private int menuItemId;
    private String name;
    private String description;
    private String category;
    private BigDecimal basePrice;
    private boolean available;
    private boolean active;

    /**
     * Initializes a menu item with its product information.
     */
    public MenuItem(int menuItemId, String name, String description,
                    String category, BigDecimal basePrice,
                    boolean available, boolean active) {

        this.menuItemId = menuItemId;
        this.name = name;
        this.description = description;
        this.category = category;
        this.basePrice = basePrice;
        this.available = available;
        this.active = active;
    }

    // Getter methods provide access to product information.

    public int getMenuItemId() {
        return menuItemId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public boolean isAvailable() {
        return available;
    }

    public boolean isActive() {
        return active;
    }
}
