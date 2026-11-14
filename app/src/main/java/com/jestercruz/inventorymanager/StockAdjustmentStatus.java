package com.jestercruz.inventorymanager;

// Defines the possible outcomes of an inventory stock adjustment.
public enum StockAdjustmentStatus {
    SUCCESS,
    ZERO_ADJUSTMENT,
    ITEM_NOT_FOUND,
    INVALID_QUANTITY,
    UPDATE_FAILED
}
