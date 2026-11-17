package com.jestercruz.inventorymanager;

import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.ArrayList;

// Identifies the inventory items with the greatest restocking shortages.
public class RestockRanker {

    // Limits the number of recommended items to ten.
    private static final int MAX_RESULTS = 10;

    // Finds the inventory items with the greatest shortages.
    public List<RestockItem> getTopRestockItems(List<RestockItem> items) {

        // Creates a min-heap ordered by shortage, then by highest ID for ties.
        PriorityQueue<RestockItem> queue = new PriorityQueue<>(
                Comparator.comparingInt(RestockItem::getShortage)
                        .thenComparing(
                                Comparator.comparingInt(RestockItem::getItemId).reversed()
                        )
        );

        // Examine each shortage.
        for (RestockItem item : items) {

            // Keep only positive shortages.
            if (item.getShortage() > 0) {
                queue.offer(item);

                // Remove the smallest value when the queue exceeds its limit.
                if (queue.size() > MAX_RESULTS) {
                    queue.poll();
                }
            }
        }
        // Converts the priority queue into a list.
        List<RestockItem> results = new ArrayList<>(queue);

        // Sorts by highest shortage, then lowest item ID.
        results.sort(
                Comparator.comparingInt(RestockItem::getShortage)
                        .reversed()
                        .thenComparingInt(RestockItem::getItemId)
        );

        // Returns up to ten restocking recommendations.
        return results;
    }
}
