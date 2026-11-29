
package com.jestercruz.inventorymanager;

import android.content.Context;
import android.content.ContentValues;

import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.Cursor;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import static org.junit.Assert.*;

/**
 * Tests real SQLite operations using an isolated test database.
 */
@RunWith(AndroidJUnit4.class)
public class DatabaseHelperTest {

    // Use a separate database to protect the application's real inventory.
    private static final String TEST_DATABASE = "inventory_test.db";

    private Context context;
    private DatabaseHelper databaseHelper;

    @Before
    public void setUp() {

        // Get the application context from the test environment.
        context = InstrumentationRegistry
                .getInstrumentation()
                .getTargetContext();

        // Remove any leftover test database from a previous run.
        context.deleteDatabase(TEST_DATABASE);

        // Create the database helper using the test database.
        databaseHelper = new DatabaseHelper(context, TEST_DATABASE);
    }

    @After
    public void tearDown() {

        // Release the database connection after each test.
        databaseHelper.close();

        // Remove the test database to keep tests isolated.
        context.deleteDatabase(TEST_DATABASE);
    }

    @Test
    public void adjustStockWithHistory_updatesQuantityAndRecordsMovement() {

        // Arrange: Create an inventory item with ten units.
        assertTrue(databaseHelper.addInventoryItem(
                "Test Capacitor",
                "TEST-CAP-001",
                "Test Shelf",
                10,
                5
        ));

        // Retrieve the automatically assigned inventory ID.
        int itemId;

        // Close the Cursor automatically after reading the item.
        try (Cursor cursor = databaseHelper.getAllInventoryItems()) {

            // Verify that the test item exists.
            assertTrue(cursor.moveToFirst());

            // Read its assigned database ID.
            itemId = cursor.getInt(
                    cursor.getColumnIndexOrThrow("id")
            );
        }

        // Act: Add three units and record the responsible username.
        StockAdjustmentStatus result =
                databaseHelper.adjustStockWithHistory(
                        itemId,
                        3,
                        "test_user"
                );

        // Assert: The database operation completed successfully.
        assertEquals(StockAdjustmentStatus.SUCCESS, result);

        // Verify that the stored inventory quantity changed to thirteen.
        assertEquals(
                Integer.valueOf(13),
                databaseHelper.getQuantity(itemId)
        );

        // Retrieve the movement history from the actual database.
        List<StockMovement> movements =
                databaseHelper.getRecentStockMovements();

        // Verify that exactly one movement record was created.
        assertEquals(1, movements.size());

        // Get the newly created movement record.
        StockMovement movement = movements.get(0);

        // Verify the item name and recorded quantity change.
        assertEquals("Test Capacitor", movement.getItemName());
        assertEquals(3, movement.getQuantityChange());

        // Verify the quantities before and after the adjustment.
        assertEquals(10, movement.getOldQuantity());
        assertEquals(13, movement.getNewQuantity());

        // Verify that the correct username was recorded.
        assertEquals("test_user", movement.getChangedBy());

        // Verify that the movement includes a timestamp.
        assertTrue(movement.getChangedAt() > 0);
    }


    @Test
    public void adjustStockWithHistory_rejectsNegativeQuantity() {

        // Arrange: Create an inventory item containing five units.
        assertTrue(databaseHelper.addInventoryItem(
                "Test Resistor",
                "TEST-RES-001",
                "Test Shelf",
                5,
                3
        ));

        // Retrieve the ID assigned to the new inventory item.
        int itemId;

        // Read the test item's ID and automatically close the Cursor.
        try (Cursor cursor = databaseHelper.getAllInventoryItems()) {

            // Confirm that the item exists.
            assertTrue(cursor.moveToFirst());

            // Read the item's database ID.
            itemId = cursor.getInt(
                    cursor.getColumnIndexOrThrow("id")
            );
        }

        // Act: Attempt to remove six units when only five exist.
        StockAdjustmentStatus result =
                databaseHelper.adjustStockWithHistory(
                        itemId,
                        -6,
                        "test_user"
                );

        // Assert: The invalid adjustment must be rejected.
        assertEquals(
                StockAdjustmentStatus.INVALID_QUANTITY,
                result
        );

        // Verify that the original quantity remains unchanged.
        assertEquals(
                Integer.valueOf(5),
                databaseHelper.getQuantity(itemId)
        );

        // Verify that no movement history was created.
        assertTrue(
                databaseHelper.getRecentStockMovements().isEmpty()
        );
    }


    @Test
    public void adjustStockWithHistory_rollsBackWhenHistoryInsertFails() {

        // Arrange: Create an inventory item with ten units.
        assertTrue(databaseHelper.addInventoryItem(
                "Test LED",
                "TEST-LED-001",
                "Test Shelf",
                10,
                3
        ));

        // Retrieve the ID assigned to the test item.
        int itemId;

        // Read the inventory item and close the Cursor afterward.
        try (Cursor cursor = databaseHelper.getAllInventoryItems()) {

            // Verify that the item exists.
            assertTrue(cursor.moveToFirst());

            // Read the item's database ID.
            itemId = cursor.getInt(
                    cursor.getColumnIndexOrThrow("id")
            );
        }

        // Create a trigger that deliberately blocks history inserts.
        // This simulates a database failure after the quantity update.
        databaseHelper.getWritableDatabase().execSQL(
                "CREATE TRIGGER block_history_insert " +
                        "BEFORE INSERT ON stock_movements " +
                        "BEGIN " +
                        "SELECT RAISE(ABORT, 'Simulated history failure'); " +
                        "END"
        );

        // Act: Attempt to add five units to the inventory.
        StockAdjustmentStatus result =
                databaseHelper.adjustStockWithHistory(
                        itemId,
                        5,
                        "test_user"
                );

        // Assert: The database should report that the update failed.
        assertEquals(
                StockAdjustmentStatus.UPDATE_FAILED,
                result
        );

        // Verify that the original quantity was restored by rollback.
        assertEquals(
                Integer.valueOf(10),
                databaseHelper.getQuantity(itemId)
        );

        // Verify that no incomplete history record was saved.
        assertTrue(
                databaseHelper.getRecentStockMovements().isEmpty()
        );
    }


    @Test
    public void upgradeFromVersion2_preservesExistingData() {

        // Arrange: Simulate the database schema used by version 2.
        SQLiteOpenHelper legacyHelper = new SQLiteOpenHelper(
                context,
                TEST_DATABASE,
                null,
                2
        ) {
            @Override
            public void onCreate(SQLiteDatabase database) {

                // Recreate the original version 2 users table.
                database.execSQL(
                        "CREATE TABLE users (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                                "username TEXT UNIQUE NOT NULL, " +
                                "password_hash TEXT NOT NULL, " +
                                "password_salt TEXT NOT NULL, " +
                                "phone_number TEXT, " +
                                "sms_enabled INTEGER NOT NULL DEFAULT 0)"
                );

                // Recreate the original version 2 inventory table.
                database.execSQL(
                        "CREATE TABLE inventory (" +
                                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                                "item_name TEXT NOT NULL, " +
                                "item_number TEXT UNIQUE NOT NULL, " +
                                "location TEXT NOT NULL, " +
                                "quantity INTEGER NOT NULL CHECK(quantity >= 0), " +
                                "low_stock_threshold INTEGER NOT NULL " +
                                "CHECK(low_stock_threshold >= 0))"
                );
            }

            @Override
            public void onUpgrade(
                    SQLiteDatabase database,
                    int oldVersion,
                    int newVersion) {

                // This helper represents only the old schema.
                throw new IllegalStateException(
                        "Legacy helper should not perform upgrades."
                );
            }
        };

        // Open the old version 2 database.
        SQLiteDatabase oldDatabase = legacyHelper.getWritableDatabase();

        // Insert a sample inventory record into the old database.
        ContentValues itemValues = new ContentValues();
        itemValues.put("item_name", "Legacy Capacitor");
        itemValues.put("item_number", "LEGACY-CAP-001");
        itemValues.put("location", "Shelf A");
        itemValues.put("quantity", 12);
        itemValues.put("low_stock_threshold", 4);

        // Confirm the original inventory record was inserted.
        assertTrue(oldDatabase.insertOrThrow(
                "inventory", null, itemValues
        ) > 0);

        // Insert a sample user into the old database.
        ContentValues userValues = new ContentValues();
        userValues.put("username", "legacy_user");
        userValues.put("password_hash", "test_hash");
        userValues.put("password_salt", "test_salt");

        // Confirm the original user record was inserted.
        assertTrue(oldDatabase.insertOrThrow(
                "users", null, userValues
        ) > 0);

        // Close the legacy helper before reopening the database.
        legacyHelper.close();

        // Act: Opening with DatabaseHelper triggers migration to version 3.
        SQLiteDatabase upgradedDatabase =
                databaseHelper.getWritableDatabase();

        // Verify the database version changed successfully.
        assertEquals(3, upgradedDatabase.getVersion());

        // Confirm the original inventory record still exists.
        int itemId;

        try (Cursor cursor = upgradedDatabase.rawQuery(
                "SELECT id, quantity, low_stock_threshold " +
                        "FROM inventory WHERE item_number = ?",
                new String[]{"LEGACY-CAP-001"}
        )) {

            // Verify that migration preserved the item.
            assertTrue(cursor.moveToFirst());

            // Confirm quantity and reorder threshold were preserved.
            assertEquals(12, cursor.getInt(1));
            assertEquals(4, cursor.getInt(2));

            // Save the ID for our post-migration adjustment.
            itemId = cursor.getInt(0);
        }

        // Confirm the original user record survived migration.
        try (Cursor cursor = upgradedDatabase.rawQuery(
                "SELECT username FROM users WHERE username = ?",
                new String[]{"legacy_user"}
        )) {

            // Verify that the account still exists.
            assertTrue(cursor.moveToFirst());
            assertEquals("legacy_user", cursor.getString(0));
        }

        // Verify the new movement table was created and is initially empty.
        assertTrue(databaseHelper.getRecentStockMovements().isEmpty());

        // Test that the migrated item supports the new transaction feature.
        StockAdjustmentStatus result =
                databaseHelper.adjustStockWithHistory(
                        itemId, 2, "legacy_user"
                );

        // Confirm the upgraded database accepts the adjustment.
        assertEquals(StockAdjustmentStatus.SUCCESS, result);

        // Confirm the original quantity changed from 12 to 14.
        assertEquals(
                Integer.valueOf(14),
                databaseHelper.getQuantity(itemId)
        );

        // Confirm the new history table recorded the movement.
        List<StockMovement> movements =
                databaseHelper.getRecentStockMovements();

        assertEquals(1, movements.size());
        assertEquals(2, movements.get(0).getQuantityChange());
    }

}
