package com.inventory.app.models;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * InventoryItem.java - Model class representing an item in the inventory.
 * 
 * This class encapsulates all data related to a single inventory item.
 * Each item belongs to a specific user (identified by userId) to support
 * multi-user functionality.
 * 
 * Database Table: inventory_items
 * - id: Primary key, auto-increment
 * - user_id: Foreign key to users table
 * - name: Item name (required)
 * - description: Optional description
 * - quantity: Current stock quantity
 * - price: Unit price
 * - low_stock_threshold: Alert threshold
 * @author Daniel Richmond
 * @version 2.0
 */
public class InventoryItem {

    // ==================== Fields ====================
    
    /** Unique identifier for the item (primary key in database) */
    private long id;
    
    /** Foreign key linking to the user who owns this item */
    private long userId;
    
    /** Name of the inventory item (required field) */
    private String name;
    
    /** Optional description providing additional details */
    private String description;
    
    /** Current quantity in stock */
    private int quantity;
    
    /** Unit price of the item */
    private double price;
    
    /** 
     * Threshold below which the item is considered "low stock"
     * Default value is 5 units
     */
    private int lowStockThreshold;
    
    /** Timestamp when the item was first added to inventory */
    private long createdAt;
    
    /** Timestamp of the most recent update to this item */
    private long updatedAt;

    // ==================== Constructors ====================
    
    /**
     * Default constructor - initializes timestamps and default threshold.
     */
    public InventoryItem() {
        this.lowStockThreshold = 5; // Default low stock threshold
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }

    /**
     * Constructor for creating a new inventory item with essential fields.
     * 
     * @param name Item name
     * @param quantity Initial stock quantity
     * @param price Unit price
     */
    public InventoryItem(String name, int quantity, double price) {
        this();
        this.name = name;
        this.quantity = quantity;
        this.price = price;
    }

    /**
     * Constructor for creating an item with all basic details.
     * 
     * @param name Item name
     * @param description Optional description
     * @param quantity Initial stock quantity
     * @param price Unit price
     * @param lowStockThreshold Custom low stock threshold
     */
    public InventoryItem(String name, String description, int quantity, 
                         double price, int lowStockThreshold) {
        this();
        this.name = name;
        this.description = description;
        this.quantity = quantity;
        this.price = price;
        this.lowStockThreshold = lowStockThreshold;
    }

    /**
     * Full constructor for loading from database.
     * 
     * @param id Database primary key
     * @param userId Owner's user ID
     * @param name Item name
     * @param description Optional description
     * @param quantity Current quantity
     * @param price Unit price
     * @param lowStockThreshold Low stock alert threshold
     * @param createdAt Creation timestamp
     * @param updatedAt Last update timestamp
     */
    public InventoryItem(long id, long userId, String name, String description,
                         int quantity, double price, int lowStockThreshold,
                         long createdAt, long updatedAt) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.description = description;
        this.quantity = quantity;
        this.price = price;
        this.lowStockThreshold = lowStockThreshold;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // ==================== Getters and Setters ====================

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        this.updatedAt = System.currentTimeMillis();
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
        this.updatedAt = System.currentTimeMillis();
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
        this.updatedAt = System.currentTimeMillis();
    }

    public int getLowStockThreshold() {
        return lowStockThreshold;
    }

    public void setLowStockThreshold(int lowStockThreshold) {
        this.lowStockThreshold = lowStockThreshold;
        this.updatedAt = System.currentTimeMillis();
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    // ==================== Utility Methods ====================

    /**
     * Checks if the item's current quantity is at or below the low stock threshold.
     * This is used to trigger low stock alerts and display warnings in the UI.
     * 
     * @return true if quantity <= lowStockThreshold, false otherwise
     */
    public boolean isLowStock() {
        return quantity <= lowStockThreshold;
    }

    /**
     * Formats the price as a currency string using US locale.
     * Example: 29.99 becomes "$29.99"
     * 
     * @return Formatted price string with currency symbol
     */
    public String getFormattedPrice() {
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(Locale.US);
        return currencyFormat.format(price);
    }

    /**
     * Calculates the total value of this item (price × quantity).
     * Useful for inventory valuation reports.
     * 
     * @return Total value of current stock
     */
    public double getTotalValue() {
        return price * quantity;
    }

    /**
     * Formats the total value as a currency string.
     * 
     * @return Formatted total value with currency symbol
     */
    public String getFormattedTotalValue() {
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(Locale.US);
        return currencyFormat.format(getTotalValue());
    }

    /**
     * Checks if the item has a description.
     * 
     * @return true if description is non-null and non-empty
     */
    public boolean hasDescription() {
        return description != null && !description.trim().isEmpty();
    }

    /**
     * Updates the item's timestamp to current time.
     * Should be called before any database update operation.
     */
    public void markAsUpdated() {
        this.updatedAt = System.currentTimeMillis();
    }

    /**
     * String representation for debugging purposes.
     * 
     * @return String describing the inventory item
     */
    @Override
    public String toString() {
        return "InventoryItem{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", quantity=" + quantity +
                ", price=" + price +
                ", isLowStock=" + isLowStock() +
                '}';
    }

    /**
     * Equality check based on database ID.
     * Two items are equal if they have the same ID.
     * 
     * @param o Object to compare
     * @return true if equal, false otherwise
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        InventoryItem that = (InventoryItem) o;
        return id == that.id;
    }

    /**
     * Hash code based on database ID.
     * 
     * @return Hash code value
     */
    @Override
    public int hashCode() {
        return Long.hashCode(id);
    }
}
