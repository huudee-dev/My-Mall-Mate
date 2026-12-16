package com.example.mymallmate;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class FavoritesActivity extends AppCompatActivity {

    // Views
    private LinearLayout favoritesContainer;
    private LinearLayout emptyFavoritesView;
    private DBHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {


        AppUtils.applyNightMode(this);

        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        dbHelper = new DBHelper(this);

        setContentView(R.layout.activity_favorites);
        AppUtils.applyBackground(this);
        AppUtils.highlightNav(this, R.id.navFavorites);

        // Window insets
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


        // Connect views
        ImageButton btnBack =
                findViewById(R.id.btnBackFavorites);

        favoritesContainer =
                findViewById(R.id.favoritesContainer);

        emptyFavoritesView =
                findViewById(R.id.emptyFavoritesView);

        // Back button
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }


        // Bottom navigation
        ImageButton navHome =
                findViewById(R.id.navHome);

        ImageButton navNotifications =
                findViewById(R.id.navNotifications);

        ImageButton navSettings =
                findViewById(R.id.navSettings);

        if (navHome != null) {

            navHome.setOnClickListener(v -> {

                Intent intent =
                        new Intent(this, homepage.class);

                intent.setFlags(
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                );

                startActivity(intent);
            });
        }

        if (navNotifications != null) {

            navNotifications.setOnClickListener(v ->
                    Toast.makeText(
                            this,
                            Tr.t(this, "Notifications coming soon"),
                            Toast.LENGTH_SHORT
                    ).show()
            );
        }

        if (navSettings != null) {

            navSettings.setOnClickListener(v -> {

                Intent intent =
                        new Intent(
                                this,
                                SettingsActivity.class
                        );

                startActivity(intent);
            });
        }


        // Load favorites
        loadFavorites();
    }


    // Refresh favorites
    @Override
    protected void onResume() {

        super.onResume();

        loadFavorites();
    }

    // Load favorites from database
    private void loadFavorites() {

        if (favoritesContainer == null) {
            return;
        }

        favoritesContainer.removeAllViews();

        android.database.Cursor cursor =
                dbHelper.getFavoriteStores();

        if (!cursor.moveToFirst()) {

            if (emptyFavoritesView != null) {
                emptyFavoritesView.setVisibility(
                        View.VISIBLE
                );
            }

        } else {

            if (emptyFavoritesView != null) {
                emptyFavoritesView.setVisibility(
                        View.GONE
                );
            }

            do {

                String storeName =
                        cursor.getString(
                                cursor.getColumnIndexOrThrow(
                                        "Store_Name"
                                )
                        );

                String category =
                        cursor.getString(
                                cursor.getColumnIndexOrThrow(
                                        "category"
                                )
                        );

                addFavoriteCard(storeName, category);

            } while (cursor.moveToNext());
        }

        cursor.close();
    }


    // Add favorite card
    private void addFavoriteCard(String storeName, String category) {

        CardView cardView =
                new CardView(this);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        int margin12Px =
                (int) TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        12,
                        getResources().getDisplayMetrics()
                );

        cardParams.setMargins(
                0,
                0,
                0,
                margin12Px
        );

        cardView.setLayoutParams(cardParams);

        cardView.setRadius(
                TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        16,
                        getResources().getDisplayMetrics()
                )
        );

        cardView.setCardElevation(
                TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        3,
                        getResources().getDisplayMetrics()
                )
        );


        // Card Container
        LinearLayout container =
                new LinearLayout(this);

        container.setOrientation(
                LinearLayout.HORIZONTAL
        );

        int padding16Px =
                (int) TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        16,
                        getResources().getDisplayMetrics()
                );

        container.setPadding(
                padding16Px,
                padding16Px,
                padding16Px,
                padding16Px
        );

        container.setGravity(
                Gravity.CENTER_VERTICAL
        );

        // Store image
        int logoRes =
                getStoreLogo(storeName);

        int imgSizePx =
                (int) TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        52,
                        getResources().getDisplayMetrics()
                );

        ImageView imageView =
                new ImageView(this);

        LinearLayout.LayoutParams imgParams =
                new LinearLayout.LayoutParams(
                        imgSizePx,
                        imgSizePx
                );

        imgParams.setMargins(
                0,
                0,
                padding16Px,
                0
        );

        imageView.setLayoutParams(imgParams);

        imageView.setImageResource(logoRes);

        imageView.setScaleType(
                ImageView.ScaleType.FIT_CENTER
        );

        container.addView(imageView);


        // Store information
        LinearLayout textLayout =
                new LinearLayout(this);

        textLayout.setOrientation(
                LinearLayout.VERTICAL
        );

        textLayout.setGravity(
                Gravity.CENTER_VERTICAL
        );

        textLayout.setLayoutParams(
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        TextView tvTitle =
                new TextView(this);

        tvTitle.setText(storeName);

        tvTitle.setTextSize(16);

        tvTitle.setTypeface(
                null,
                Typeface.BOLD
        );

        TypedValue primaryColor =
                new TypedValue();

        getTheme().resolveAttribute(
                android.R.attr.textColorPrimary,
                primaryColor,
                true
        );

        tvTitle.setTextColor(
                primaryColor.data != 0
                        ? primaryColor.data
                        : 0xFF1A214D
        );

        TextView tvSubtitle =
                new TextView(this);

        tvSubtitle.setText(Tr.t(this,
                (category != null && !category.isEmpty()) ? category : "Store & Shop"
        ));

        tvSubtitle.setTextSize(12);

        tvSubtitle.setTextColor(
                0xFF78909C
        );

        textLayout.addView(tvTitle);

        textLayout.addView(tvSubtitle);

        container.addView(textLayout);


        // Remove favorite button
        ImageView btnRemove =
                new ImageView(this);

        int iconSizePx =
                (int) TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        36,
                        getResources().getDisplayMetrics()
                );

        LinearLayout.LayoutParams btnParams =
                new LinearLayout.LayoutParams(
                        iconSizePx,
                        iconSizePx
                );

        btnRemove.setLayoutParams(btnParams);

        btnRemove.setImageResource(
                R.drawable.addtofavorites
        );

        btnRemove.setPadding(
                6,
                6,
                6,
                6
        );

        btnRemove.setClickable(true);

        btnRemove.setFocusable(true);

        btnRemove.setOnClickListener(v -> {

            removeFavorite(storeName);

            Toast.makeText(
                    this,
                    Tr.t(this, "Removed from Favorites"),
                    Toast.LENGTH_SHORT
            ).show();

            loadFavorites();
        });

        container.addView(btnRemove);

        cardView.addView(container);


        // Open store details
        cardView.setClickable(true);

        cardView.setFocusable(true);

        TypedValue selectValue =
                new TypedValue();

        getTheme().resolveAttribute(
                android.R.attr.selectableItemBackground,
                selectValue,
                true
        );

        if (selectValue.resourceId != 0) {

            cardView.setForeground(
                    AppCompatResources.getDrawable(
                            this,
                            selectValue.resourceId
                    )
            );
        }

        cardView.setOnClickListener(v -> {

            Intent intent =
                    new Intent(
                            this,
                            StoreDetailsActivity.class
                    );

            intent.putExtra(
                    "STORE_NAME",
                    storeName
            );

            intent.putExtra(
                    "STORE_CATEGORY",
                    category
            );

            intent.putExtra(
                    "STORE_IMAGE",
                    logoRes
            );

            startActivity(intent);
        });

        favoritesContainer.addView(cardView);
    }


    // Remove favorite
    private void removeFavorite(String storeName) {

        int storeId =
                dbHelper.getStoreId(storeName);

        if (storeId != -1) {

            dbHelper.removeFavorite(storeId);
        }
    }


    // Store logo
    private int getStoreLogo(String storeName) {

        String lower =
                storeName.toLowerCase();

        if (lower.contains("sephora"))
            return R.drawable.sephora;

        if (lower.contains("zara"))
            return R.drawable.zara;

        if (lower.contains("apple"))
            return R.drawable.apple;

        if (lower.contains("h&m") ||
                lower.contains("handm"))
            return R.drawable.handm;

        if (lower.contains("adidas"))
            return R.drawable.adidas;

        if (lower.contains("mcdonald"))
            return R.drawable.mcdonalds;

        if (lower.contains("pizza"))
            return R.drawable.pizzahut;

        if (lower.contains("starbucks"))
            return R.drawable.starbucks;

        if (lower.contains("cinnabon"))
            return R.drawable.cinnabon;

        if (lower.contains("pull"))
            return R.drawable.pullandbearlogo;

        if (lower.contains("nike"))
            return R.drawable.nikelogo;

        if (lower.contains("burger"))
            return R.drawable.burgerkinglogo;

        if (lower.contains("dunkin"))
            return R.drawable.dunkinlogo;

        if (lower.contains("centrepoint") || lower.contains("centerpoint"))
            return R.drawable.centrepointlogo;

        if (lower.contains("red tag") || lower.contains("redtag"))
            return R.drawable.redtaglogo;

        if (lower.contains("kfc"))
            return R.drawable.kfclogo;

        if (lower.contains("hardee"))
            return R.drawable.hardeeslogo;

        if (lower.contains("jarir"))
            return R.drawable.jarir;

        if (lower.contains("waikiki") || lower.contains("lcwaikiki"))
            return R.drawable.lcwaikikilogo;

        if (lower.contains("subway"))
            return R.drawable.subway;

        return R.drawable.logo;
    }
}