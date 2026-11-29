package com.jestercruz.inventorymanager;

import java.util.ArrayList;
import java.util.List;

import android.database.Cursor;

// Implements InventoryRepository using the existing SQLite database helper.
public class SqliteInventoryRepository implements InventoryRepository {

    // Stores the database helper provided through constructor injection.
    private final DatabaseHelper databaseHelper;

    public SqliteInventoryRepository(DatabaseHelper databaseHelper) {
        this.databaseHelper = databaseHelper;
    }

    // Retrieves the current quantity through DatabaseHelper.
    @Override
    public Integer getQuantity(int itemId) {
        return databaseHelper.getQuantity(itemId);
    }

    // Delegates quantity updates to DatabaseHelper and returns its result.
    @Override
    public boolean updateQuantity(int itemId, int newQuantity) {
        return databaseHelper.updateQuantity(itemId, newQuantity);
    }

    // Delegates transactional stock adjustments to DatabaseHelper.
    @Override
    public StockAdjustmentStatus adjustStockWithHistory(
            int itemId,
            int quantityChange,
            String changedBy) {

        // Performs the quantity update and history insertion atomically.
        return databaseHelper.adjustStockWithHistory(
                itemId,
                quantityChange,
                changedBy
        );
    }

    // Retrieves inventory items for restocking recommendations.
    @Override
    public List<RestockItem> getRestockItems() {

        // Creates a list to store the inventory items.
        List<RestockItem> items = new ArrayList<>();

        // Retrieves inventory records and closes the cursor automatically.
        try (Cursor cursor = databaseHelper.getAllInventoryItems()) {

            // Reads each inventory record.
            while (cursor.moveToNext()) {

                // Gets the item information from the current record.
                int itemId = cursor.getInt(
                        cursor.getColumnIndexOrThrow("id")
                );

                String name = cursor.getString(
                        cursor.getColumnIndexOrThrow("item_name")
                );

                int quantity = cursor.getInt(
                        cursor.getColumnIndexOrThrow("quantity")
                );

                int threshold = cursor.getInt(
                        cursor.getColumnIndexOrThrow("low_stock_threshold")
                );

                // Calculates how many additional units are needed.
                int shortage = threshold - quantity;

                // Converts the database record into a RestockItem.
                RestockItem item = new RestockItem(
                        itemId, name, quantity, threshold, shortage
                );

                // Adds the inventory item to the list.
                items.add(item);
            }
        }

        // Returns the inventory items for ranking.
        return items;
    }

    /**
     * Retrieves stock movement history through DatabaseHelper.
     *
     * @return The most recent stock movements.
     */
    @Override
    public List<StockMovement> getRecentStockMovements() {

        // Delegate the history query to the SQLite database helper.
        return databaseHelper.getRecentStockMovements();
    }
}
