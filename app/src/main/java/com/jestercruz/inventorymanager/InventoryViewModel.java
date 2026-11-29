package com.jestercruz.inventorymanager;

import java.util.List;

import androidx.lifecycle.ViewModel;

// Connects the inventory screen to the stock-adjustment business logic.
public class InventoryViewModel extends ViewModel {

    // Stores the service responsible for validating stock adjustments.
    private final InventoryService inventoryService;

    // Receives the service through constructor injection.
    public InventoryViewModel(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    // Passes stock adjustment requests to the service.
    public StockAdjustmentStatus adjustStock(int itemId, int quantityChange) {
        return inventoryService.adjustStock(itemId, quantityChange);
    }

    // Passes stock adjustments and the username to InventoryService.
    public StockAdjustmentStatus adjustStock(
            int itemId,
            int quantityChange,
            String changedBy) {

        // Delegates the operation to the service layer.
        return inventoryService.adjustStock(
                itemId,
                quantityChange,
                changedBy
        );
    }

    // Retrieves the top restocking recommendations from the service.
    public List<RestockItem> getTopRestockItems() {
        return inventoryService.getTopRestockItems();
    }

    /**
     * Provides recent stock movement history to the inventory screen.
     *
     * @return The most recent stock adjustments.
     */
    public List<StockMovement> getRecentStockMovements() {

        // Delegate the history request to InventoryService.
        return inventoryService.getRecentStockMovements();
    }

}