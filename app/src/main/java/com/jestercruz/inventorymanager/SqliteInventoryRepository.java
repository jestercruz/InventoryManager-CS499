package com.jestercruz.inventorymanager;

public class SqliteInventoryRepository implements InventoryRepository {

    private final DatabaseHelper databaseHelper;
    public SqliteInventoryRepository(DatabaseHelper databaseHelper) {
        this.databaseHelper = databaseHelper;
    }

    @Override
    public Integer getQuantity(int itemId) {
        return databaseHelper.getQuantity(itemId);
    }

    @Override
    public boolean updateQuantity(int itemId, int newQuantity) {
        return databaseHelper.updateQuantity(itemId, newQuantity);
    }
}
