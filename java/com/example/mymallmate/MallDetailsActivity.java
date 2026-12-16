package com.example.mymallmate;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SearchView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.List;

public class MallDetailsActivity extends AppCompatActivity {

    private static final int FILTER_ALL = 0;
    private static final int FILTER_STORES = 1;
    private static final int FILTER_RESTAURANTS = 2;

    private static final int COLOR_SELECTED = 0xFF2F81EF;   // brand blue
    private static final int COLOR_UNSELECTED = 0xFFE3F2FD; // very light blue (unselected chip)

    private DBHelper dbHelper;

    private LinearLayout layoutStores;
    private LinearLayout layoutRestaurants;
    private LinearLayout storesMainContainer;
    private SearchView searchStores;
    private TextView emptyView;

    private Button btnAll;
    private Button btnFashion;
    private Button btnRestaurants;

    // "Offers in This Mall" section (only offers of the opened mall)
    private LinearLayout offersSection;
    private LinearLayout offersContainer;
    private final List<Offer> mallOffers = new ArrayList<>();

    private int currentFilter = FILTER_ALL;
    private String currentQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        AppUtils.applyNightMode(this);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_mall_details);
        AppUtils.applyBackground(this);

        dbHelper = new DBHelper(this);

        // EDGE TO EDGE
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {
                    Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                    return insets;
                }
        );

        // BACK BUTTON
        ImageButton btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        // MALL NAME
        TextView tvMallName = findViewById(R.id.textViewMallName);
        String intentMallName = getIntent().getStringExtra("MALL_NAME");
        final String mallName = (intentMallName != null) ? intentMallName : "Mall Details";
        tvMallName.setText(Tr.t(this, mallName));

        // STORE CONTAINERS
        storesMainContainer = findViewById(R.id.storesMainContainer);
        layoutStores = findViewById(R.id.linearLayoutStores);
        layoutRestaurants = findViewById(R.id.linearLayoutRestaurants);

        // Remove the sample cards that exist in the XML; real data comes from the database.
        if (layoutStores != null) layoutStores.removeAllViews();
        if (layoutRestaurants != null) layoutRestaurants.removeAllViews();

        // "Nothing found" message
        emptyView = new TextView(this);
        emptyView.setText(Tr.t(this, "No stores found"));
        emptyView.setTextSize(16);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setPadding(0, 48, 0, 48);
        emptyView.setVisibility(View.GONE);
        if (storesMainContainer != null) storesMainContainer.addView(emptyView);

        // SEARCH
        searchStores = findViewById(R.id.searchStores);
        if (searchStores != null) {
            AppUtils.styleSearchView(searchStores);
            searchStores.setOnQueryTextListener(
                    new SearchView.OnQueryTextListener() {
                        @Override
                        public boolean onQueryTextSubmit(String query) {
                            currentQuery = normalize(query);
                            applyFilters();
                            searchStores.clearFocus();
                            return true;
                        }

                        @Override
                        public boolean onQueryTextChange(String newText) {
                            currentQuery = normalize(newText);
                            applyFilters();
                            return true;
                        }
                    }
            );
        }

        // CATEGORY BUTTONS
        btnAll = findViewById(R.id.btnAll);
        btnFashion = findViewById(R.id.btnFashion);
        btnRestaurants = findViewById(R.id.btnRestaurants);

        if (btnAll != null) {
            btnAll.setOnClickListener(v -> {
                currentFilter = FILTER_ALL;
                applyFilters();
            });
        }

        if (btnFashion != null) {
            btnFashion.setOnClickListener(v -> {
                currentFilter = FILTER_STORES;
                applyFilters();
            });
        }

        if (btnRestaurants != null) {
            btnRestaurants.setOnClickListener(v -> {
                currentFilter = FILTER_RESTAURANTS;
                applyFilters();
            });
        }

        // Populate mall data
        populateMallData(mallName);
        populateOffers(mallName);
        applyFilters();
    }

    // ------------------------------------------------------------------
    // Offers in This Mall
    // ------------------------------------------------------------------

    private void populateOffers(String mallName) {

        offersSection = findViewById(R.id.offersSection);
        offersContainer = findViewById(R.id.offersContainer);
        if (offersSection == null || offersContainer == null) return;

        offersContainer.removeAllViews();
        mallOffers.clear();

        // The query joins Offers with Stores and keeps only this mall's stores.
        mallOffers.addAll(dbHelper.getActiveOffersByMall(mallName));

        for (Offer offer : mallOffers) {
            offersContainer.addView(OfferCardFactory.create(this, offersContainer, offer));
        }

        // No offers -> hide the whole section (no empty title).
        offersSection.setVisibility(mallOffers.isEmpty() ? View.GONE : View.VISIBLE);
    }

    // Follows the same category buttons and search box as the store list.
    // Child i of offersContainer is the card of mallOffers.get(i).
    private void filterOffers() {
        if (offersSection == null || offersContainer == null || mallOffers.isEmpty()) return;

        boolean showStores = currentFilter != FILTER_RESTAURANTS;
        boolean showRestaurants = currentFilter != FILTER_STORES;

        int visible = 0;
        for (int i = 0; i < offersContainer.getChildCount() && i < mallOffers.size(); i++) {
            Offer offer = mallOffers.get(i);

            boolean categoryOk = isRestaurantCategory(offer.category) ? showRestaurants : showStores;
            String searchable = normalize(offer.storeName + " " + offer.title + " " + offer.category);
            boolean matches = categoryOk && (currentQuery.isEmpty() || searchable.contains(currentQuery));

            offersContainer.getChildAt(i).setVisibility(matches ? View.VISIBLE : View.GONE);
            if (matches) visible++;
        }

        offersSection.setVisibility(visible > 0 ? View.VISIBLE : View.GONE);
    }

    private void populateMallData(String mallName) {

        Cursor cursor = dbHelper.getStoresByMall(mallName);

        while (cursor.moveToNext()) {

            String storeName = cursor.getString(cursor.getColumnIndexOrThrow("Store_Name"));
            String category = cursor.getString(cursor.getColumnIndexOrThrow("category"));
            if (category == null) category = "";

            int imageResId = getStoreImage(storeName);

            if (isRestaurantCategory(category)) {
                addCardItem(layoutRestaurants, storeName, category, imageResId, "🍔");
            } else {
                addCardItem(layoutStores, storeName, category, imageResId, "🛍️");
            }
        }

        cursor.close();
    }

    private boolean isRestaurantCategory(String category) {
        return category.equals("Fast Food")
                || category.equals("Pizza")
                || category.equals("Coffee & Cafe")
                || category.equals("Bakery & Desserts")
                || category.equals("Coffee & Donuts")
                || category.equals("Fried Chicken")
                || category.equals("Sandwiches");
    }

    private int getStoreImage(String storeName) {

        switch (storeName) {

            case "Zara":
                return R.drawable.zara;

            case "H&M":
                return R.drawable.handm;

            case "Adidas":
                return R.drawable.adidas;

            case "Apple Store":
                return R.drawable.apple;

            case "Sephora":
                return R.drawable.sephora;

            case "McDonald's":
                return R.drawable.mcdonalds;

            case "Pizza Hut":
                return R.drawable.pizzahut;

            case "Starbucks":
                return R.drawable.starbucks;

            case "Cinnabon":
                return R.drawable.cinnabon;

            case "Pull & Bear":
                return R.drawable.pullandbearlogo;

            case "Nike Store":
            case "Nike":
                return R.drawable.nikelogo;

            case "Burger King":
                return R.drawable.burgerkinglogo;

            case "Dunkin' Donuts":
            case "Dunkin Donuts":
            case "Dunkin":
                return R.drawable.dunkinlogo;

            case "Centrepoint":
            case "Centerpoint":
                return R.drawable.centrepointlogo;

            case "Red Tag":
            case "RedTag":
                return R.drawable.redtaglogo;

            case "KFC":
                return R.drawable.kfclogo;

            case "Hardee's":
            case "Hardees":
                return R.drawable.hardeeslogo;

            case "Jarir Bookstore":
            case "Jarir":
                return R.drawable.jarir;

            case "LC Waikiki":
                return R.drawable.lcwaikikilogo;

            case "Subway":
                return R.drawable.subway;

            default:
                return R.drawable.logo;
        }
    }

    // ------------------------------------------------------------------
    // Search + category filtering
    // ------------------------------------------------------------------

    private String normalize(String text) {
        return (text == null) ? "" : text.toLowerCase().trim();
    }

    private void applyFilters() {

        boolean showStores = currentFilter != FILTER_RESTAURANTS;
        boolean showRestaurants = currentFilter != FILTER_STORES;

        if (layoutStores != null) layoutStores.setVisibility(showStores ? View.VISIBLE : View.GONE);
        if (layoutRestaurants != null) layoutRestaurants.setVisibility(showRestaurants ? View.VISIBLE : View.GONE);

        int visibleCount = 0;
        if (showStores) visibleCount += filterLayout(layoutStores);
        if (showRestaurants) visibleCount += filterLayout(layoutRestaurants);

        if (emptyView != null) {
            emptyView.setVisibility(visibleCount == 0 ? View.VISIBLE : View.GONE);
        }

        highlightButton(btnAll, currentFilter == FILTER_ALL);
        highlightButton(btnFashion, currentFilter == FILTER_STORES);
        highlightButton(btnRestaurants, currentFilter == FILTER_RESTAURANTS);

        filterOffers();
    }

    // Returns how many cards are visible after the search text is applied.
    private int filterLayout(LinearLayout parent) {
        if (parent == null) return 0;

        int visible = 0;
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);

            // Each card stores "name category" (lower case) in its tag.
            Object tag = child.getTag();
            String searchable = (tag instanceof String) ? (String) tag : "";

            boolean matches = currentQuery.isEmpty() || searchable.contains(currentQuery);
            child.setVisibility(matches ? View.VISIBLE : View.GONE);
            if (matches) visible++;
        }
        return visible;
    }

    private void highlightButton(Button button, boolean selected) {
        if (button == null) return;
        button.setBackgroundTintList(ColorStateList.valueOf(selected ? COLOR_SELECTED : COLOR_UNSELECTED));
        button.setTextColor(selected ? 0xFFFFFFFF : COLOR_SELECTED);
        button.setAlpha(selected ? 1.0f : 0.85f);
    }

    // ------------------------------------------------------------------
    // Card building
    // ------------------------------------------------------------------

    private void addCardItem(
            LinearLayout parentLayout,
            String title,
            String subtitle,
            int imageResId,
            String fallbackEmoji) {

        if (parentLayout == null) return;

        CardView cardView = new CardView(this);
        cardView.setTag((title + " " + subtitle).toLowerCase());

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        int margin12Px = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 12, getResources().getDisplayMetrics());
        cardParams.setMargins(0, 0, 0, margin12Px);
        cardView.setLayoutParams(cardParams);

        cardView.setRadius(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 16, getResources().getDisplayMetrics()));
        cardView.setCardElevation(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 3, getResources().getDisplayMetrics()));

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.HORIZONTAL);

        int padding16Px = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 16, getResources().getDisplayMetrics());
        container.setPadding(padding16Px, padding16Px, padding16Px, padding16Px);
        container.setGravity(Gravity.CENTER_VERTICAL);

        int imgSizePx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 52, getResources().getDisplayMetrics());

        if (imageResId != 0) {
            ImageView imageView = new ImageView(this);
            LinearLayout.LayoutParams imgParams = new LinearLayout.LayoutParams(imgSizePx, imgSizePx);
            imgParams.setMargins(0, 0, padding16Px, 0);
            imageView.setLayoutParams(imgParams);
            imageView.setImageResource(imageResId);
            imageView.setContentDescription(title);
            imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            container.addView(imageView);
        } else {
            TextView tvIcon = new TextView(this);
            tvIcon.setText(fallbackEmoji);
            tvIcon.setTextSize(26);
            tvIcon.setPadding(0, 0, padding16Px, 0);
            container.addView(tvIcon);
        }

        LinearLayout textLayout = new LinearLayout(this);
        textLayout.setOrientation(LinearLayout.VERTICAL);
        textLayout.setGravity(Gravity.CENTER_VERTICAL);
        textLayout.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(15);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setSingleLine(true);

        TypedValue primaryColor = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.textColorPrimary, primaryColor, true);
        tvTitle.setTextColor(primaryColor.data != 0 ? primaryColor.data : 0xFF000000);

        TextView tvSubtitle = new TextView(this);
        tvSubtitle.setText(Tr.t(this, subtitle));
        tvSubtitle.setTextSize(12);
        tvSubtitle.setSingleLine(true);
        tvSubtitle.setPadding(0, 4, 0, 0);
        tvSubtitle.setTextColor(0xFF78909C);

        textLayout.addView(tvTitle);
        textLayout.addView(tvSubtitle);
        container.addView(textLayout);
        cardView.addView(container);

        cardView.setClickable(true);
        cardView.setFocusable(true);

        TypedValue selectValue = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, selectValue, true);
        if (selectValue.resourceId != 0) {
            cardView.setForeground(AppCompatResources.getDrawable(this, selectValue.resourceId));
        }

        // Open Store details page on click
        cardView.setOnClickListener(v -> {
            Intent intent = new Intent(this, StoreDetailsActivity.class);
            intent.putExtra("STORE_NAME", title);
            intent.putExtra("STORE_CATEGORY", subtitle);
            intent.putExtra("STORE_IMAGE", imageResId);
            startActivity(intent);
        });

        parentLayout.addView(cardView);
    }
}