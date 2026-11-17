package com.jestercruz.inventorymanager;

public class RestockItem {
    private final int itemId;
    private final String name;
    private final int quantity;
    private final int threshold;
    private final int shortage;

    public RestockItem(int itemId, String name, int quantity, int threshold, int shortage) {
        this.itemId = itemId;
        this.name = name;
        this.quantity = quantity;
        this.threshold = threshold;
        this.shortage = shortage;
    }

    public String getName() {
        return name;
    }

    public int getShortage() {
        return shortage;
    }

    public int getItemId() {
        return itemId;
    }

    public int getQuantity() {
        return quantity;
    }

    public int getThreshold() {
        return threshold;
    }
}
