package com.jestercruz.inventorymanager;

public interface InventoryRepository {
    Integer getQuantity(int itemId);

    boolean updateQuantity(int itemId, int newQuantity);
}
