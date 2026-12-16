package com.example.mymallmate;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class StoreDetailsActivity extends AppCompatActivity {

    private DBHelper dbHelper;

    private LinearLayout commentsContainer;
    private EditText etNewComment;
    private RatingBar ratingBarNew;

    private int storeId = -1;
    private String storeName = "";
    private String storeCategory = "";
    private String mallName = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        AppUtils.applyNightMode(this);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_store_details);
        AppUtils.applyBackground(this);

        dbHelper = new DBHelper(this);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // ---------------- Intent extras + database lookups ----------------
        String intentStoreName = getIntent().getStringExtra("STORE_NAME");
        storeName = (intentStoreName != null) ? intentStoreName : "Sephora";
        storeId = dbHelper.getStoreId(storeName);

        // Category: use the database value (single source of truth), then the intent, then a default
        String dbCategory = dbHelper.getCategoryByStore(storeName);
        String intentCategory = getIntent().getStringExtra("STORE_CATEGORY");
        if (dbCategory != null && !dbCategory.isEmpty()) {
            storeCategory = dbCategory;
        } else if (intentCategory != null && !intentCategory.isEmpty()) {
            storeCategory = intentCategory;
        } else {
            storeCategory = "Store & Shop";
        }

        String dbMall = dbHelper.getMallNameByStore(storeName);
        mallName = (dbMall != null) ? dbMall : "";

        int intentStoreImageRes = getIntent().getIntExtra("STORE_IMAGE", R.drawable.logo);
        int storeImageRes = (intentStoreImageRes != 0) ? intentStoreImageRes : R.drawable.logo;

        // ---------------- Views ----------------
        ImageButton btnBack = findViewById(R.id.btnBackStore);
        ImageView imgStoreBanner = findViewById(R.id.imgStoreBanner);
        ImageView imgStoreLogo = findViewById(R.id.imgStoreLogo);
        TextView tvStoreTitle = findViewById(R.id.tvStoreTitle);
        TextView tvStoreCategory = findViewById(R.id.tvStoreCategory);
        ImageView btnFavoriteStore = findViewById(R.id.btnFavoriteStore);

        Button btnOnlineStore = findViewById(R.id.btnOnlineStore);
        Button btnLocation = findViewById(R.id.btnLocation);
        Button btnInformation = findViewById(R.id.btnInformation);

        commentsContainer = findViewById(R.id.commentsContainer);
        if (commentsContainer != null) {
            commentsContainer.removeAllViews();
        }

        etNewComment = findViewById(R.id.etNewComment);
        ratingBarNew = findViewById(R.id.ratingBarNew);
        Button btnAddComment = findViewById(R.id.btnAddComment);

        // ---------------- Banner + logo ----------------
        // Stores without their own banner photo use the photo of the mall they are in.
        int bannerRes = mallImage(mallName, storeImageRes);
        int logoRes = storeImageRes;

        String lowerName = storeName.toLowerCase();
        if (lowerName.contains("sephora")) {
            bannerRes = R.drawable.sephoraim;
            logoRes = R.drawable.sephora;
        } else if (lowerName.contains("h&m") || lowerName.contains("handm")) {
            bannerRes = R.drawable.handmim;
            logoRes = R.drawable.handm;
        } else if (lowerName.contains("adidas")) {
            bannerRes = R.drawable.adidasim;
            logoRes = R.drawable.adidas;
        } else if (lowerName.contains("zara")) {
            bannerRes = R.drawable.zaraim;
            logoRes = R.drawable.zara;
        } else if (lowerName.contains("apple")) {
            bannerRes = R.drawable.appleim;
            logoRes = R.drawable.apple;
        } else if (lowerName.contains("mcdonald")) {
            bannerRes = R.drawable.mcdonaldsimm;
            logoRes = R.drawable.mcdonalds;
        } else if (lowerName.contains("pizza")) {
            bannerRes = R.drawable.pizzahutim;
            logoRes = R.drawable.pizzahut;
        } else if (lowerName.contains("starbucks")) {
            bannerRes = R.drawable.starbucksim;
            logoRes = R.drawable.starbucks;
        } else if (lowerName.contains("cinnabon")) {
            bannerRes = R.drawable.cinnabonim;
            logoRes = R.drawable.cinnabon;
        } else if (lowerName.contains("pull")) {
            bannerRes = R.drawable.pullandbear;
            logoRes = R.drawable.pullandbearlogo;
        } else if (lowerName.contains("nike")) {
            bannerRes = R.drawable.nike;
            logoRes = R.drawable.nikelogo;
        } else if (lowerName.contains("burger")) {
            bannerRes = R.drawable.burgerking;
            logoRes = R.drawable.burgerkinglogo;
        } else if (lowerName.contains("dunkin")) {
            bannerRes = R.drawable.dunkin;
            logoRes = R.drawable.dunkinlogo;
        } else if (lowerName.contains("centrepoint") || lowerName.contains("centerpoint")) {
            bannerRes = R.drawable.centerpoint;
            logoRes = R.drawable.centrepointlogo;
        } else if (lowerName.contains("red tag") || lowerName.contains("redtag")) {
            bannerRes = R.drawable.redtag;
            logoRes = R.drawable.redtaglogo;
        } else if (lowerName.contains("kfc")) {
            bannerRes = R.drawable.kfc;
            logoRes = R.drawable.kfclogo;
        } else if (lowerName.contains("hardee")) {
            bannerRes = R.drawable.hardees;
            logoRes = R.drawable.hardeeslogo;
        } else if (lowerName.contains("jarir")) {
            bannerRes = R.drawable.jarir;
            logoRes = R.drawable.jarir;
        } else if (lowerName.contains("waikiki") || lowerName.contains("lcwaikiki")) {
            bannerRes = R.drawable.lcwaikiki;
            logoRes = R.drawable.lcwaikikilogo;
        } else if (lowerName.contains("subway")) {
            bannerRes = R.drawable.subway;
            logoRes = R.drawable.subway;
        }

        // ---------------- Populate data ----------------
        tvStoreTitle.setText(storeName);
        String categoryLabel = Tr.t(this, storeCategory);
        tvStoreCategory.setText(mallName.isEmpty() ? categoryLabel : categoryLabel + " • " + Tr.t(this, mallName));
        imgStoreBanner.setImageResource(bannerRes);
        imgStoreLogo.setImageResource(logoRes);

        // Back button
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        // ---------------- Bottom navigation ----------------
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
            navFavorites.setOnClickListener(v ->
                    startActivity(new Intent(this, FavoritesActivity.class)));
        }

        if (navNotifications != null) {
            navNotifications.setOnClickListener(v ->
                    Toast.makeText(this, Tr.t(this, "Notifications coming soon"), Toast.LENGTH_SHORT).show()
            );
        }

        if (navSettings != null) {
            navSettings.setOnClickListener(v ->
                    startActivity(new Intent(this, SettingsActivity.class)));
        }

        // ---------------- Favorite button ----------------
        if (btnFavoriteStore != null) {

            if (storeId != -1) {
                updateFavoriteIconState(btnFavoriteStore, storeId);
            } else {
                btnFavoriteStore.setAlpha(0.4f);
            }

            btnFavoriteStore.setOnClickListener(v -> {

                if (storeId == -1) {
                    Toast.makeText(this, Tr.t(this, "This store is not available"), Toast.LENGTH_SHORT).show();
                    return;
                }

                if (dbHelper.isFavorite(storeId)) {

                    dbHelper.removeFavorite(storeId);
                    setFavoriteLook(btnFavoriteStore, false, true);
                    Toast.makeText(this, Tr.t(this, "Removed from Favorites"), Toast.LENGTH_SHORT).show();

                } else {

                    dbHelper.addFavorite(storeId);
                    setFavoriteLook(btnFavoriteStore, true, true);
                    Toast.makeText(this, Tr.t(this, "Added to Favorites"), Toast.LENGTH_SHORT).show();
                }
            });
        }

        // ---------------- Info buttons ----------------
        // "Visit Online Store": opens the store's official website in the external browser.
        // No link for this store -> the button is hidden (we never open a made-up link).
        if (btnOnlineStore != null) {
            final String storeWebsite = AppUtils.getStoreWebsite(storeName);
            if (storeWebsite == null) {
                btnOnlineStore.setVisibility(View.GONE);
            } else {
                btnOnlineStore.setOnClickListener(v -> AppUtils.openWebsite(this, storeWebsite));
            }
        }

        if (btnLocation != null) {
            btnLocation.setOnClickListener(v -> showLocationDialog());
        }

        if (btnInformation != null) {
            btnInformation.setOnClickListener(v -> showInformationDialog());
        }

        // ---------------- Add comment ----------------
        if (btnAddComment != null) {
            btnAddComment.setOnClickListener(v -> {

                String commentText = etNewComment.getText().toString().trim();
                int rating = (ratingBarNew != null) ? Math.round(ratingBarNew.getRating()) : 5;

                if (storeId == -1) {
                    Toast.makeText(this, Tr.t(this, "This store is not available"), Toast.LENGTH_SHORT).show();
                    return;
                }

                if (commentText.isEmpty()) {
                    Toast.makeText(this, Tr.t(this, "Please write a comment first"), Toast.LENGTH_SHORT).show();
                    return;
                }

                if (rating < 1) {
                    Toast.makeText(this, Tr.t(this, "Please select a star rating"), Toast.LENGTH_SHORT).show();
                    return;
                }

                // Saved with the logged-in user id, so it also appears in "My Feedback".
                dbHelper.addFeedbackWithUser(AppUtils.getCurrentUserId(this), commentText, rating, storeId);

                addCommentCard(Tr.t(this, "You"), rating, commentText, true);
                etNewComment.setText("");
                if (ratingBarNew != null) ratingBarNew.setRating(5);

                InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) imm.hideSoftInputFromWindow(etNewComment.getWindowToken(), 0);

                Toast.makeText(this, Tr.t(this, "Comment added! Thank you"), Toast.LENGTH_SHORT).show();
            });
        }

        // ---------------- Active offer of this store (hidden when there is none) ----------------
        showStoreOffer();

        // ---------------- Load comments (newest first) ----------------
        loadComments();
    }

    private void showStoreOffer() {

        CardView cardOffer = findViewById(R.id.cardStoreOffer);
        if (cardOffer == null) return;

        // Only a currently valid offer (active + inside its dates) is ever returned.
        Offer offer = dbHelper.getActiveOfferForStore(storeId);
        if (offer == null) {
            cardOffer.setVisibility(View.GONE);
            return;
        }

        TextView tvDiscount = findViewById(R.id.tvStoreOfferDiscount);
        TextView tvTitle = findViewById(R.id.tvStoreOfferTitle);
        TextView tvDescription = findViewById(R.id.tvStoreOfferDescription);
        TextView tvValidity = findViewById(R.id.tvStoreOfferValidity);
        TextView tvConditions = findViewById(R.id.tvStoreOfferConditions);

        tvDiscount.setText(offer.discountLabel(this));
        tvTitle.setText(Tr.t(this, offer.title));

        boolean hasDescription = offer.description != null && !offer.description.trim().isEmpty();
        tvDescription.setText(hasDescription ? Tr.t(this, offer.description) : "");
        tvDescription.setVisibility(hasDescription ? View.VISIBLE : View.GONE);

        String ends = offer.endsLabel(this);   // null unless it ends within 14 days
        tvValidity.setText(Tr.f(this, "Valid: %s", offer.validityLabel(this)) + (ends == null ? "" : "  -  " + ends));

        boolean hasConditions = offer.conditions != null && !offer.conditions.trim().isEmpty();
        tvConditions.setText(hasConditions ? Tr.f(this, "Conditions: %s", Tr.t(this, offer.conditions)) : "");
        tvConditions.setVisibility(hasConditions ? View.VISIBLE : View.GONE);

        View btnShare = findViewById(R.id.btnShareOffer);
        if (btnShare != null) {
            btnShare.setOnClickListener(v -> shareOffer(offer));
        }

        cardOffer.setVisibility(View.VISIBLE);
    }

    // Opens the phone's share sheet (WhatsApp, Messages, ...) with a ready message.
    private void shareOffer(Offer offer) {
        String text = "\uD83C\uDF89 " + Tr.f(this, "%s at %s", offer.discountLabel(this), offer.storeName)
                + " - " + Tr.t(this, offer.title) + "\n"
                + "\uD83D\uDCCD " + Tr.t(this, offer.mallName) + "\n"
                + "\uD83D\uDCC5 " + Tr.f(this, "Valid until %s", offer.endDateLabel(this)) + "\n\n"
                + Tr.t(this, "Found on My Mall Mate");

        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(send, Tr.t(this, "Share this offer")));
    }

    private void loadComments() {

        if (commentsContainer == null) return;

        if (storeId != -1) {
            Cursor feedbackCursor = dbHelper.getFeedbackByStore(storeId);

            while (feedbackCursor.moveToNext()) {

                String message = feedbackCursor.getString(feedbackCursor.getColumnIndexOrThrow("message"));
                int rating = feedbackCursor.getInt(feedbackCursor.getColumnIndexOrThrow("rating"));
                String email = feedbackCursor.getString(feedbackCursor.getColumnIndexOrThrow("Email"));

                addCommentCard(displayName(email), rating, message, false);
            }

            feedbackCursor.close();
        }

        // Sample comments (kept from the original design) shown after the real ones
        addCommentCard(Tr.t(this, "Sara"), 5.0f, Tr.t(this, "I got everything I wanted!"), false);
        addCommentCard(Tr.t(this, "Hiba"), 5.0f, Tr.t(this, "I loved everything!"), false);
    }

    // "sara@mail.com" -> "sara"
    private String displayName(String email) {
        if (email == null || email.isEmpty()) return Tr.t(this, "Guest");
        int at = email.indexOf('@');
        return (at > 0) ? email.substring(0, at) : email;
    }

    private int mallImage(String mall, int fallback) {
        if ("Al Noor Mall".equals(mall)) return R.drawable.noormall;
        if ("Al Rashid Mall".equals(mall)) return R.drawable.rashidmall;
        if ("Al Aliya Mall".equals(mall)) return R.drawable.aliyamall;
        if ("Manar Mall".equals(mall)) return R.drawable.manarmall;
        return fallback;
    }

    private void updateFavoriteIconState(ImageView btnFavorite, int storeId) {
        setFavoriteLook(btnFavorite, dbHelper.isFavorite(storeId), false);
    }

    // Heart button: blue outline when the store is not a favorite, red filled heart when it is.
    private void setFavoriteLook(ImageView button, boolean favorite, boolean animate) {
        button.setImageResource(favorite ? R.drawable.ic_favorite_filled : R.drawable.ic_favorite_outline);
        button.setImageTintList(android.content.res.ColorStateList.valueOf(favorite ? 0xFFE53935 : 0xFF2F81EF));
        button.setBackgroundResource(favorite ? R.drawable.bg_fav_circle_on : R.drawable.bg_fav_circle_off);
        button.setAlpha(1.0f);

        if (animate) {   // small "pop"
            button.animate().scaleX(1.25f).scaleY(1.25f).setDuration(120)
                    .withEndAction(() -> button.animate().scaleX(1f).scaleY(1f).setDuration(120).start())
                    .start();
        }
    }

    // ------------------------------------------------------------------
    // Dialogs (content depends on the store category)
    // ------------------------------------------------------------------

    private boolean isFoodCategory() {
        String c = storeCategory.toLowerCase();
        return c.contains("food") || c.contains("pizza") || c.contains("coffee")
                || c.contains("bakery") || c.contains("dessert") || c.contains("chicken")
                || c.contains("sandwich") || c.contains("donut");
    }

    private void showLocationDialog() {

        // Stable "sample" position per store, so it does not change every time the dialog opens.
        int hash = Math.abs(storeName.hashCode());
        String[] floors = {Tr.t(this, "Ground Floor"), Tr.t(this, "First Floor"), Tr.t(this, "Second Floor")};
        String floor = floors[hash % floors.length];
        int gate = (hash / 3) % 4 + 1;

        new AlertDialog.Builder(this)
                .setTitle(Tr.f(this, "Location - %s", storeName))
                .setMessage(Tr.f(this, "Where to find %s:", storeName) + "\n\n"
                        + (mallName.isEmpty() ? "" : Tr.t(this, "Mall") + ": " + Tr.t(this, mallName) + "\n")
                        + Tr.t(this, "Floor") + ": " + floor + "\n"
                        + Tr.f(this, "Near Gate %s", gate) + "\n"
                        + Tr.t(this, isFoodCategory() ? "Follow the signs to the Food Court" : "Follow the signs to the main corridor"))
                .setPositiveButton(Tr.t(this, "OK"), null)
                .show();
    }

    private void showInformationDialog() {
        // Real official link when we have one (same list as the "Visit Online Store" button).
        String website = AppUtils.getStoreWebsite(storeName);

        new AlertDialog.Builder(this)
                .setTitle(Tr.f(this, "Information & Hours - %s", storeName))
                .setMessage(Tr.f(this, "Store Details for %s:", storeName) + "\n\n"
                        + Tr.t(this, "Category") + ": " + Tr.t(this, storeCategory) + "\n"
                        + (mallName.isEmpty() ? "" : Tr.t(this, "Mall") + ": " + Tr.t(this, mallName) + "\n")
                        + "\n" + Tr.t(this, "Typical Mall Hours") + ":\n"
                        + Tr.t(this, "Saturday - Thursday: 10:00 AM - 11:00 PM") + "\n"
                        + Tr.t(this, "Friday: 1:30 PM - 11:30 PM")
                        + (website == null ? "" : "\n\n" + Tr.t(this, "Website") + ": " + website))
                .setPositiveButton(Tr.t(this, "OK"), null)
                .show();
    }

    // ------------------------------------------------------------------
    // Comment cards
    // ------------------------------------------------------------------

    private void addCommentCard(String userName, float rating, String comment, boolean addAtTop) {
        if (commentsContainer == null) return;

        CardView cardView = new CardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(0, 0, 0, 16);
        cardView.setLayoutParams(cardParams);
        cardView.setRadius(16f);
        cardView.setCardElevation(3f);
        cardView.setCardBackgroundColor(0xFFF3F6FA);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(20, 16, 20, 16);

        // Header: user icon + name + stars
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(android.view.Gravity.CENTER_VERTICAL);

        TextView tvAvatar = new TextView(this);
        tvAvatar.setText("👤 ");
        tvAvatar.setTextSize(18);

        TextView tvUser = new TextView(this);
        tvUser.setText(userName);
        tvUser.setTextSize(15);
        tvUser.setTypeface(null, android.graphics.Typeface.BOLD);
        tvUser.setTextColor(0xFF1A214D);
        tvUser.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvStars = new TextView(this);
        StringBuilder stars = new StringBuilder();
        for (int i = 0; i < Math.round(rating); i++) stars.append("⭐");
        tvStars.setText(stars.toString());
        tvStars.setTextSize(12);

        header.addView(tvAvatar);
        header.addView(tvUser);
        header.addView(tvStars);

        // Comment box
        CardView commentBox = new CardView(this);
        LinearLayout.LayoutParams boxParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        boxParams.setMargins(0, 12, 0, 0);
        commentBox.setLayoutParams(boxParams);
        commentBox.setRadius(12f);
        commentBox.setCardElevation(0f);
        commentBox.setCardBackgroundColor(0xFFFFFFFF);

        TextView tvComment = new TextView(this);
        tvComment.setText(comment);
        tvComment.setTextSize(14);
        tvComment.setPadding(16, 12, 16, 12);
        tvComment.setTextColor(0xFF333333);
        commentBox.addView(tvComment);

        container.addView(header);
        container.addView(commentBox);
        cardView.addView(container);

        if (addAtTop) {
            commentsContainer.addView(cardView, 0);
        } else {
            commentsContainer.addView(cardView);
        }
    }
}