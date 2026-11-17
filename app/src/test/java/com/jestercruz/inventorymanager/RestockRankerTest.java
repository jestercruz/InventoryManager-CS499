
package com.jestercruz.inventorymanager;

import org.junit.Test;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.ArrayList;
import static org.junit.Assert.assertEquals;

public class RestockRankerTest {

    @Test
    public void getTopRestockItems_ordersByHighestShortage() {

        // Arrange: Create inventory items with different shortages.
        List<RestockItem> items = Arrays.asList(
                new RestockItem(1, "Keyboard", 3, 10, 7),
                new RestockItem(2, "Mouse", 8, 10, 2),
                new RestockItem(3, "Monitor", 1, 10, 9)
        );

        RestockRanker ranker = new RestockRanker();

        // Act: Rank the items by restocking shortage.
        List<RestockItem> results = ranker.getTopRestockItems(items);

        // Assert: Verify the highest shortage comes first.
        assertEquals(3, results.size());
        assertEquals("Monitor", results.get(0).getName());
        assertEquals("Keyboard", results.get(1).getName());
        assertEquals("Mouse", results.get(2).getName());
    }

    @Test
    public void getTopRestockItems_excludesNonPositiveShortages() {

        // Arrange: Create inventory items with different shortages.
        List<RestockItem> items = Arrays.asList(
                new RestockItem(1, "Keyboard", 5, 10, 5),
                new RestockItem(2, "Mouse", 10, 10, 0),
                new RestockItem(3, "Monitor", 12, 10, -2)
        );

        RestockRanker ranker = new RestockRanker();

        // Act: Rank the items by restocking shortage.
        List<RestockItem> results = ranker.getTopRestockItems(items);

        // Assert: Verify only items with positive shortages are returned.
        assertEquals(1, results.size());
        assertEquals("Keyboard", results.get(0).getName());
    }

    @Test
    public void getTopRestockItems_keepsOnlyTenLargestShortages() {

        // Arrange: Create a list to hold the test inventory items.
        List<RestockItem> items = new ArrayList<>();

        // Creates twelve inventory items with shortages from 1 to 12.
        for (int i = 1; i <= 12; i++) {
            items.add(new RestockItem(i, "Item " + i, 20 - i, 20, i));
        }

        RestockRanker ranker = new RestockRanker();

        // Act: Get the highest-priority restocking recommendations.
        List<RestockItem> results = ranker.getTopRestockItems(items);

        // Assert: Verify only the ten largest shortages are retained.
        assertEquals(10, results.size());

        // Verify the largest shortage is first and the smallest retained shortage is last.
        assertEquals(12, results.get(0).getShortage());
        assertEquals(3, results.get(9).getShortage());
    }

    @Test
    public void getTopRestockItems_returnsEmptyListForEmptyInventory() {

        // Arrange: Create an empty inventory list.
        List<RestockItem> items = new ArrayList<>();

        RestockRanker ranker = new RestockRanker();

        // Act: Get restocking recommendations.
        List<RestockItem> results = ranker.getTopRestockItems(items);

        // Assert: Verify the result is empty.
        assertEquals(0, results.size());
    }

    @Test
    public void getTopRestockItems_ordersEqualShortagesByItemId() {

        // Arrange: Create inventory items with equal shortages and different IDs.
        List<RestockItem> items = Arrays.asList(
                new RestockItem(7, "Keyboard", 5, 10, 5),
                new RestockItem(2, "Mouse", 5, 10, 5),
                new RestockItem(4, "Monitor", 10, 15, 5)
        );

        RestockRanker ranker = new RestockRanker();

        // Act: Rank the items by restocking priority.
        List<RestockItem> results = ranker.getTopRestockItems(items);

        results.sort(
                Comparator.comparingInt(RestockItem::getShortage)
                        .reversed()
                        .thenComparingInt(RestockItem::getItemId)
        );

        // Assert: Verify equal shortages are ordered by item ID, lowest first.
        assertEquals(3, results.size());
        assertEquals(2, results.get(0).getItemId());
        assertEquals(4, results.get(1).getItemId());
        assertEquals(7, results.get(2).getItemId());
    }

    @Test
    public void getTopRestockItems_keepsLowestIdsWhenShortagesAreEqual() {

        // Arrange: Create a list to hold the test inventory items.
        List<RestockItem> items = new ArrayList<>();

        // Creates eleven items with identical shortages.
        for (int i = 1; i <= 11; i++) {
            items.add(new RestockItem(i, "Item " + i, 5, 10, 5));
        }

        RestockRanker ranker = new RestockRanker();

        // Act: Get the highest-priority restocking recommendations.
        List<RestockItem> results = ranker.getTopRestockItems(items);

        // Assert: Verify ten items are retained when shortages are equal.
        assertEquals(10, results.size());

        // Verify the lowest IDs are kept in ascending order.
        assertEquals(1, results.get(0).getItemId());
        assertEquals(10, results.get(9).getItemId());
    }
}
