package com.jestercruz.inventorymanager;
import java.util.List;

/**
 * Defines the contract for retrieving and updating inventory quantities.
 *
 * Separates inventory business logic from database implementation details.
 * InventoryService can use this interface without depending directly on SQLite.
 *
 * Implementations include SqliteInventoryRepository for database access
 * and FakeInventoryRepository for unit testing.
 *
 * Documentation prepared with assistance from OpenAI ChatGPT
 * for the CS 499 software engineering enhancement.
 */
public interface InventoryRepository {

    /**
     * Retrieves the current quantity of an inventory item.
     *
     * @param itemId The unique identifier of the inventory item.
     * @return The current quantity, or null if the item does not exist.
     */
    Integer getQuantity(int itemId);

    /**
     * Updates the quantity of an existing inventory item.
     *
     * @param itemId The unique identifier of the inventory item.
     * @param newQuantity The new quantity to store.
     * @return true if the update succeeded; false otherwise.
     */
    boolean updateQuantity(int itemId, int newQuantity);

    /**
     * Adjusts stock and records its history as one database operation.
     *
     * @param itemId The inventory item being adjusted.
     * @param quantityChange The amount to add or remove.
     * @param changedBy The user responsible for the adjustment.
     * @return The result of the adjustment.
     */
    StockAdjustmentStatus adjustStockWithHistory(
            int itemId,
            int quantityChange,
            String changedBy
    );

    /**
     * Retrieves inventory items for restocking recommendations.
     *
     * @return A list of inventory items used to calculate restocking priorities.
     */
    List<RestockItem> getRestockItems();

    /**
     * Retrieves recent inventory adjustments.
     *
     * @return A list of stock movements, newest first.
     */
    List<StockMovement> getRecentStockMovements();
}

