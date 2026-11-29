
package com.jestercruz.inventorymanager;

import java.util.ArrayList;
import java.util.List;

// Provides the annotation that identifies a JUnit test method.
import org.junit.Test;

// Provides assertion methods for checking expected results.
import static org.junit.Assert.assertEquals;

/**
 * Tests the inventory stock-adjustment business rules in InventoryService.
 *
 * Uses a fake repository to test inventory operations without requiring
 * an actual SQLite database or Android emulator.
 *
 * Documentation comments prepared with assistance from OpenAI ChatGPT
 * for the CS 499 software engineering enhancement.
 */
public class InventoryServiceTest {

    /**
     * Verifies that an adjustment of zero is rejected because
     * it would not change the inventory quantity.
     */
    @Test
    public void zeroAdjustmentReturnsZeroAdjustment() {
        // Arrange: Create a fake repository and inject it into the service.
        FakeInventoryRepository repository = new FakeInventoryRepository();
        InventoryService service = new InventoryService(repository);

        // Act: Request a stock adjustment of zero units.
        StockAdjustmentStatus result = service.adjustStock(1, 0);

        // Assert: Verify that the service rejects the adjustment.
        assertEquals(StockAdjustmentStatus.ZERO_ADJUSTMENT, result);
    }

    /**
     * Verifies that adding five units increases the stored quantity
     * from 10 to 15 and returns a successful adjustment status.
     */
    @Test
    public void addingFiveUnitsUpdatesQuantity() {
        // Arrange: Create a repository with an initial quantity of 10.
        FakeInventoryRepository repository = new FakeInventoryRepository();
        InventoryService service = new InventoryService(repository);

        // Act: Add five units to inventory item 1.
        StockAdjustmentStatus result = service.adjustStock(1, 5);

        // Assert: Verify success and confirm the updated quantity.
        assertEquals(StockAdjustmentStatus.SUCCESS, result);
        assertEquals(Integer.valueOf(15), repository.getQuantity(1));
    }

    /**
     * Verifies that removing three units decreases the stored quantity
     * from 10 to 7 without producing an invalid inventory value.
     */
    @Test
    public void removingThreeUnitsUpdatesQuantity() {
        // Arrange: Create a repository with an initial quantity of 10.
        FakeInventoryRepository repository = new FakeInventoryRepository();
        InventoryService service = new InventoryService(repository);

        // Act: Remove three units from inventory item 1.
        StockAdjustmentStatus result = service.adjustStock(1, -3);

        // Assert: Verify success and confirm the remaining quantity.
        assertEquals(StockAdjustmentStatus.SUCCESS, result);
        assertEquals(Integer.valueOf(7), repository.getQuantity(1));
    }

    /**
     * Verifies that an adjustment resulting in negative inventory
     * is rejected without changing the original quantity.
     */
    @Test
    public void removingTooManyUnitsDoesNotChangeQuantity() {
        // Arrange: Create a repository containing 10 units.
        FakeInventoryRepository repository = new FakeInventoryRepository();
        InventoryService service = new InventoryService(repository);

        // Act: Attempt to remove 15 units when only 10 are available.
        StockAdjustmentStatus result = service.adjustStock(1, -15);

        // Assert: Verify rejection and confirm that no stock was removed.
        assertEquals(StockAdjustmentStatus.INVALID_QUANTITY, result);
        assertEquals(Integer.valueOf(10), repository.getQuantity(1));
    }

    /**
     * Verifies that adjustments to nonexistent inventory records
     * are rejected without affecting existing inventory.
     */
    @Test
    public void missingItemReturnsItemNotFound() {
        // Arrange: Create a fake repository containing only item 1.
        FakeInventoryRepository repository = new FakeInventoryRepository();
        InventoryService service = new InventoryService(repository);

        // Act: Attempt to adjust nonexistent item 999.
        StockAdjustmentStatus result = service.adjustStock(999, 5);

        // Assert: Verify the missing-item status and unchanged inventory.
        assertEquals(StockAdjustmentStatus.ITEM_NOT_FOUND, result);
        assertEquals(Integer.valueOf(10), repository.getQuantity(1));
    }

    /**
     * Tests integer overflow protection at the maximum valid int value.
     *
     * Adding one unit beyond Integer.MAX_VALUE must be rejected without
     * modifying the stored quantity.
     */
    @Test
    public void addingBeyondMaxIntegerDoesNotChangeQuantity() {

        // Arrange: Create a repository and service for testing.
        FakeInventoryRepository repository = new FakeInventoryRepository();
        InventoryService service = new InventoryService(repository);

        // Set the starting quantity to the maximum 32-bit signed integer.
        repository.updateQuantity(1, Integer.MAX_VALUE);

        // Act: Attempt to increase the quantity beyond the valid int range.
        StockAdjustmentStatus result = service.adjustStock(1, 1);

        // Assert: Verify overflow prevention and unchanged stored quantity.
        assertEquals(StockAdjustmentStatus.INVALID_QUANTITY, result);
        assertEquals(Integer.valueOf(Integer.MAX_VALUE), repository.getQuantity(1));
    }

    /**
     * Verifies that the service reports a failed repository update
     * and preserves the original quantity when storage rejects the change.
     */
    @Test
    public void failedUpdateDoesNotChangeQuantity() {
        // Arrange: Create a fake repository configured to reject updates.
        FakeInventoryRepository repository = new FakeInventoryRepository();
        repository.allowUpdates = false;

        // Create the service using the failure-configured repository.
        InventoryService service = new InventoryService(repository);

        // Act: Attempt to increase the inventory quantity by five.
        StockAdjustmentStatus result = service.adjustStock(1, 5);

        // Assert: Verify the failure status and unchanged inventory.
        assertEquals(StockAdjustmentStatus.UPDATE_FAILED, result);
        assertEquals(Integer.valueOf(10), repository.getQuantity(1));
    }


    @Test
    public void getTopRestockItems_returnsRankedRecommendations() {

        // Arrange: Create a fake repository and service with test inventory data.
        FakeInventoryRepository repository = new FakeInventoryRepository();
        InventoryService service = new InventoryService(repository);

        // Add three fake RestockItem objects.
        repository.restockItems.add(
                new RestockItem(1, "Keyboard", 3, 10, 7)
        );
        repository.restockItems.add(
                new RestockItem(2, "Mouse", 8, 10, 2)
        );
        repository.restockItems.add(
                new RestockItem(3, "Monitor", 1, 10, 9)
        );

        // Act: Retrieve the ranked recommendations through InventoryService.
        List<RestockItem> results = service.getTopRestockItems();

        // Assert: Verify the recommendations are ranked correctly.
        assertEquals(3, results.size());
        assertEquals(9, results.get(0).getShortage());
        assertEquals(7, results.get(1).getShortage());
        assertEquals(2, results.get(2).getShortage());
    }


    /**
     * Simulates inventory storage without using SQLite.
     *
     * Contains a single inventory item with ID 1 and an initial
     * quantity of 10. Updates can be disabled to simulate a failure.
     *
     * This implementation allows service tests to run independently
     * of Android database components.
     */
    private static class FakeInventoryRepository implements InventoryRepository {

        // Stores the simulated quantity, which can change during tests.
        private Integer quantity = 10;

        // Controls whether simulated database updates are allowed.
        private boolean allowUpdates = true;

        // Stores inventory items supplied by the unit tests.
        private final List<RestockItem> restockItems = new ArrayList<>();

        /**
         * Retrieves the simulated inventory quantity.
         *
         * Returns null when the requested item ID does not exist.
         */
        @Override
        public Integer getQuantity(int itemId) {
            // Only item ID 1 exists in this fake repository.
            if (itemId !=1) {
                return null;
            }
            else {
                // Return the current quantity for the existing item.
                return quantity;
            }
        }

        /**
         * Simulates updating the stored inventory quantity.
         *
         * Returns false when updates are disabled, allowing tests
         * to verify that InventoryService handles failed operations.
         */
        @Override
        public boolean updateQuantity(int itemId, int newQuantity) {
            // Simulate an unsuccessful database update.
            if (!allowUpdates) {
                return false;
            }

            // Save the new quantity in memory.
            quantity = newQuantity;

            // Report that the simulated update succeeded.
            return true;

        }


        /**
         * Retrieves simulated inventory items for restocking tests.
         *
         * @return A list of inventory items supplied by the tests.
         */
        @Override
        public List<RestockItem> getRestockItems() {

            // Returns the simulated inventory data.
            return restockItems;
        }

        // Simulates transactional stock adjustments without using SQLite.
        @Override
        public StockAdjustmentStatus adjustStockWithHistory(
                int itemId,
                int quantityChange,
                String changedBy) {

            // Reject adjustments that do not change the quantity.
            if (quantityChange == 0) {
                return StockAdjustmentStatus.ZERO_ADJUSTMENT;
            }

            // Retrieve the existing quantity from the fake repository.
            Integer currentQuantity = getQuantity(itemId);

            // Reject adjustments to nonexistent inventory items.
            if (currentQuantity == null) {
                return StockAdjustmentStatus.ITEM_NOT_FOUND;
            }

            // Calculate using long to avoid integer overflow.
            long newQuantity = (long) currentQuantity + quantityChange;

            // Reject negative quantities and integer overflow.
            if (newQuantity < 0 || newQuantity > Integer.MAX_VALUE) {
                return StockAdjustmentStatus.INVALID_QUANTITY;
            }

            // Simulate a failed update or save the validated quantity.
            if (!updateQuantity(itemId, (int) newQuantity)) {
                return StockAdjustmentStatus.UPDATE_FAILED;
            }

            // Report a successful simulated adjustment.
            return StockAdjustmentStatus.SUCCESS;
        }

        /**
         * Provides an empty movement history for unit testing.
         *
         * @return An empty list of stock movements.
         */
        @Override
        public List<StockMovement> getRecentStockMovements() {

            // Return an empty list because these tests do not use SQLite history.
            return new ArrayList<>();
        }
    }
}