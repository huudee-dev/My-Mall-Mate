package com.example.mymallmate;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class login extends AppCompatActivity {

    private static final String KEY_REMEMBER = "remember_me";
    private static final String KEY_REMEMBER_EMAIL = "remember_email";

    DBHelper dbHelper;

    EditText email;
    EditText password;
    CheckBox rememberMe;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        AppUtils.applyNightMode(this);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        AppUtils.applyBackground(this);

        // Database
        dbHelper = new DBHelper(this);

        // Connect views
        email = findViewById(R.id.Textemaillogin);
        password = findViewById(R.id.Textpasswordlogin);
        rememberMe = findViewById(R.id.checkBoxlogin);
        TextView forgotPassword = findViewById(R.id.textViewforgtlogin);

        // Remember me: only the e-mail is remembered, never the password.
        SharedPreferences prefs = getSharedPreferences(AppUtils.PREFS_SETTINGS, MODE_PRIVATE);
        if (prefs.getBoolean(KEY_REMEMBER, false)) {
            email.setText(prefs.getString(KEY_REMEMBER_EMAIL, ""));
            if (rememberMe != null) rememberMe.setChecked(true);
        }

        if (forgotPassword != null) {
            forgotPassword.setOnClickListener(v -> showForgotPasswordDialog());
        }

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {

                    Insets systemBars =
                            insets.getInsets(
                                    WindowInsetsCompat.Type.systemBars()
                            );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );
    }

    public void log(View v) {

        String userEmail = email.getText().toString().trim();
        String userPassword = password.getText().toString();

        // Check empty fields
        if (userEmail.isEmpty() || userPassword.isEmpty()) {
            Toast.makeText(this, Tr.t(this, "Please enter email and password"), Toast.LENGTH_SHORT).show();
            return;
        }

        // Check if the entered email and password match an existing user in the database.
        int userId = dbHelper.getUserId(userEmail, userPassword);

        if (userId != -1) {

            AppUtils.setCurrentUserId(this, userId);

            // Remember me
            SharedPreferences prefs = getSharedPreferences(AppUtils.PREFS_SETTINGS, MODE_PRIVATE);
            if (rememberMe != null && rememberMe.isChecked()) {
                prefs.edit()
                        .putBoolean(KEY_REMEMBER, true)
                        .putString(KEY_REMEMBER_EMAIL, userEmail)
                        .apply();
            } else {
                prefs.edit()
                        .remove(KEY_REMEMBER)
                        .remove(KEY_REMEMBER_EMAIL)
                        .apply();
            }

            Toast.makeText(this, Tr.t(this, "Login successful"), Toast.LENGTH_SHORT).show();

            // Clear the back stack so Back does not return to Welcome/Login.
            Intent intent = new Intent(this, homepage.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();

        } else {
            Toast.makeText(this, Tr.t(this, "Invalid email or password"), Toast.LENGTH_SHORT).show();
        }
    }

    public void signupinlogin(View v) {
        Intent intent = new Intent(this, signup.class);
        startActivity(intent);
    }

    private void showForgotPasswordDialog() {
        new AlertDialog.Builder(this)
                .setTitle(Tr.t(this, "Forgot Password?"))
                .setMessage(Tr.t(this, "Automatic password reset is not available yet.\n\nPlease contact support@mymallmate.com, or create a new account with a different email."))
                .setPositiveButton(Tr.t(this, "OK"), null)
                .show();
    }

    public void instgram(View v) {
        AppUtils.openUrl(this, AppUtils.INSTAGRAM_URL);
    }

    public void twitter(View v) {
        AppUtils.openUrl(this, AppUtils.TWITTER_URL);
    }
}