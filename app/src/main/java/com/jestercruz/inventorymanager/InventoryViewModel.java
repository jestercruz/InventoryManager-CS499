package com.jestercruz.inventorymanager;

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
}