package com.example.mymallmate;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class MyFeedbackActivity extends AppCompatActivity {

    private DBHelper dbHelper;
    private RecyclerView recyclerView;
    private LinearLayout emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        AppUtils.applyNightMode(this);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_my_feedback);
        AppUtils.applyBackground(this);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        dbHelper = new DBHelper(this);

        // Views
        ImageButton btnBack = findViewById(R.id.btnBackMyFeedback);
        recyclerView = findViewById(R.id.recyclerViewMyFeedback);
        emptyView = findViewById(R.id.emptyMyFeedbackView);

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        // Setup RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Bottom Navigation
        setupBottomNavigation();

        // Load User Feedback
        loadMyFeedback();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadMyFeedback();
    }

    private void loadMyFeedback() {
        int currentUserId = AppUtils.getCurrentUserId(this);

        List<FeedbackItem> feedbackList = new ArrayList<>();

        if (currentUserId != -1) {
            Cursor cursor = dbHelper.getFeedbackByUserId(currentUserId);
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    int id = cursor.getInt(cursor.getColumnIndexOrThrow("ID"));
                    int userId = cursor.getInt(cursor.getColumnIndexOrThrow("User_ID"));
                    String message = cursor.getString(cursor.getColumnIndexOrThrow("message"));
                    int rating = cursor.getInt(cursor.getColumnIndexOrThrow("rating"));
                    String storeName = cursor.getString(cursor.getColumnIndexOrThrow("Store_Name"));

                    feedbackList.add(new FeedbackItem(id, userId, message, rating, storeName));
                }
                cursor.close();
            }
        }

        if (feedbackList.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            if (emptyView != null) emptyView.setVisibility(View.VISIBLE);
        } else {
            if (emptyView != null) emptyView.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
            MyFeedbackAdapter adapter = new MyFeedbackAdapter(feedbackList);
            recyclerView.setAdapter(adapter);
        }
    }

    private void setupBottomNavigation() {
        ImageButton navHome = findViewById(R.id.navHome);
        ImageButton navFavorites = findViewById(R.id.navFavorites);
        ImageButton navNotifications = findViewById(R.id.navNotifications);
        ImageButton navSettings = findViewById(R.id.navSettings);

        if (navHome != null) {
            navHome.setOnClickListener(v -> {
                Intent intent = new Intent(this, homepage.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
            });
        }

        if (navFavorites != null) {
            navFavorites.setOnClickListener(v -> {
                Intent intent = new Intent(this, FavoritesActivity.class);
                startActivity(intent);
            });
        }

        if (navNotifications != null) {
            navNotifications.setOnClickListener(v ->
                    Toast.makeText(this, Tr.t(this, "Notifications coming soon"), Toast.LENGTH_SHORT).show()
            );
        }

        if (navSettings != null) {
            navSettings.setOnClickListener(v -> {
                Intent intent = new Intent(this, SettingsActivity.class);
                startActivity(intent);
            });
        }
    }
}