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

// Handles the app's SQLite database.
public class DatabaseHelper extends SQLiteOpenHelper {

    // Database information.
    private static final String DATABASE_NAME = "inventory_manager.db";
    private static final int DATABASE_VERSION = 2;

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

    // Password hashing settings.
    private static final int SALT_LENGTH = 16;
    private static final int HASH_LENGTH = 256;
    private static final int HASH_ITERATIONS = 120000;

    // Creates the database helper.
    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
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
    }

    @Override
    public void onUpgrade(
            SQLiteDatabase database,
            int oldVersion,
            int newVersion) {

        // Future database migrations can be added here.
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
}