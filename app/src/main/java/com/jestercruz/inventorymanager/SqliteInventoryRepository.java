
package com.jestercruz.inventorymanager;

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
}
