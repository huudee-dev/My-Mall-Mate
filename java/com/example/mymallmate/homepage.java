package com.example.mymallmate;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.SearchView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.List;

public class homepage extends AppCompatActivity {

    // IMPORTANT: these names must match the Mall_Name values stored in the Stores table.
    private static final String MALL_NOOR = "Al Noor Mall";
    private static final String MALL_RASHID = "Al Rashid Mall";
    private static final String MALL_ALIYA = "Al Aliya Mall";
    private static final String MALL_MANAR = "Manar Mall";

    // true  = next click sorts A-Z
    // false = next click sorts Z-A
    private boolean nextSortIsAscending = true;

    // Special Offers section
    private static final int FEATURED_OFFERS_COUNT = 4;

    private DBHelper dbHelper;
    private LinearLayout offersSection;
    private LinearLayout offersContainer;
    private TextView tvSeeAllOffers;
    private boolean showingAllOffers = false;
    private boolean hasOffers = false;
    private boolean searchActive = false;
    private View parkingCard;
    private TextView tvParkingSubtitle;
    private View pickupCard;
    private View plannerCard;
    private TextView tvPlannerSubtitle;

    // Notification permission for the shopping reminders (Android 13+)
    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    granted -> PlannerHelper.onNotificationPermissionResult(this, granted, this::loadPlannerCard));

    // Camera: the photo of the parking spot (the app that takes it is the phone's camera app)
    private final ActivityResultLauncher<Uri> takePicture =
            registerForActivityResult(new ActivityResultContracts.TakePicture(),
                    ok -> ParkingHelper.onPhotoTaken(this, ok, this::loadParkingCard, this::launchCamera));

    // Location permission for "Pick me up"
    private final ActivityResultLauncher<String[]> locationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> PickupHelper.onPermissionResult(this, result));

    private LinearLayout mallsContainer;
    private TextView emptyMallsView;
    private CardView cardNoor, cardRashid, cardAliya, cardManar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        AppUtils.applyNightMode(this);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        // Not logged in -> go back to the welcome screen
        if (AppUtils.getCurrentUserId(this) == -1) {
            Intent intent = new Intent(this, WelcomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        setContentView(R.layout.activity_homepage);
        AppUtils.applyBackground(this);
        AppUtils.highlightNav(this, R.id.navHome);

        // Database (make sure the default stores and sample offers exist)
        dbHelper = new DBHelper(this);
        dbHelper.insertDefaultStores();
        dbHelper.insertDefaultOffers();

        // EDGE TO EDGE
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {
                    Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                    return insets;
                }
        );

        // MALL CARDS
        cardNoor = findViewById(R.id.cardNoorMall);
        cardRashid = findViewById(R.id.cardRashidMall);
        cardAliya = findViewById(R.id.cardAliyaMall);
        cardManar = findViewById(R.id.cardManarMall);

        // SPECIAL OFFERS (filled in onResume, so it is always up to date)
        offersSection = findViewById(R.id.offersSection);
        offersContainer = findViewById(R.id.offersContainer);
        tvSeeAllOffers = findViewById(R.id.tvSeeAllOffers);
        if (tvSeeAllOffers != null) {
            // "See All" / "Show Less" works inside this same screen - no new Activity.
            tvSeeAllOffers.setOnClickListener(v -> {
                showingAllOffers = !showingAllOffers;
                loadOffers();
            });
        }

        // WHERE'S MY CAR? card: opens the parking dialog (no new Activity)
        parkingCard = findViewById(R.id.cardParking);
        tvParkingSubtitle = findViewById(R.id.tvParkingSubtitle);
        if (parkingCard != null) {
            parkingCard.setOnClickListener(v -> ParkingHelper.showDialog(this, this::loadParkingCard, this::launchCamera));
        }

        // SMART SHOPPING PLANNER card: opens the planner bottom sheet (no new Activity)
        plannerCard = findViewById(R.id.cardPlanner);
        tvPlannerSubtitle = findViewById(R.id.tvPlannerSubtitle);
        if (plannerCard != null) {
            plannerCard.setOnClickListener(v ->
                    PlannerHelper.show(this, this::loadPlannerCard, notificationPermission));
        }

        // PICK ME UP card: shares the user's real location with the driver
        pickupCard = findViewById(R.id.cardPickup);
        if (pickupCard != null) {
            pickupCard.setOnClickListener(v -> PickupHelper.start(this, locationPermission));
        }

        // MALL CONTAINER + "no results" message
        mallsContainer = findViewById(R.id.mallsContainer);
        emptyMallsView = new TextView(this);
        emptyMallsView.setText(Tr.t(this, "No malls found"));
        emptyMallsView.setTextSize(16);
        emptyMallsView.setGravity(Gravity.CENTER);
        emptyMallsView.setPadding(0, 48, 0, 48);
        emptyMallsView.setVisibility(View.GONE);
        mallsContainer.addView(emptyMallsView);

        // SORT BUTTON
        Button buttonSort = findViewById(R.id.buttonSort);
        if (buttonSort != null) {
            buttonSort.setText(R.string.sort_a_z);
            buttonSort.setOnClickListener(v -> {
                if (nextSortIsAscending) {
                    // A -> Z
                    showMallsInOrder(cardAliya, cardNoor, cardRashid, cardManar);
                    buttonSort.setText(R.string.sort_z_a);
                } else {
                    // Z -> A
                    showMallsInOrder(cardManar, cardRashid, cardNoor, cardAliya);
                    buttonSort.setText(R.string.sort_a_z);
                }
                nextSortIsAscending = !nextSortIsAscending;
            });
        }

        // MALL CARD CLICK LISTENERS
        cardNoor.setOnClickListener(v -> openMallDetails(MALL_NOOR));
        cardRashid.setOnClickListener(v -> openMallDetails(MALL_RASHID));
        cardAliya.setOnClickListener(v -> openMallDetails(MALL_ALIYA));
        cardManar.setOnClickListener(v -> openMallDetails(MALL_MANAR));

        // SEARCH VIEW
        SearchView searchView = findViewById(R.id.SearchViewMalls);
        if (searchView != null) {
            AppUtils.styleSearchView(searchView);
            searchView.setOnQueryTextListener(
                    new SearchView.OnQueryTextListener() {
                        @Override
                        public boolean onQueryTextSubmit(String query) {
                            filterMalls(query);
                            searchView.clearFocus();
                            return true;
                        }

                        @Override
                        public boolean onQueryTextChange(String newText) {
                            filterMalls(newText);
                            return true;
                        }
                    }
            );
        }

        // BOTTOM NAVIGATION
        ImageButton navFavorites = findViewById(R.id.navFavorites);
        ImageButton navNotifications = findViewById(R.id.navNotifications);
        ImageButton navSettings = findViewById(R.id.navSettings);

        // (navHome: already on the homepage)

        if (navFavorites != null) {
            navFavorites.setOnClickListener(v ->
                    startActivity(new Intent(homepage.this, FavoritesActivity.class)));
        }

        if (navNotifications != null) {
            navNotifications.setOnClickListener(v ->
                    Toast.makeText(homepage.this, Tr.t(homepage.this, "Notifications coming soon"), Toast.LENGTH_SHORT).show()
            );
        }

        if (navSettings != null) {
            navSettings.setOnClickListener(v ->
                    startActivity(new Intent(homepage.this, SettingsActivity.class)));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadOffers();
        loadParkingCard();
        loadPlannerCard();
    }

    // ------------------------------------------------------------------
    // Special Offers
    // ------------------------------------------------------------------

    private void loadPlannerCard() {
        if (tvPlannerSubtitle == null) return;
        tvPlannerSubtitle.setText(PlannerHelper.cardSubtitle(this));
    }

    private void launchCamera(Uri output) {
        try {
            takePicture.launch(output);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, Tr.t(this, "No camera app found on this phone"), Toast.LENGTH_SHORT).show();
        }
    }

    private void loadParkingCard() {
        if (tvParkingSubtitle == null) return;
        tvParkingSubtitle.setText(ParkingHelper.hasSpot(this)
                ? ParkingHelper.summary(this)
                : Tr.t(this, "Save your parking spot in seconds"));
    }

    private void loadOffers() {
        // onCreate returns early when nobody is logged in, so the views may not exist.
        if (dbHelper == null || offersSection == null || offersContainer == null) return;

        List<Offer> all = dbHelper.getActiveOffers();
        hasOffers = !all.isEmpty();

        offersContainer.removeAllViews();

        if (!hasOffers) {
            updateOffersVisibility();
            return;
        }

        List<Offer> shown = showingAllOffers ? all : pickFeatured(all, FEATURED_OFFERS_COUNT);
        for (Offer offer : shown) {
            offersContainer.addView(OfferCardFactory.create(this, offersContainer, offer));
        }

        // "See All" only makes sense when there is more than the featured selection.
        if (tvSeeAllOffers != null) {
            boolean hasMore = all.size() > FEATURED_OFFERS_COUNT;
            tvSeeAllOffers.setVisibility(hasMore ? View.VISIBLE : View.GONE);
            tvSeeAllOffers.setText(showingAllOffers ? R.string.show_less : R.string.see_all);
        }

        updateOffersVisibility();
    }

    // Featured = the best offer of each mall first (so offers are not all from one mall),
    // then the next best ones until we reach "max".
    private List<Offer> pickFeatured(List<Offer> all, int max) {
        List<Offer> featured = new ArrayList<>();
        List<String> malls = new ArrayList<>();

        for (Offer offer : all) {
            if (featured.size() >= max) break;
            if (!malls.contains(offer.mallName)) {
                malls.add(offer.mallName);
                featured.add(offer);
            }
        }
        for (Offer offer : all) {
            if (featured.size() >= max) break;
            if (!featured.contains(offer)) featured.add(offer);
        }
        return featured;
    }

    // The offers are hidden while the user is searching for a mall, and when there are none.
    private void updateOffersVisibility() {
        if (parkingCard != null) parkingCard.setVisibility(searchActive ? View.GONE : View.VISIBLE);
        if (pickupCard != null) pickupCard.setVisibility(searchActive ? View.GONE : View.VISIBLE);
        if (plannerCard != null) plannerCard.setVisibility(searchActive ? View.GONE : View.VISIBLE);
        if (offersSection == null) return;
        offersSection.setVisibility(hasOffers && !searchActive ? View.VISIBLE : View.GONE);
    }

    // Re-add the mall cards in the requested order (the "no results" view always stays last)
    private void showMallsInOrder(CardView first, CardView second, CardView third, CardView fourth) {
        mallsContainer.removeAllViews();
        mallsContainer.addView(first);
        mallsContainer.addView(second);
        mallsContainer.addView(third);
        mallsContainer.addView(fourth);
        mallsContainer.addView(emptyMallsView);
    }

    // Search by English or Arabic name
    private void filterMalls(String textInput) {
        String query = (textInput == null) ? "" : textInput.toLowerCase().trim();

        int visible = 0;
        visible += setVisible(cardNoor, matchesQuery("al noor mall", "النور", query));
        visible += setVisible(cardRashid, matchesQuery("al rashid mall", "الراشد", query));
        visible += setVisible(cardAliya, matchesQuery("al aliya mall", "العالية", query));
        visible += setVisible(cardManar, matchesQuery("manar mall", "المنار", query));

        emptyMallsView.setVisibility(visible == 0 ? View.VISIBLE : View.GONE);

        searchActive = !query.isEmpty();
        updateOffersVisibility();
    }

    private int setVisible(CardView card, boolean show) {
        card.setVisibility(show ? View.VISIBLE : View.GONE);
        return show ? 1 : 0;
    }

    private boolean matchesQuery(String nameEn, String nameAr, String query) {
        if (query.isEmpty()) return true;
        return nameEn.contains(query) || nameAr.contains(query);
    }

    // Open Mall Details
    private void openMallDetails(String mallName) {
        Intent intent = new Intent(homepage.this, MallDetailsActivity.class);
        intent.putExtra("MALL_NAME", mallName);
        startActivity(intent);
    }
}