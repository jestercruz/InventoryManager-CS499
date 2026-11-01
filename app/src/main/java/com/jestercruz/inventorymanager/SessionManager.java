package com.jestercruz.inventorymanager;

import android.content.Context;
import android.content.SharedPreferences;

// Keeps track of the currently logged-in user.
public class SessionManager {

    private static final String PREFERENCES_NAME = "inventory_session";
    private static final String KEY_USERNAME = "username";

    private final SharedPreferences preferences;

    // Opens the app's session storage.
    public SessionManager(Context context) {
        preferences = context.getSharedPreferences(
                PREFERENCES_NAME,
                Context.MODE_PRIVATE
        );
    }

    // Saves the username after a successful login.
    public void saveUsername(String username) {
        preferences.edit()
                .putString(KEY_USERNAME, username)
                .apply();
    }

    // Gets the currently logged-in username.
    public String getUsername() {
        return preferences.getString(
                KEY_USERNAME,
                ""
        );
    }

    // Clears the current login session.
    public void clearSession() {
        preferences.edit()
                .clear()
                .apply();
    }
}