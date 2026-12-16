package com.example.mymallmate;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RatingBar;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class feedback extends AppCompatActivity {

    private DBHelper dbHelper;

    // Views
    private EditText editTextName;
    private EditText editTextComment;
    private RatingBar ratingBar;
    private Button buttonSubmitFeedback;
    private Button btnViewMyFeedback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        AppUtils.applyNightMode(this);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_feedback);
        AppUtils.applyBackground(this);

        // Database
        dbHelper = new DBHelper(this);

        // Connect Views
        editTextName = findViewById(R.id.editTextName);
        editTextComment = findViewById(R.id.editTextComment);
        ratingBar = findViewById(R.id.ratingBar);
        buttonSubmitFeedback = findViewById(R.id.buttonSubmitFeedback);
        btnViewMyFeedback = findViewById(R.id.btnViewMyFeedback);

        // The feedback is linked to the logged-in account, so show the account instead of
        // an editable name that would not be saved anywhere.
        if (editTextName != null) {
            String accountEmail = dbHelper.getUserEmail(AppUtils.getCurrentUserId(this));
            if (accountEmail != null) {
                editTextName.setText(accountEmail);
                editTextName.setEnabled(false);
            }
        }

        // Window Insets
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {
                    Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                    return insets;
                }
        );

        // Back Button
        ImageButton btnBack = findViewById(R.id.btnBackFeedback);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        // Submit Feedback
        if (buttonSubmitFeedback != null) {
            buttonSubmitFeedback.setOnClickListener(v -> {
                String feedbackText = editTextComment.getText().toString().trim();
                int rating = (ratingBar != null) ? Math.round(ratingBar.getRating()) : 5;

                if (feedbackText.isEmpty()) {
                    Toast.makeText(this, Tr.t(this, "Please write your feedback first."), Toast.LENGTH_SHORT).show();
                    return;
                }

                if (rating < 1) {
                    Toast.makeText(this, Tr.t(this, "Please select a star rating."), Toast.LENGTH_SHORT).show();
                    return;
                }

                int currentUserId = AppUtils.getCurrentUserId(this);

                // Store_ID = -1 means general feedback about the app / mall (not a single store).
                dbHelper.addFeedbackWithUser(currentUserId, feedbackText, rating, -1);

                Toast.makeText(this, Tr.t(this, "Feedback submitted successfully!"), Toast.LENGTH_SHORT).show();

                editTextComment.setText("");
                if (ratingBar != null) ratingBar.setRating(0);
            });
        }

        // View My Feedback Button
        if (btnViewMyFeedback != null) {
            btnViewMyFeedback.setOnClickListener(v -> {
                Intent intent = new Intent(this, MyFeedbackActivity.class);
                startActivity(intent);
            });
        }
    }

    // Instagram
    public void instgram(View v) {
        AppUtils.openUrl(this, AppUtils.INSTAGRAM_URL);
    }

    // Twitter
    public void twitter(View v) {
        AppUtils.openUrl(this, AppUtils.TWITTER_URL);
    }
}