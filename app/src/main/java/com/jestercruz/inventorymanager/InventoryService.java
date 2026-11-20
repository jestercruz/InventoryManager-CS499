package com.jestercruz.inventorymanager;

import java.util.List;

/**
 * Handles the business rules for adjusting inventory quantities.
 *
 * Separates stock validation and calculations from InventoryActivity
 * so the rules can be tested without running the Android interface.
 *
 * Uses InventoryRepository for data access rather than depending
 * directly on SQLite or DatabaseHelper.
 *
 * Documentation prepared with assistance from OpenAI ChatGPT
 * for the CS 499 software engineering enhancement.
 */
public class InventoryService {

    // Store the repository dependency for retrieving and updating inventory.
    private final InventoryRepository repository;

    /**
     * Creates an inventory service using the supplied repository.
     *
     * Constructor injection allows different repository implementations
     * to be used, including a fake repository during unit testing.
     *
     * @param repository The repository used for inventory data access.
     */
    public InventoryService(InventoryRepository repository) {
        // Store the repository reference for use by the service methods.
        this.repository = repository;
    }

    /**
     * Attempts to adjust the quantity of an existing inventory item.
     *
     * Positive changes add stock, while negative changes remove stock.
     * The method validates the adjustment before saving the new quantity.
     *
     * @param itemId The unique ID of the inventory item.
     * @param quantityChange The number of units to add or remove.
     * @return A StockAdjustmentStatus describing the operation's result.
     */
    public StockAdjustmentStatus adjustStock(int itemId, int quantityChange) {

        // Reject adjustments that would not change the inventory quantity.
        if (quantityChange == 0) {
            return StockAdjustmentStatus.ZERO_ADJUSTMENT;
        }

        // Retrieve the current quantity through the repository.
        Integer currentQuantity = repository.getQuantity(itemId);

        // Reject the adjustment if the requested inventory item does not exist.
        if (currentQuantity == null) {
            return StockAdjustmentStatus.ITEM_NOT_FOUND;
        }

        // Use long arithmetic to avoid overflow during the calculation.
        long newQuantity = (long) currentQuantity + quantityChange;

        // Reject negative quantities or values exceeding the maximum int value.
        if (newQuantity < 0 || newQuantity > Integer.MAX_VALUE) {
            return StockAdjustmentStatus.INVALID_QUANTITY;
        }

        // Save the validated quantity and return a status indicating the outcome.
        if (repository.updateQuantity(itemId, (int) newQuantity)) {
            // Report that the quantity was successfully updated.
            return StockAdjustmentStatus.SUCCESS;
        }
        else {
            // Report that the repository could not save the new quantity.
            return StockAdjustmentStatus.UPDATE_FAILED;
        }
    }


    /**
     * Retrieves and ranks inventory items that need restocking.
     *
     * @return Up to ten items ordered by restocking priority.
     */
    public List<RestockItem> getTopRestockItems() {

        // Retrieves inventory data through the repository.
        List<RestockItem> items = repository.getRestockItems();

        // Creates the algorithm used to rank inventory shortages.
        RestockRanker ranker = new RestockRanker();

        // Returns the ten highest-priority restocking recommendations.
        return ranker.getTopRestockItems(items);
    }

}
