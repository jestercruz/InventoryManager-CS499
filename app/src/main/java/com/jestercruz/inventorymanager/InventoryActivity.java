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
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

public class InventoryActivity extends AppCompatActivity {

    // Gives the activity access to the database.
    private DatabaseHelper databaseHelper;

    // Handles inventory stock adjustments through the service layer.
    private InventoryViewModel inventoryViewModel;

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

        // Uses the application context because the ViewModel can outlive this Activity instance.
        databaseHelper =
                new DatabaseHelper(getApplicationContext());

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

        // Connects the existing database helper to the repository.
        InventoryRepository repository =
                new SqliteInventoryRepository(databaseHelper);

        // Provides the inventory adjustment business logic.
        InventoryService inventoryService =
                new InventoryService(repository);

        // Creates the ViewModel with its required service dependency.
        InventoryViewModelFactory factory =
                new InventoryViewModelFactory(inventoryService);

        // Obtains the ViewModel through Android's lifecycle-aware provider.
        inventoryViewModel =
                new ViewModelProvider(this, factory)
                        .get(InventoryViewModel.class);

        // Connects the navigation buttons.
        MaterialButton addItemButton =
                findViewById(R.id.addItemButton);

        MaterialButton smsSettingsButton =
                findViewById(R.id.smsSettingsButton);

        MaterialButton logoutButton =
                findViewById(R.id.logoutButton);

        // Connects the restocking recommendations button.
        MaterialButton restockRecommendationsButton =
                findViewById(R.id.restockRecommendationsButton);

        // Connect the stock movement history button.
        MaterialButton stockMovementHistoryButton =
                findViewById(R.id.stockMovementHistoryButton);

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

        // Opens the restocking recommendations when clicked.
        restockRecommendationsButton.setOnClickListener(view ->
                showRestockRecommendations()
        );

        // Opens the inventory adjustment history when clicked.
        stockMovementHistoryButton.setOnClickListener(view ->
                showStockMovementHistory()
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

    private void showRestockRecommendations() {

        // Retrieves recommendations without blocking the main UI thread.
        new Thread(() -> {
            try {
                // Requests the ranked inventory items through the ViewModel.
                List<RestockItem> items =
                        inventoryViewModel.getTopRestockItems();

                // Displays the recommendations on the main UI thread.
                runOnUiThread(() -> {

                    // Avoids showing a dialog after the activity closes.
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    // Builds the recommendation message.
                    StringBuilder message = new StringBuilder();

                    // Handles inventory with no restocking shortages.
                    if (items.isEmpty()) {
                        message.append(getString(R.string.no_restock_needed));
                    } else {

                        // Formats each recommendation for display.
                        for (int i = 0; i < items.size(); i++) {
                            RestockItem item = items.get(i);

                            message.append(getString(
                                    R.string.restock_item_format,
                                    i + 1,
                                    item.getName(),
                                    item.getShortage(),
                                    item.getQuantity(),
                                    item.getThreshold()
                            ));

                            message.append("\n\n");
                        }
                    }

                    // Shows the ranked recommendations in a dialog.
                    new MaterialAlertDialogBuilder(this)
                            .setTitle(R.string.restock_recommendations_button)
                            .setMessage(message.toString().trim())
                            .setPositiveButton(android.R.string.ok, null)
                            .show();
                });

            } catch (RuntimeException exception) {

                // Reports a failure to retrieve inventory data.
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(
                                this,
                                R.string.restock_load_failed,
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
            }
        }).start();
    }


    /**
     * Displays recent inventory adjustments in a dialog.
     *
     * Loads history on a background thread to avoid blocking the UI.
     */
    private void showStockMovementHistory() {

        // Perform the database query on a background thread.
        new Thread(() -> {
            try {

                // Retrieve recent stock movements through the ViewModel.
                List<StockMovement> movements =
                        inventoryViewModel.getRecentStockMovements();

                // Return to the main thread before updating the interface.
                runOnUiThread(() -> {

                    // Avoid showing a dialog if the Activity is closing.
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    // Build the text that will appear in the dialog.
                    StringBuilder message = new StringBuilder();

                    // Display a helpful message when history is empty.
                    if (movements.isEmpty()) {
                        message.append(
                                getString(R.string.stock_movement_empty)
                        );
                    } else {

                        // Create a localized date and time formatter.
                        java.text.DateFormat dateFormatter =
                                java.text.DateFormat.getDateTimeInstance(
                                        java.text.DateFormat.SHORT,
                                        java.text.DateFormat.SHORT
                                );

                        // Format each movement record for display.
                        for (StockMovement movement : movements) {

                            // Convert the stored timestamp into a readable date.
                            String formattedDate = dateFormatter.format(
                                    new java.util.Date(movement.getChangedAt())
                            );

                            // Use a fallback when the username is unavailable.
                            String username = movement.getChangedBy();

                            if (username == null || username.isEmpty()) {
                                username = getString(
                                        R.string.stock_movement_unknown_user
                                );
                            }

                            // Append the movement details to the message.
                            message.append(getString(
                                    R.string.stock_movement_entry_format,
                                    formattedDate,
                                    movement.getItemName(),
                                    movement.getQuantityChange(),
                                    movement.getOldQuantity(),
                                    movement.getNewQuantity(),
                                    username
                            ));

                            // Separate records to improve readability.
                            message.append("\n\n");
                        }
                    }

                    // Display the movement history in a Material dialog.
                    new MaterialAlertDialogBuilder(this)
                            .setTitle(R.string.stock_movement_history_button)
                            .setMessage(message.toString().trim())
                            .setPositiveButton(android.R.string.ok, null)
                            .show();
                });

            } catch (RuntimeException exception) {

                // Notify the user if the history query fails.
                runOnUiThread(() -> {

                    // Avoid displaying an error after the Activity closes.
                    if (!isFinishing() && !isDestroyed()) {
                        Toast.makeText(
                                this,
                                R.string.stock_movement_load_failed,
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
            }
        }).start();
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


        // Decreases the quantity through the ViewModel.
        decreaseButton.setOnClickListener(view -> {

            // Requests a decrease of one unit.
            StockAdjustmentStatus status =
                    // Decreases stock and records the logged-in username.
                    inventoryViewModel.adjustStock(
                            itemId,
                            -1,
                            sessionManager.getUsername()
                    );

            // Continues only when the adjustment succeeds.
            if (status == StockAdjustmentStatus.SUCCESS) {

                // Sends an alert when the displayed quantity decreases from one to zero.
                if (quantity == 1) {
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

            } else {
                // Explains why the stock adjustment failed.
                showStockAdjustmentError(status);
            }
        });

        // Increases the quantity through the ViewModel.
        increaseButton.setOnClickListener(view -> {

            // Requests an increase of one unit.
            StockAdjustmentStatus status =
                    // Increases stock and records the logged-in username.
                    inventoryViewModel.adjustStock(
                            itemId,
                            1,
                            sessionManager.getUsername()
                    );

            // Refreshes inventory on success or displays an error on failure.
            if (status == StockAdjustmentStatus.SUCCESS) {
                loadInventory(getSearchText());

            } else {
                // Explains why the stock adjustment failed.
                showStockAdjustmentError(status);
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

    // Displays a message explaining why a stock adjustment failed.
    private void showStockAdjustmentError(StockAdjustmentStatus status) {

        int messageId;

        // Selects the appropriate error message.
        switch (status) {
            case ZERO_ADJUSTMENT:
                messageId = R.string.stock_adjustment_zero;
                break;

            case ITEM_NOT_FOUND:
                messageId = R.string.stock_adjustment_missing;
                break;

            case INVALID_QUANTITY:
                messageId = R.string.stock_adjustment_invalid;
                break;

            case UPDATE_FAILED:
                messageId = R.string.stock_adjustment_failed;
                break;

            default:
                return;
        }

        // Displays the selected message to the user.
        Toast.makeText(this, messageId, Toast.LENGTH_SHORT).show();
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