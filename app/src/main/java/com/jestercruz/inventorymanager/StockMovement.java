
package com.jestercruz.inventorymanager;

/**
 * Represents a historical inventory quantity adjustment.
 */
public class StockMovement {

    // Store the information needed to display a stock movement.
    private final String itemName;
    private final int quantityChange;
    private final int oldQuantity;
    private final int newQuantity;
    private final String changedBy;
    private final long changedAt;

    // Initialize a stock movement using values retrieved from SQLite.
    public StockMovement(
            String itemName,
            int quantityChange,
            int oldQuantity,
            int newQuantity,
            String changedBy,
            long changedAt) {

        // Store the movement details.
        this.itemName = itemName;
        this.quantityChange = quantityChange;
        this.oldQuantity = oldQuantity;
        this.newQuantity = newQuantity;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
    }

    // Return the inventory item's name.
    public String getItemName() {
        return itemName;
    }

    // Return the number of units added or removed.
    public int getQuantityChange() {
        return quantityChange;
    }

    // Return the quantity before the adjustment.
    public int getOldQuantity() {
        return oldQuantity;
    }

    // Return the quantity after the adjustment.
    public int getNewQuantity() {
        return newQuantity;
    }

    // Return the username responsible for the adjustment.
    public String getChangedBy() {
        return changedBy;
    }

    // Return the timestamp of the adjustment.
    public long getChangedAt() {
        return changedAt;
    }
}
