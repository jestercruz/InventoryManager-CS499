package com.jestercruz.inventorymanager;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telephony.SmsManager;

import androidx.core.content.ContextCompat;

// Handles automated inventory SMS notifications.
public class SmsNotificationManager {

    // Describes what happened when an alert was attempted.
    public enum SendResult {
        REQUESTED,
        DISABLED,
        NO_PERMISSION,
        NO_PHONE_NUMBER,
        NOT_SUPPORTED,
        FAILED
    }

    private final Context context;
    private final DatabaseHelper databaseHelper;
    private final SessionManager sessionManager;

    // Creates the notification manager.
    public SmsNotificationManager(Context context) {

        this.context =
                context.getApplicationContext();

        databaseHelper =
                new DatabaseHelper(this.context);

        sessionManager =
                new SessionManager(this.context);
    }

    // Sends an alert when an item reaches zero stock.
    public SendResult sendOutOfStockAlert(
            String itemName,
            String itemNumber) {

        // Gets the current user.
        String username =
                sessionManager.getUsername();

        // Stops if SMS is not enabled.
        if (username.isEmpty()
                || !databaseHelper.isSmsEnabled(username)) {

            return SendResult.DISABLED;
        }

        // Makes sure SMS permission is still granted.
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.SEND_SMS
        ) != PackageManager.PERMISSION_GRANTED) {

            return SendResult.NO_PERMISSION;
        }

        // Makes sure the device supports SMS messaging.
        if (!context.getPackageManager().hasSystemFeature(
                PackageManager.FEATURE_TELEPHONY_MESSAGING
        )) {

            return SendResult.NOT_SUPPORTED;
        }

        // Gets the user's saved phone number.
        String phoneNumber =
                databaseHelper.getPhoneNumber(username);

        // Stops if there is no phone number.
        if (phoneNumber == null
                || phoneNumber.trim().isEmpty()) {

            return SendResult.NO_PHONE_NUMBER;
        }

        // Creates the inventory alert message.
        String message =
                context.getString(
                        R.string.out_of_stock_sms_message,
                        itemName,
                        itemNumber
                );

        try {

            // Gets Android's SMS service.
            SmsManager smsManager =
                    context.getSystemService(
                            SmsManager.class
                    );

            // Stops if the service is unavailable.
            if (smsManager == null) {
                return SendResult.NOT_SUPPORTED;
            }

            // Requests that Android send the alert.
            smsManager.sendTextMessage(
                    phoneNumber,
                    null,
                    message,
                    null,
                    null
            );

            return SendResult.REQUESTED;

        } catch (SecurityException
                 | UnsupportedOperationException
                 | IllegalArgumentException exception) {

            // Keeps an SMS problem from stopping the inventory app.
            return SendResult.FAILED;
        }
    }
}