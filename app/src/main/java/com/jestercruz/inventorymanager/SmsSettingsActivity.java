package com.jestercruz.inventorymanager;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class SmsSettingsActivity extends AppCompatActivity {

    // Gives the activity access to the database.
    private DatabaseHelper databaseHelper;

    // Gives the activity access to the current user.
    private SessionManager sessionManager;

    // Stores the SMS screen components.
    private TextInputEditText phoneNumberEditText;
    private TextView smsStatusText;

    // Handles the result of the SMS permission request.
    private final ActivityResultLauncher<String>
            smsPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    isGranted -> {

                        if (isGranted) {

                            // Enables SMS after permission is granted.
                            if (saveSmsSettings(true)) {

                                Toast.makeText(
                                        this,
                                        R.string.sms_enabled_message,
                                        Toast.LENGTH_SHORT
                                ).show();
                            }

                        } else {

                            // Keeps SMS disabled when permission is denied.
                            saveSmsSettings(false);

                            Toast.makeText(
                                    this,
                                    R.string.sms_permission_denied_message,
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        // Runs the normal activity setup.
        super.onCreate(savedInstanceState);

        // Enables edge-to-edge display.
        EdgeToEdge.enable(this);

        // Loads the SMS Settings screen.
        setContentView(R.layout.activity_sms_settings);

        // Connects the screen components.
        phoneNumberEditText =
                findViewById(R.id.phoneNumberEditText);

        smsStatusText =
                findViewById(R.id.smsStatusText);

        MaterialButton enableSmsButton =
                findViewById(R.id.enableSmsButton);

        MaterialButton skipSmsButton =
                findViewById(R.id.skipSmsButton);

        // Opens the database and current user session.
        databaseHelper =
                new DatabaseHelper(this);

        sessionManager =
                new SessionManager(this);

        // Loads any previously saved settings.
        loadSmsSettings();

        // Enables SMS notifications.
        enableSmsButton.setOnClickListener(
                view -> enableSmsNotifications()
        );

        // Continues without SMS notifications.
        skipSmsButton.setOnClickListener(
                view -> disableSmsNotifications()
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

        // Refreshes the status if permissions changed.
        if (databaseHelper != null
                && sessionManager != null
                && smsStatusText != null) {

            updateSmsStatus();
        }
    }

    // Loads the user's saved SMS settings.
    private void loadSmsSettings() {

        String username =
                sessionManager.getUsername();

        // Stops if there is no active user.
        if (username.isEmpty()) {

            Toast.makeText(
                    this,
                    R.string.session_expired_message,
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        // Gets the saved phone number.
        String phoneNumber =
                databaseHelper.getPhoneNumber(username);

        // Displays the saved phone number.
        phoneNumberEditText.setText(phoneNumber);

        // Displays the current SMS status.
        updateSmsStatus();
    }

    // Requests permission and enables SMS notifications.
    private void enableSmsNotifications() {

        String phoneNumber =
                getPhoneNumber();

        // Makes sure a phone number was entered.
        if (phoneNumber.isEmpty()) {

            Toast.makeText(
                    this,
                    R.string.phone_number_required_message,
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Checks that the phone number has a valid format.
        if (!Patterns.PHONE
                .matcher(phoneNumber)
                .matches()) {

            Toast.makeText(
                    this,
                    R.string.invalid_phone_number_message,
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Checks whether SMS permission is already granted.
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED) {

            // Saves the enabled setting.
            if (saveSmsSettings(true)) {

                Toast.makeText(
                        this,
                        R.string.sms_enabled_message,
                        Toast.LENGTH_SHORT
                ).show();
            }

        } else {

            // Requests SMS permission from the user.
            smsPermissionLauncher.launch(
                    Manifest.permission.SEND_SMS
            );
        }
    }

    // Disables SMS while allowing the app to continue.
    private void disableSmsNotifications() {

        // Saves SMS as disabled.
        if (saveSmsSettings(false)) {

            Toast.makeText(
                    this,
                    R.string.sms_disabled_message,
                    Toast.LENGTH_SHORT
            ).show();

            // Returns to the Inventory screen.
            finish();
        }
    }

    // Saves the current phone number and SMS preference.
    private boolean saveSmsSettings(boolean enabled) {

        String username =
                sessionManager.getUsername();

        // Stops if there is no current user.
        if (username.isEmpty()) {

            Toast.makeText(
                    this,
                    R.string.session_expired_message,
                    Toast.LENGTH_SHORT
            ).show();

            return false;
        }

        // Saves the SMS settings to the user's account.
        boolean saved =
                databaseHelper.updateSmsSettings(
                        username,
                        getPhoneNumber(),
                        enabled
                );

        if (!saved) {

            Toast.makeText(
                    this,
                    R.string.unable_to_save_sms_settings,
                    Toast.LENGTH_SHORT
            ).show();

            return false;
        }

        // Refreshes the displayed status.
        updateSmsStatus();

        return true;
    }

    // Gets the entered phone number.
    private String getPhoneNumber() {

        if (phoneNumberEditText.getText() == null) {
            return "";
        }

        return phoneNumberEditText
                .getText()
                .toString()
                .trim();
    }

    // Updates the notification status message.
    private void updateSmsStatus() {

        String username =
                sessionManager.getUsername();

        if (username.isEmpty()) {
            return;
        }

        // Gets the saved notification preference.
        boolean smsEnabled =
                databaseHelper.isSmsEnabled(username);

        // Checks the Android permission.
        boolean permissionGranted =
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.SEND_SMS
                ) == PackageManager.PERMISSION_GRANTED;

        if (smsEnabled && permissionGranted) {

            // SMS is fully enabled.
            smsStatusText.setText(
                    R.string.sms_enabled_status
            );

        } else if (smsEnabled) {

            // SMS is configured but permission is missing.
            smsStatusText.setText(
                    R.string.sms_permission_required_status
            );

        } else {

            // SMS is disabled.
            smsStatusText.setText(
                    R.string.sms_disabled_status
            );
        }
    }
}