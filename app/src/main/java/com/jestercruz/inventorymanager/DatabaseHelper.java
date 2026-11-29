package com.jestercruz.inventorymanager;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Base64;

import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import java.util.ArrayList;
import java.util.List;

// Handles the app's SQLite database.
public class DatabaseHelper extends SQLiteOpenHelper {

    // Database information.
    private static final String DATABASE_NAME = "inventory_manager.db";

    // Version 3 introduces the stock movement history table.
    private static final int DATABASE_VERSION = 3;

    // Users table.
    private static final String TABLE_USERS = "users";
    private static final String USER_ID = "id";
    private static final String USERNAME = "username";
    private static final String PASSWORD_HASH = "password_hash";
    private static final String PASSWORD_SALT = "password_salt";
    private static final String PHONE_NUMBER = "phone_number";
    private static final String SMS_ENABLED = "sms_enabled";

    // Inventory table.
    private static final String TABLE_INVENTORY = "inventory";
    private static final String ITEM_ID = "id";
    private static final String ITEM_NAME = "item_name";
    private static final String ITEM_NUMBER = "item_number";
    private static final String ITEM_LOCATION = "location";
    private static final String ITEM_QUANTITY = "quantity";
    private static final String LOW_STOCK_THRESHOLD = "low_stock_threshold";

    // Stores the name of the table that records stock changes.
    private static final String TABLE_STOCK_MOVEMENTS = "stock_movements";

    // Password hashing settings.
    private static final int SALT_LENGTH = 16;
    private static final int HASH_LENGTH = 256;
    private static final int HASH_ITERATIONS = 120000;


    // Creates the database helper for normal application use.
    public DatabaseHelper(Context context) {

        // Use the application's regular inventory database.
        this(context, DATABASE_NAME);
    }

    // Allows tests to use a separate database file.
    DatabaseHelper(Context context, String databaseName) {

        // Open the specified database using the current schema version.
        super(context, databaseName, null, DATABASE_VERSION);
    }


    @Override
    public void onCreate(SQLiteDatabase database) {

        // Creates the users table.
        String createUsersTable =
                "CREATE TABLE " + TABLE_USERS + " (" +
                        USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        USERNAME + " TEXT UNIQUE NOT NULL, " +
                        PASSWORD_HASH + " TEXT NOT NULL, " +
                        PASSWORD_SALT + " TEXT NOT NULL, " +
                        PHONE_NUMBER + " TEXT, " +
                        SMS_ENABLED + " INTEGER NOT NULL DEFAULT 0)";

        // Creates the inventory table.
        String createInventoryTable =
                "CREATE TABLE " + TABLE_INVENTORY + " (" +
                        ITEM_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        ITEM_NAME + " TEXT NOT NULL, " +
                        ITEM_NUMBER + " TEXT UNIQUE NOT NULL, " +
                        ITEM_LOCATION + " TEXT NOT NULL, " +
                        ITEM_QUANTITY + " INTEGER NOT NULL CHECK (" +
                        ITEM_QUANTITY + " >= 0), " +
                        LOW_STOCK_THRESHOLD + " INTEGER NOT NULL CHECK (" +
                        LOW_STOCK_THRESHOLD + " >= 0))";

        // Adds both tables to the database.
        database.execSQL(createUsersTable);
        database.execSQL(createInventoryTable);

        // Creates stock movement history for newly installed databases.
        createStockMovementsTable(database);
    }

    @Override
    public void onUpgrade(
            SQLiteDatabase database,
            int oldVersion,
            int newVersion) {

        if (oldVersion < 3) {
            createStockMovementsTable(database);
        }
    }

    @Override
    public void onConfigure(SQLiteDatabase database) {

        // Apply the default SQLiteOpenHelper configuration.
        super.onConfigure(database);

        // Enforce relationships between inventory and movement records.
        database.setForeignKeyConstraintsEnabled(true);
    }

    // Creates a new user account.
    public boolean addUser(String username, String password) {

        // Opens the database for writing.
        SQLiteDatabase database = getWritableDatabase();

        // Creates a unique salt for the password.
        byte[] salt = createSalt();

        // Creates the password hash.
        String passwordHash = hashPassword(password, salt);

        // Converts the salt into text for storage.
        String saltText = Base64.encodeToString(
                salt,
                Base64.NO_WRAP
        );

        // Stores the new user's information.
        ContentValues values = new ContentValues();
        values.put(USERNAME, username);
        values.put(PASSWORD_HASH, passwordHash);
        values.put(PASSWORD_SALT, saltText);

        // Adds the user to the database.
        long result = database.insert(
                TABLE_USERS,
                null,
                values
        );

        return result != -1;
    }

    // Checks whether the username and password match an account.
    public boolean checkUser(String username, String password) {

        // Opens the database for reading.
        SQLiteDatabase database = getReadableDatabase();

        // Finds the account for the entered username.
        Cursor cursor = database.query(
                TABLE_USERS,
                new String[]{
                        PASSWORD_HASH,
                        PASSWORD_SALT
                },
                USERNAME + " = ?",
                new String[]{username},
                null,
                null,
                null
        );

        // Returns false if the username does not exist.
        if (!cursor.moveToFirst()) {
            cursor.close();
            return false;
        }

        // Gets the saved password information.
        String savedHash = cursor.getString(
                cursor.getColumnIndexOrThrow(PASSWORD_HASH)
        );

        String savedSaltText = cursor.getString(
                cursor.getColumnIndexOrThrow(PASSWORD_SALT)
        );

        // Closes the search results.
        cursor.close();

        // Converts the saved salt back into bytes.
        byte[] savedSalt = Base64.decode(
                savedSaltText,
                Base64.NO_WRAP
        );

        // Hashes the entered password using the saved salt.
        String enteredHash = hashPassword(
                password,
                savedSalt
        );

        // Converts both hashes into bytes.
        byte[] savedHashBytes = Base64.decode(
                savedHash,
                Base64.NO_WRAP
        );

        byte[] enteredHashBytes = Base64.decode(
                enteredHash,
                Base64.NO_WRAP
        );

        // Checks whether the hashes match.
        return MessageDigest.isEqual(
                savedHashBytes,
                enteredHashBytes
        );
    }

    // Checks whether a username already exists.
    public boolean usernameExists(String username) {

        // Opens the database for reading.
        SQLiteDatabase database = getReadableDatabase();

        // Searches for the username.
        Cursor cursor = database.query(
                TABLE_USERS,
                new String[]{USER_ID},
                USERNAME + " = ?",
                new String[]{username},
                null,
                null,
                null
        );

        // Checks whether the username was found.
        boolean exists = cursor.getCount() > 0;

        // Closes the search results.
        cursor.close();

        return exists;
    }

    // Saves a user's SMS settings.
    public boolean updateSmsSettings(
            String username,
            String phoneNumber,
            boolean enabled) {

        // Opens the database for writing.
        SQLiteDatabase database = getWritableDatabase();

        // Stores the SMS settings.
        ContentValues values = new ContentValues();
        values.put(PHONE_NUMBER, phoneNumber);
        values.put(SMS_ENABLED, enabled ? 1 : 0);

        // Updates the matching user.
        int rowsUpdated = database.update(
                TABLE_USERS,
                values,
                USERNAME + " = ?",
                new String[]{username}
        );

        return rowsUpdated > 0;
    }

    // Gets the saved phone number for a user.
    public String getPhoneNumber(String username) {

        // Opens the database for reading.
        SQLiteDatabase database = getReadableDatabase();

        // Finds the user's phone number.
        Cursor cursor = database.query(
                TABLE_USERS,
                new String[]{PHONE_NUMBER},
                USERNAME + " = ?",
                new String[]{username},
                null,
                null,
                null
        );

        // Returns an empty value if the user was not found.
        if (!cursor.moveToFirst()) {
            cursor.close();
            return "";
        }

        // Gets the saved phone number.
        String phoneNumber = cursor.getString(
                cursor.getColumnIndexOrThrow(PHONE_NUMBER)
        );

        // Closes the search results.
        cursor.close();

        // Handles an account without a saved phone number.
        if (phoneNumber == null) {
            return "";
        }

        return phoneNumber;
    }

    // Checks whether SMS notifications are enabled.
    public boolean isSmsEnabled(String username) {

        // Opens the database for reading.
        SQLiteDatabase database = getReadableDatabase();

        // Finds the user's SMS setting.
        Cursor cursor = database.query(
                TABLE_USERS,
                new String[]{SMS_ENABLED},
                USERNAME + " = ?",
                new String[]{username},
                null,
                null,
                null
        );

        // Returns false if the user was not found.
        if (!cursor.moveToFirst()) {
            cursor.close();
            return false;
        }

        // Gets the saved setting.
        int enabled = cursor.getInt(
                cursor.getColumnIndexOrThrow(SMS_ENABLED)
        );

        // Closes the search results.
        cursor.close();

        return enabled == 1;
    }

    // Adds a new inventory item.
    public boolean addInventoryItem(
            String name,
            String itemNumber,
            String location,
            int quantity,
            int lowStockThreshold) {

        // Prevents negative inventory values.
        if (quantity < 0 || lowStockThreshold < 0) {
            return false;
        }

        // Opens the database for writing.
        SQLiteDatabase database = getWritableDatabase();

        // Stores the inventory information.
        ContentValues values = new ContentValues();
        values.put(ITEM_NAME, name);
        values.put(ITEM_NUMBER, itemNumber);
        values.put(ITEM_LOCATION, location);
        values.put(ITEM_QUANTITY, quantity);
        values.put(
                LOW_STOCK_THRESHOLD,
                lowStockThreshold
        );

        // Adds the item to the database.
        long result = database.insert(
                TABLE_INVENTORY,
                null,
                values
        );

        return result != -1;
    }

    // Gets all inventory items.
    public Cursor getAllInventoryItems() {

        // Opens the database for reading.
        SQLiteDatabase database = getReadableDatabase();

        // Returns every inventory record.
        return database.query(
                TABLE_INVENTORY,
                null,
                null,
                null,
                null,
                null,
                ITEM_NAME + " ASC"
        );
    }

    // Updates an item's quantity.
    public boolean updateQuantity(int itemId, int quantity) {

        // Prevents a negative quantity.
        if (quantity < 0) {
            return false;
        }

        // Opens the database for writing.
        SQLiteDatabase database = getWritableDatabase();

        // Stores the new quantity.
        ContentValues values = new ContentValues();
        values.put(ITEM_QUANTITY, quantity);

        // Updates the matching inventory item.
        int rowsUpdated = database.update(
                TABLE_INVENTORY,
                values,
                ITEM_ID + " = ?",
                new String[]{String.valueOf(itemId)}
        );

        return rowsUpdated > 0;
    }

    /**
     * Adjusts inventory and records the movement in one transaction.
     *
     * Both database changes must succeed before they are committed.
     *
     * @param itemId The inventory item to update.
     * @param quantityChange The number of units to add or remove.
     * @param changedBy The username responsible for the adjustment.
     * @return The outcome of the stock adjustment.
     */
    public StockAdjustmentStatus adjustStockWithHistory(
            int itemId,
            int quantityChange,
            String changedBy) {

        // Reject adjustments that do not change the stock.
        if (quantityChange == 0) {
            return StockAdjustmentStatus.ZERO_ADJUSTMENT;
        }

        // Open the database for writing.
        SQLiteDatabase database = getWritableDatabase();

        // Start a transaction to protect both database operations.
        database.beginTransaction();

        try {

            // Store the original item information.
            String itemName;
            String itemNumber;
            int oldQuantity;

            // Read the current item while the transaction is active.
            try (Cursor cursor = database.query(
                    TABLE_INVENTORY,
                    new String[]{ITEM_NAME, ITEM_NUMBER, ITEM_QUANTITY},
                    ITEM_ID + " = ?",
                    new String[]{String.valueOf(itemId)},
                    null, null, null
            )) {

                // Reject the adjustment if the item does not exist.
                if (!cursor.moveToFirst()) {
                    return StockAdjustmentStatus.ITEM_NOT_FOUND;
                }

                // Read the item's original information.
                itemName = cursor.getString(
                        cursor.getColumnIndexOrThrow(ITEM_NAME)
                );

                itemNumber = cursor.getString(
                        cursor.getColumnIndexOrThrow(ITEM_NUMBER)
                );

                oldQuantity = cursor.getInt(
                        cursor.getColumnIndexOrThrow(ITEM_QUANTITY)
                );
            }

            // Use long arithmetic to prevent integer overflow.
            long calculatedQuantity =
                    (long) oldQuantity + quantityChange;

            // Prevent negative quantities and integer overflow.
            if (calculatedQuantity < 0 ||
                    calculatedQuantity > Integer.MAX_VALUE) {
                return StockAdjustmentStatus.INVALID_QUANTITY;
            }

            // Convert the validated quantity back into an integer.
            int newQuantity = (int) calculatedQuantity;

            // Prepare the updated inventory quantity.
            ContentValues inventoryValues = new ContentValues();
            inventoryValues.put(ITEM_QUANTITY, newQuantity);

            // Update the inventory record inside the transaction.
            int rowsUpdated = database.update(
                    TABLE_INVENTORY,
                    inventoryValues,
                    ITEM_ID + " = ?",
                    new String[]{String.valueOf(itemId)}
            );

            // Reject the operation if exactly one item was not updated.
            if (rowsUpdated != 1) {
                return StockAdjustmentStatus.UPDATE_FAILED;
            }

            // Prepare the stock movement history record.
            ContentValues movementValues = new ContentValues();

            // Record which inventory item changed.
            movementValues.put("item_id", itemId);
            movementValues.put("item_name", itemName);
            movementValues.put("item_number", itemNumber);

            // Record the adjustment and quantities.
            movementValues.put("quantity_change", quantityChange);
            movementValues.put("old_quantity", oldQuantity);
            movementValues.put("new_quantity", newQuantity);

            // Record the current time as Unix milliseconds.
            movementValues.put("changed_at", System.currentTimeMillis());

            // Record the username, if one was supplied.
            movementValues.put("changed_by", changedBy);

            // Insert the movement record into the history table.
            long movementId = database.insertOrThrow(
                    TABLE_STOCK_MOVEMENTS,
                    null,
                    movementValues
            );

            // Reject the operation if the history insert failed.
            if (movementId == -1) {
                return StockAdjustmentStatus.UPDATE_FAILED;
            }

            // Mark the transaction successful only after both writes.
            database.setTransactionSuccessful();

            // Report that the inventory and history were updated.
            return StockAdjustmentStatus.SUCCESS;

        } catch (android.database.sqlite.SQLiteException exception) {

            // A database failure leaves the transaction uncommitted.
            android.util.Log.e(
                    "DatabaseHelper",
                    "Stock adjustment transaction failed.",
                    exception
            );

            return StockAdjustmentStatus.UPDATE_FAILED;

        } finally {

            // Commit successful transactions or roll back failed ones.
            database.endTransaction();
        }
    }


    /**
     * Retrieves the 20 most recent inventory adjustments.
     *
     * @return A list of stock movements, newest first.
     */
    public List<StockMovement> getRecentStockMovements() {

        // Create a list to hold the retrieved history records.
        List<StockMovement> movements = new ArrayList<>();

        // Open the database for reading.
        SQLiteDatabase database = getReadableDatabase();

        // Query the movement table and automatically close the Cursor.
        try (Cursor cursor = database.query(
                TABLE_STOCK_MOVEMENTS,
                new String[]{
                        "item_name",
                        "quantity_change",
                        "old_quantity",
                        "new_quantity",
                        "changed_by",
                        "changed_at"
                },
                null,
                null,
                null,
                null,
                "changed_at DESC, id DESC",
                "20"
        )) {

            // Process every returned movement record.
            while (cursor.moveToNext()) {

                // Create an object using values from the current row.
                StockMovement movement = new StockMovement(
                        cursor.getString(
                                cursor.getColumnIndexOrThrow("item_name")
                        ),
                        cursor.getInt(
                                cursor.getColumnIndexOrThrow("quantity_change")
                        ),
                        cursor.getInt(
                                cursor.getColumnIndexOrThrow("old_quantity")
                        ),
                        cursor.getInt(
                                cursor.getColumnIndexOrThrow("new_quantity")
                        ),
                        cursor.getString(
                                cursor.getColumnIndexOrThrow("changed_by")
                        ),
                        cursor.getLong(
                                cursor.getColumnIndexOrThrow("changed_at")
                        )
                );

                // Add the movement to the results.
                movements.add(movement);
            }
        }

        // Return the movement history to the caller.
        return movements;
    }

    // Deletes an inventory item.
    public boolean deleteInventoryItem(int itemId) {

        // Opens the database for writing.
        SQLiteDatabase database = getWritableDatabase();

        // Deletes the matching inventory item.
        int rowsDeleted = database.delete(
                TABLE_INVENTORY,
                ITEM_ID + " = ?",
                new String[]{String.valueOf(itemId)}
        );

        return rowsDeleted > 0;
    }

    // Creates a random salt for a password.
    private byte[] createSalt() {

        // Creates a secure random number generator.
        SecureRandom secureRandom = new SecureRandom();

        // Creates space for the salt.
        byte[] salt = new byte[SALT_LENGTH];

        // Fills the salt with random bytes.
        secureRandom.nextBytes(salt);

        return salt;
    }

    // Creates a secure password hash.
    private String hashPassword(
            String password,
            byte[] salt) {

        try {

            // Sets up the password hashing values.
            PBEKeySpec keySpec = new PBEKeySpec(
                    password.toCharArray(),
                    salt,
                    HASH_ITERATIONS,
                    HASH_LENGTH
            );

            // Creates the hashing function.
            SecretKeyFactory keyFactory =
                    SecretKeyFactory.getInstance(
                            "PBKDF2WithHmacSHA256"
                    );

            // Creates the password hash.
            byte[] hash = keyFactory
                    .generateSecret(keySpec)
                    .getEncoded();

            // Clears the password from the specification.
            keySpec.clearPassword();

            // Converts the hash into text for storage.
            return Base64.encodeToString(
                    hash,
                    Base64.NO_WRAP
            );

        } catch (Exception exception) {

            // Stops the operation if hashing fails.
            throw new IllegalStateException(
                    "Unable to hash password.",
                    exception
            );
        }
    }

    // Checks whether an item number already exists.
    public boolean itemNumberExists(String itemNumber) {

        // Opens the database for reading.
        SQLiteDatabase database = getReadableDatabase();

        // Searches for the item number.
        Cursor cursor = database.query(
                TABLE_INVENTORY,
                new String[]{ITEM_ID},
                ITEM_NUMBER + " = ?",
                new String[]{itemNumber},
                null,
                null,
                null
        );

        // Checks whether the item number was found.
        boolean exists = cursor.getCount() > 0;

        // Closes the search results.
        cursor.close();

        return exists;
    }

    // Retrieves the current quantity of an inventory item.
    // Returns null if the requested item does not exist.
    public Integer getQuantity(int itemId) {

        // Open the database for reading.
        SQLiteDatabase database = getReadableDatabase();

        // Query the inventory table and automatically close the Cursor.
        try (Cursor cursor = database.query(
                TABLE_INVENTORY,
                new String[]{ITEM_QUANTITY},
                ITEM_ID + " = ?",
                new String[]{String.valueOf(itemId)},
                null,
                null,
                null
        )) {

            // Check whether a matching item was found.
            if (cursor.moveToFirst()) {

                // Find the quantity column and read its integer value.
                return cursor.getInt(
                        cursor.getColumnIndexOrThrow(ITEM_QUANTITY)
                );
            }

            // No matching inventory item was found.
            return null;
        }
    }

    // Searches the inventory by name, item number, or location.
    public Cursor searchInventoryItems(String searchText) {

        // Returns the full inventory when the search is empty.
        if (searchText == null || searchText.trim().isEmpty()) {
            return getAllInventoryItems();
        }

        // Opens the database for reading.
        SQLiteDatabase database = getReadableDatabase();

        // Allows partial matches in the search.
        String searchValue = "%" + searchText.trim() + "%";

        // Searches the main inventory fields.
        return database.query(
                TABLE_INVENTORY,
                null,
                ITEM_NAME + " LIKE ? OR " +
                        ITEM_NUMBER + " LIKE ? OR " +
                        ITEM_LOCATION + " LIKE ?",
                new String[]{
                        searchValue,
                        searchValue,
                        searchValue
                },
                null,
                null,
                ITEM_NAME + " ASC"
        );
    }


    /**
     * Creates the stock movement history table and supporting index.
     * Preserves basic item information even if an inventory item is deleted.
     */
    private void createStockMovementsTable(SQLiteDatabase database) {

        // Create the movement history table if it does not already exist.
        database.execSQL(
                "CREATE TABLE IF NOT EXISTS " + TABLE_STOCK_MOVEMENTS + " (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "item_id INTEGER, " +
                        "item_name TEXT NOT NULL, " +
                        "item_number TEXT NOT NULL, " +
                        "quantity_change INTEGER NOT NULL CHECK (quantity_change <> 0), " +
                        "old_quantity INTEGER NOT NULL CHECK (old_quantity >= 0), " +
                        "new_quantity INTEGER NOT NULL CHECK (new_quantity >= 0), " +
                        "changed_at INTEGER NOT NULL, " +
                        "changed_by TEXT, " +
                        "reason TEXT, " +
                        "FOREIGN KEY (item_id) REFERENCES inventory(id) ON DELETE SET NULL)"
        );

        // Speed up history queries that filter by item and date.
        database.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_stock_movements_item_time " +
                        "ON " + TABLE_STOCK_MOVEMENTS +
                        "(item_id, changed_at DESC)"
        );
    }

}