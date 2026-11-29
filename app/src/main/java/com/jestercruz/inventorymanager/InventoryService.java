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
     * Adjusts inventory through the repository.
     *
     * @param itemId The inventory item being adjusted.
     * @param quantityChange The amount to add or remove.
     * @return The outcome of the adjustment.
     */
    public StockAdjustmentStatus adjustStock(
            int itemId,
            int quantityChange) {

        // Reuse the overloaded method when no username is supplied.
        return adjustStock(itemId, quantityChange, null);
    }

    /**
     * Adjusts inventory and records the user responsible.
     *
     * @param itemId The inventory item being adjusted.
     * @param quantityChange The amount to add or remove.
     * @param changedBy The username responsible for the adjustment.
     * @return The outcome of the adjustment.
     */
    public StockAdjustmentStatus adjustStock(
            int itemId,
            int quantityChange,
            String changedBy) {

        // Delegate the transactional adjustment to the repository.
        return repository.adjustStockWithHistory(
                itemId,
                quantityChange,
                changedBy
        );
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

    /**
     * Retrieves recent inventory stock movements.
     *
     * @return The most recent stock adjustments, newest first.
     */
    public List<StockMovement> getRecentStockMovements() {

        // Retrieve movement history through the repository interface.
        return repository.getRecentStockMovements();
    }
}
