package com.jestercruz.inventorymanager;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class MainActivity extends AppCompatActivity {

    // Stores the username field.
    private TextInputEditText usernameEditText;

    // Stores the password field.
    private TextInputEditText passwordEditText;

    // Gives the activity access to the database.
    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        // Runs the normal activity setup.
        super.onCreate(savedInstanceState);

        // Enables edge-to-edge display.
        EdgeToEdge.enable(this);

        // Loads the login screen.
        setContentView(R.layout.activity_main);

        // Connects the input fields to the layout.
        usernameEditText = findViewById(R.id.usernameEditText);
        passwordEditText = findViewById(R.id.passwordEditText);

        // Connects the buttons to the layout.
        MaterialButton loginButton = findViewById(R.id.loginButton);
        MaterialButton createAccountButton = findViewById(R.id.createAccountButton);

        // Opens the app database.
        databaseHelper = new DatabaseHelper(this);

        // Attempts to log in.
        loginButton.setOnClickListener(view -> loginUser());

        // Attempts to create a new account.
        createAccountButton.setOnClickListener(view -> createAccount());

        // Keeps the layout clear of the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {

            // Gets the system bar sizes.
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());

            // Adds padding around the screen.
            view.setPadding(
                    systemBars.left,
                    systemBars.top,
                    systemBars.right,
                    systemBars.bottom
            );

            return insets;
        });
    }

    // Logs in an existing user.
    private void loginUser() {

        // Gets the entered username and password.
        String username = getText(usernameEditText);
        String password = getText(passwordEditText);

        // Makes sure both fields contain a value.
        if (username.isEmpty() || password.isEmpty()) {

            Toast.makeText(
                    this,
                    "Enter a username and password.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Checks the login information against the database.
        if (databaseHelper.checkUser(username, password)) {

            // Saves the current user for the rest of the app.
            SessionManager sessionManager =
                    new SessionManager(this);

            sessionManager.saveUsername(username);

            // Opens the Inventory screen.
            Intent intent = new Intent(
                    MainActivity.this,
                    InventoryActivity.class
            );

            startActivity(intent);
            finish();

        } else {

            // Reports an incorrect login.
            Toast.makeText(
                    this,
                    R.string.incorrect_login_message,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Creates a new user account.
    private void createAccount() {

        // Gets the entered username and password.
        String username = getText(usernameEditText);
        String password = getText(passwordEditText);

        // Makes sure both fields contain a value.
        if (username.isEmpty() || password.isEmpty()) {

            Toast.makeText(
                    this,
                    "Enter a username and password.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Checks whether the username already exists.
        if (databaseHelper.usernameExists(username)) {

            Toast.makeText(
                    this,
                    "That username already exists.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Saves the new account.
        if (databaseHelper.addUser(username, password)) {

            Toast.makeText(
                    this,
                    "Account created. You can now log in.",
                    Toast.LENGTH_SHORT
            ).show();

        } else {

            Toast.makeText(
                    this,
                    "Unable to create account.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Gets text from an input field.
    private String getText(TextInputEditText editText) {

        // Returns an empty string if the field has no value.
        if (editText.getText() == null) {
            return "";
        }

        // Removes extra spaces from the entered text.
        return editText.getText().toString().trim();
    }
}