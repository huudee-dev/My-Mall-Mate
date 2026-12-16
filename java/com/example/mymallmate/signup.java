package com.example.mymallmate;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class signup extends AppCompatActivity {

    // Logging Tag and Messages
    private static final String TAG = "SignupActivity";
    private static final String MSG_INFO = "New account created successfully.";
    private static final String MSG_WARNING = "Password must be 8 to 20 characters.";
    private static final String MSG_ERROR = "Account could not be saved. Please try again.";

    // Password rule (from the assignment): between 8 and 20 characters.
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_LENGTH = 20;

    /**
     * Password rule: at least 8 and at most 20 characters.
     * Only plain Java is used here (no Android classes), so it can be unit-tested on a computer.
     */
    public static boolean isValidPassword(String password) {
        return password != null
                && password.length() >= 8
                && password.length() <= 20;
    }

    /** Email rule: it must contain "@" and ".". Plain Java, so it can be unit-tested. */
    public static boolean isValidEmail(String email) {
        return email != null
                && email.contains("@")
                && email.contains(".");
    }

    DBHelper dbHelper;

    EditText email;
    EditText password;
    EditText confirmPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        AppUtils.applyNightMode(this);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_signup);
        AppUtils.applyBackground(this);

        // Database
        dbHelper = new DBHelper(this);

        // Connect edittexts
        email = findViewById(R.id.TextEmailsignup);
        password = findViewById(R.id.TextPasswordsignup);
        confirmPassword = findViewById(R.id.Textconfpasswordsignup);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {

                    Insets systemBars =
                            insets.getInsets(WindowInsetsCompat.Type.systemBars());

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

    public void sin(View v) {

        String userEmail = email.getText().toString().trim();
        String userPassword = password.getText().toString();
        String confirm = confirmPassword.getText().toString();

        // Check empty fields
        if (userEmail.isEmpty() || userPassword.isEmpty() || confirm.isEmpty()) {
            Toast.makeText(this, Tr.t(this, "Please fill all fields"), Toast.LENGTH_SHORT).show();
            return;
        }

        // Check email format
        if (!isValidEmail(userEmail)) {
            email.setError(Tr.t(this, "Enter a valid email address"));
            email.requestFocus();
            return;
        }

        // Check password length
        if (!isValidPassword(userPassword)) {
            Log.w(TAG, MSG_WARNING);
            password.setError(Tr.f(this, "Password must be between %d and %d characters"
                    , MIN_PASSWORD_LENGTH, MAX_PASSWORD_LENGTH));
            password.requestFocus();
            return;
        }

        // Check password confirmation
        if (!userPassword.equals(confirm)) {
            confirmPassword.setError(Tr.t(this, "Passwords do not match"));
            confirmPassword.requestFocus();
            Toast.makeText(this, Tr.t(this, "Passwords do not match"), Toast.LENGTH_SHORT).show();
            return;
        }

        // Check duplicate account
        if (dbHelper.emailExists(userEmail)) {
            Log.e(TAG, MSG_ERROR);
            email.setError(Tr.t(this, "This email is already registered"));
            email.requestFocus();
            Toast.makeText(this, Tr.t(this, "This email is already registered. Please login.")
                    , Toast.LENGTH_SHORT).show();
            return;
        }

        // Save user in database and store ID in SharedPreferences
        int userId = dbHelper.addUserAndGetId(userEmail, userPassword);

        if (userId == -1) {
            Log.e(TAG, MSG_ERROR);
            Toast.makeText(this, Tr.t(this, "Could not create account. Please try again."), Toast.LENGTH_SHORT).show();
            return;
        }

        Log.i(TAG, MSG_INFO);
        saveEventToFile(MSG_INFO + " Email: " + userEmail);

        AppUtils.setCurrentUserId(this, userId);

        Toast.makeText(this, Tr.t(this, "Account created successfully"), Toast.LENGTH_SHORT).show();

        // Go to home page and clear the back stack
        Intent intent = new Intent(this, homepage.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * Custom event log that saves important events (like creating a new account) to a local file.
     */
    private void saveEventToFile(String eventMessage) {
        String timeStamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
        String logEntry = timeStamp + " - " + eventMessage + "\n";

        try (FileOutputStream fos = openFileOutput("event_log.txt", MODE_APPEND)) {
            fos.write(logEntry.getBytes());
        } catch (Exception e) {
            Log.e(TAG, "Failed to write event to file", e);
        }
    }

    public void logininsignup(View v) {
        Intent intent = new Intent(this, login.class);
        startActivity(intent);
        finish();
    }

    public void instgram(View v) {
        AppUtils.openUrl(this, AppUtils.INSTAGRAM_URL);
    }

    public void twitter(View v) {
        AppUtils.openUrl(this, AppUtils.TWITTER_URL);
    }
}