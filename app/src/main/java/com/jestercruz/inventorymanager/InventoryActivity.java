package com.jestercruz.inventorymanager;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

public class InventoryActivity extends AppCompatActivity {

    // Gives the activity access to the database.
    private DatabaseHelper databaseHelper;

    // Holds the inventory rows.
    private LinearLayout inventoryContainer;

    // Stores the inventory search field.
    private TextInputEditText searchEditText;

    // Sends inventory SMS notifications.
    private SmsNotificationManager smsNotificationManager;

    // Gives the activity access to the current user session.
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        // Runs the normal activity setup.
        super.onCreate(savedInstanceState);

        // Enables edge-to-edge display.
        EdgeToEdge.enable(this);

        // Loads the Inventory screen.
        setContentView(R.layout.activity_inventory);

        // Connects the inventory views to the layout.
        inventoryContainer =
                findViewById(R.id.inventoryContainer);

        searchEditText =
                findViewById(R.id.searchEditText);

        // Opens the app database.
        databaseHelper =
                new DatabaseHelper(this);

        // Opens the current user session.
        sessionManager =
                new SessionManager(this);

        // Returns to login if there is no active user.
        if (sessionManager.getUsername().isEmpty()) {

            Intent intent = new Intent(
                    InventoryActivity.this,
                    MainActivity.class
            );

            startActivity(intent);
            finish();
            return;
        }

        // Handles automated inventory alerts.
        smsNotificationManager =
                new SmsNotificationManager(this);

        // Connects the navigation buttons.
        MaterialButton addItemButton =
                findViewById(R.id.addItemButton);

        MaterialButton smsSettingsButton =
                findViewById(R.id.smsSettingsButton);

        MaterialButton logoutButton =
                findViewById(R.id.logoutButton);

        // Opens the Add Item screen.
        addItemButton.setOnClickListener(view -> {

            Intent intent = new Intent(
                    InventoryActivity.this,
                    AddItemActivity.class
            );

            startActivity(intent);
        });

        // Opens the SMS Settings screen.
        smsSettingsButton.setOnClickListener(view -> {

            Intent intent = new Intent(
                    InventoryActivity.this,
                    SmsSettingsActivity.class
            );

            startActivity(intent);
        });

        // Confirms before logging out.
        logoutButton.setOnClickListener(view ->
                confirmLogout()
        );

        // Updates the inventory while the user searches.
        searchEditText.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence text,
                            int start,
                            int count,
                            int after) {

                        // No action is needed before the text changes.
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence text,
                            int start,
                            int before,
                            int count) {

                        // Reloads the inventory using the search text.
                        loadInventory(text.toString());
                    }

                    @Override
                    public void afterTextChanged(
                            Editable editable) {

                        // No action is needed after the text changes.
                    }
                }
        );

        // Keeps the layout clear of the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (view, insets) -> {

                    // Gets the system bar sizes.
                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    // Adds padding around the screen.
                    view.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );
    }

    @Override
    protected void onResume() {

        // Runs the normal resume process.
        super.onResume();

        // Reloads the current inventory or search results.
        loadInventory(getSearchText());
    }

    // Gets the current search text.
    private String getSearchText() {

        // Handles an empty search field.
        if (searchEditText.getText() == null) {
            return "";
        }

        // Returns the entered search text.
        return searchEditText
                .getText()
                .toString()
                .trim();
    }

    // Loads inventory items from the database.
    private void loadInventory(String searchText) {

        // Removes the old rows before rebuilding the list.
        inventoryContainer.removeAllViews();

        // Searches the saved inventory.
        Cursor cursor =
                databaseHelper.searchInventoryItems(
                        searchText
                );

        // Shows a message when nothing matches.
        if (cursor.getCount() == 0) {

            TextView emptyText =
                    new TextView(this);

            // Chooses the correct empty message.
            if (searchText == null
                    || searchText.trim().isEmpty()) {

                emptyText.setText(
                        R.string.no_inventory_items
                );

            } else {

                emptyText.setText(
                        R.string.no_inventory_results
                );
            }

            emptyText.setPadding(
                    12,
                    24,
                    12,
                    24
            );

            inventoryContainer.addView(emptyText);

            cursor.close();
            return;
        }

        // Adds each database item to the screen.
        while (cursor.moveToNext()) {

            // Gets the inventory values.
            int itemId = cursor.getInt(
                    cursor.getColumnIndexOrThrow("id")
            );

            String itemName = cursor.getString(
                    cursor.getColumnIndexOrThrow(
                            "item_name"
                    )
            );

            String itemNumber = cursor.getString(
                    cursor.getColumnIndexOrThrow(
                            "item_number"
                    )
            );

            String location = cursor.getString(
                    cursor.getColumnIndexOrThrow(
                            "location"
                    )
            );

            int quantity = cursor.getInt(
                    cursor.getColumnIndexOrThrow(
                            "quantity"
                    )
            );

            int lowStockThreshold = cursor.getInt(
                    cursor.getColumnIndexOrThrow(
                            "low_stock_threshold"
                    )
            );

            // Adds the item row to the screen.
            addInventoryRow(
                    itemId,
                    itemName,
                    itemNumber,
                    location,
                    quantity,
                    lowStockThreshold
            );
        }

        // Closes the database results.
        cursor.close();
    }

    // Adds one inventory item to the dashboard.
    private void addInventoryRow(
            int itemId,
            String itemName,
            String itemNumber,
            String location,
            int quantity,
            int lowStockThreshold) {

        // Loads the reusable inventory row.
        View itemView =
                LayoutInflater.from(this).inflate(
                        R.layout.item_inventory,
                        inventoryContainer,
                        false
                );

        // Connects the row components.
        MaterialCardView itemCard =
                itemView.findViewById(
                        R.id.inventoryItemCard
                );

        TextView nameText =
                itemView.findViewById(
                        R.id.itemNameText
                );

        TextView numberText =
                itemView.findViewById(
                        R.id.itemNumberText
                );

        TextView locationText =
                itemView.findViewById(
                        R.id.itemLocationText
                );

        TextView statusText =
                itemView.findViewById(
                        R.id.itemStatusText
                );

        TextView quantityText =
                itemView.findViewById(
                        R.id.itemQuantityText
                );

        MaterialButton decreaseButton =
                itemView.findViewById(
                        R.id.decreaseButton
                );

        MaterialButton increaseButton =
                itemView.findViewById(
                        R.id.increaseButton
                );

        MaterialButton deleteButton =
                itemView.findViewById(
                        R.id.deleteButton
                );

        // Displays the item information.
        nameText.setText(itemName);

        numberText.setText(
                getString(
                        R.string.item_number_format,
                        itemNumber
                )
        );

        locationText.setText(
                getString(
                        R.string.item_location_format,
                        location
                )
        );

        quantityText.setText(
                String.valueOf(quantity)
        );

        // Applies the correct stock status.
        setStockStyle(
                itemCard,
                statusText,
                quantity,
                lowStockThreshold
        );

        // Prevents the quantity from going below zero.
        decreaseButton.setEnabled(
                quantity > 0
        );

        // Decreases the quantity.
        decreaseButton.setOnClickListener(view -> {

            int newQuantity =
                    quantity - 1;

            if (newQuantity >= 0
                    && databaseHelper.updateQuantity(
                    itemId,
                    newQuantity)) {

                // Sends an alert only when stock reaches zero.
                if (quantity > 0 && newQuantity == 0) {

                    SmsNotificationManager.SendResult result =
                            smsNotificationManager
                                    .sendOutOfStockAlert(
                                            itemName,
                                            itemNumber
                                    );

                    // Reports the result of the SMS alert.
                    if (result
                            == SmsNotificationManager.SendResult.REQUESTED) {

                        Toast.makeText(
                                this,
                                R.string.sms_alert_requested_message,
                                Toast.LENGTH_SHORT
                        ).show();

                    } else if (result
                            == SmsNotificationManager.SendResult.DISABLED) {

                        Toast.makeText(
                                this,
                                R.string.sms_alerts_disabled_message,
                                Toast.LENGTH_SHORT
                        ).show();

                    } else if (result
                            == SmsNotificationManager.SendResult.NO_PERMISSION) {

                        Toast.makeText(
                                this,
                                R.string.sms_alert_permission_missing,
                                Toast.LENGTH_SHORT
                        ).show();

                    } else if (result
                            == SmsNotificationManager.SendResult.NOT_SUPPORTED) {

                        Toast.makeText(
                                this,
                                R.string.sms_not_supported_message,
                                Toast.LENGTH_SHORT
                        ).show();

                    } else if (result
                            == SmsNotificationManager.SendResult.FAILED) {

                        Toast.makeText(
                                this,
                                R.string.sms_alert_failed_message,
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }

                // Reloads the current inventory results.
                loadInventory(getSearchText());
            }
        });

        // Increases the quantity.
        increaseButton.setOnClickListener(view -> {

            int newQuantity =
                    quantity + 1;

            if (databaseHelper.updateQuantity(
                    itemId,
                    newQuantity)) {

                // Reloads the current inventory results.
                loadInventory(getSearchText());
            }
        });

        // Asks before deleting the inventory item.
        deleteButton.setOnClickListener(view ->
                confirmDelete(
                        itemId,
                        itemName
                )
        );

        // Adds the finished row to the screen.
        inventoryContainer.addView(itemView);
    }

    // Confirms before deleting an inventory item.
    private void confirmDelete(
            int itemId,
            String itemName) {

        // Displays the confirmation dialog.
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_item_title)
                .setMessage(
                        getString(
                                R.string.delete_item_confirmation,
                                itemName
                        )
                )
                .setNegativeButton(
                        R.string.cancel_button,
                        null
                )
                .setPositiveButton(
                        R.string.delete_button,
                        (dialog, which) ->
                                deleteItem(itemId)
                )
                .show();
    }

    // Deletes an inventory item.
    private void deleteItem(int itemId) {

        // Deletes the matching database record.
        if (databaseHelper.deleteInventoryItem(
                itemId)) {

            Toast.makeText(
                    this,
                    R.string.item_deleted_message,
                    Toast.LENGTH_SHORT
            ).show();

            // Reloads the current inventory results.
            loadInventory(getSearchText());

        } else {

            Toast.makeText(
                    this,
                    R.string.unable_to_delete_item,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Confirms before ending the current session.
    private void confirmLogout() {

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.logout_title)
                .setMessage(R.string.logout_confirmation)
                .setNegativeButton(
                        R.string.cancel_button,
                        null
                )
                .setPositiveButton(
                        R.string.logout_button,
                        (dialog, which) -> logout()
                )
                .show();
    }

    // Logs out and returns to the Login screen.
    private void logout() {

        // Removes the saved user session.
        sessionManager.clearSession();

        // Opens a fresh Login screen.
        Intent intent = new Intent(
                InventoryActivity.this,
                MainActivity.class
        );

        // Removes the previous screens from the back stack.
        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
    }

    // Changes the card style based on inventory quantity.
    private void setStockStyle(
            MaterialCardView card,
            TextView statusText,
            int quantity,
            int lowStockThreshold) {

        if (quantity == 0) {

            // Shows the out-of-stock style.
            statusText.setText(
                    R.string.out_of_stock_status
            );

            statusText.setTextColor(
                    ContextCompat.getColor(
                            this,
                            R.color.stock_red
                    )
            );

            card.setCardBackgroundColor(
                    ContextCompat.getColor(
                            this,
                            R.color.stock_red_background
                    )
            );

            card.setStrokeColor(
                    ContextCompat.getColor(
                            this,
                            R.color.stock_red
                    )
            );

        } else if (quantity <= lowStockThreshold) {

            // Shows the low-stock style.
            statusText.setText(
                    R.string.low_stock_status
            );

            statusText.setTextColor(
                    ContextCompat.getColor(
                            this,
                            R.color.warning_amber
                    )
            );

            card.setCardBackgroundColor(
                    ContextCompat.getColor(
                            this,
                            R.color.warning_amber_background
                    )
            );

            card.setStrokeColor(
                    ContextCompat.getColor(
                            this,
                            R.color.warning_amber
                    )
            );

        } else {

            // Shows the in-stock style.
            statusText.setText(
                    R.string.in_stock_status
            );

            statusText.setTextColor(
                    ContextCompat.getColor(
                            this,
                            R.color.stock_green
                    )
            );

            card.setCardBackgroundColor(
                    ContextCompat.getColor(
                            this,
                            R.color.stock_green_background
                    )
            );

            card.setStrokeColor(
                    ContextCompat.getColor(
                            this,
                            R.color.stock_green
                    )
            );
        }
    }
}