package com.jestercruz.inventorymanager;

import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class AddItemActivity extends AppCompatActivity {

    // Stores the item input fields.
    private TextInputEditText itemNameEditText;
    private TextInputEditText itemNumberEditText;
    private TextInputEditText itemLocationEditText;
    private TextInputEditText startingQuantityEditText;
    private TextInputEditText lowStockThresholdEditText;

    // Gives the activity access to the database.
    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        // Runs the normal activity setup.
        super.onCreate(savedInstanceState);

        // Enables edge-to-edge display.
        EdgeToEdge.enable(this);

        // Loads the Add Item screen.
        setContentView(R.layout.activity_add_item);

        // Connects the input fields to the layout.
        itemNameEditText =
                findViewById(R.id.itemNameEditText);

        itemNumberEditText =
                findViewById(R.id.itemNumberEditText);

        itemLocationEditText =
                findViewById(R.id.itemLocationEditText);

        startingQuantityEditText =
                findViewById(R.id.startingQuantityEditText);

        lowStockThresholdEditText =
                findViewById(R.id.lowStockThresholdEditText);

        // Connects the buttons to the layout.
        MaterialButton saveItemButton =
                findViewById(R.id.saveItemButton);

        MaterialButton cancelButton =
                findViewById(R.id.cancelButton);

        // Opens the app database.
        databaseHelper = new DatabaseHelper(this);

        // Saves the entered inventory item.
        saveItemButton.setOnClickListener(
                view -> saveItem()
        );

        // Returns to the Inventory screen.
        cancelButton.setOnClickListener(
                view -> finish()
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

    // Saves a new inventory item.
    private void saveItem() {

        // Gets the entered item information.
        String itemName =
                getText(itemNameEditText);

        String itemNumber =
                getText(itemNumberEditText);

        String location =
                getText(itemLocationEditText);

        String quantityText =
                getText(startingQuantityEditText);

        String thresholdText =
                getText(lowStockThresholdEditText);

        // Makes sure every field has a value.
        if (itemName.isEmpty()
                || itemNumber.isEmpty()
                || location.isEmpty()
                || quantityText.isEmpty()
                || thresholdText.isEmpty()) {

            Toast.makeText(
                    this,
                    R.string.complete_all_item_fields,
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Stores the converted quantity values.
        int quantity;
        int lowStockThreshold;

        try {

            // Converts both values into numbers.
            quantity =
                    Integer.parseInt(quantityText);

            lowStockThreshold =
                    Integer.parseInt(thresholdText);

        } catch (NumberFormatException exception) {

            Toast.makeText(
                    this,
                    R.string.valid_quantity_values,
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Prevents negative inventory values.
        if (quantity < 0 || lowStockThreshold < 0) {

            Toast.makeText(
                    this,
                    R.string.negative_inventory_values,
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Prevents duplicate item numbers.
        if (databaseHelper.itemNumberExists(itemNumber)) {

            Toast.makeText(
                    this,
                    R.string.item_number_exists_message,
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Saves the new item in the database.
        boolean itemAdded =
                databaseHelper.addInventoryItem(
                        itemName,
                        itemNumber,
                        location,
                        quantity,
                        lowStockThreshold
                );

        if (itemAdded) {

            // Confirms that the item was saved.
            Toast.makeText(
                    this,
                    R.string.item_added_message,
                    Toast.LENGTH_SHORT
            ).show();

            // Returns to the Inventory screen.
            finish();

        } else {

            // Reports that the item could not be saved.
            Toast.makeText(
                    this,
                    R.string.unable_to_add_item_message,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Gets text from an input field.
    private String getText(
            TextInputEditText editText) {

        // Returns an empty string if there is no value.
        if (editText.getText() == null) {
            return "";
        }

        // Removes extra spaces from the entered text.
        return editText
                .getText()
                .toString()
                .trim();
    }
}