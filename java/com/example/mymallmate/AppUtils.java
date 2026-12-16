package com.example.mymallmate;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.EditText;
import android.widget.SearchView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatDelegate;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Small shared helpers so every screen behaves the same way.
 */
public final class AppUtils {

    public static final String PREFS_SETTINGS = "setting";
    public static final String PREFS_USER = "user_prefs";

    public static final String KEY_DARK_MODE = "dark_mode";
    public static final String KEY_BG_COLOR = "bg_color";
    public static final String KEY_CURRENT_USER = "current_user_id";

    public static final String INSTAGRAM_URL = "https://www.instagram.com/";
    public static final String TWITTER_URL = "https://x.com/";

    private AppUtils() {
    }

    // ------------------------------------------------------------------
    // Theme
    // ------------------------------------------------------------------

    /** Call BEFORE super.onCreate(): applies the saved dark-mode preference. */
    public static void applyNightMode(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE);
        boolean isDark = prefs.getBoolean(KEY_DARK_MODE, false);
        AppCompatDelegate.setDefaultNightMode(
                isDark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO
        );
    }

    /** Call AFTER setContentView(): applies the background colour chosen in Settings (if any). */
    public static void applyBackground(Activity activity) {
        View root = activity.findViewById(R.id.main);
        if (root == null) return;
        SharedPreferences prefs = activity.getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE);
        int color = prefs.getInt(KEY_BG_COLOR, Color.TRANSPARENT);
        if (color != Color.TRANSPARENT) {
            root.setBackgroundColor(color);
        }
    }

    /**
     * Marks one button of the bottom navigation as "current page" (blue bar on top).
     * Call AFTER setContentView(). Pass R.id.navHome, R.id.navFavorites or R.id.navSettings.
     */
    public static void highlightNav(Activity activity, int selectedButtonId) {
        View button = activity.findViewById(selectedButtonId);
        if (button != null) {
            button.setBackgroundResource(R.drawable.bg_nav_selected);
            if (button instanceof android.widget.ImageView) {
                ((android.widget.ImageView) button).setImageTintList(
                        android.content.res.ColorStateList.valueOf(0xFF2F81EF));
            }
        }
    }

    /** Widest the app content gets (dp). Phones are narrower, so only tablets / landscape are affected. */
    private static final int MAX_CONTENT_WIDTH_DP = 600;

    /**
     * On wide screens (tablets, landscape) the screen is shown as a centred column of at most
     * 600 dp, so cards, buttons and pictures keep the same proportions as on a phone instead of
     * stretching across the whole tablet. On phones nothing changes.
     * It is called automatically for every screen by MyMallMateApp.
     */
    public static void limitContentWidth(Activity activity) {
        int screenDp = activity.getResources().getConfiguration().screenWidthDp;
        if (screenDp <= MAX_CONTENT_WIDTH_DP + 40) return;   // phone: leave as it is

        ViewGroup content = activity.findViewById(android.R.id.content);
        if (content == null || content.getChildCount() == 0) return;

        View root = content.getChildAt(0);
        if (!(root.getLayoutParams() instanceof FrameLayout.LayoutParams)) return;

        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) root.getLayoutParams();
        int widthPx = Math.round(MAX_CONTENT_WIDTH_DP * activity.getResources().getDisplayMetrics().density);
        if (params.width != widthPx || params.gravity != Gravity.CENTER_HORIZONTAL) {
            params.width = widthPx;
            params.gravity = Gravity.CENTER_HORIZONTAL;
            root.setLayoutParams(params);
        }

        // The empty sides get the same colour as the chosen background.
        SharedPreferences prefs = activity.getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE);
        int color = prefs.getInt(KEY_BG_COLOR, Color.TRANSPARENT);
        if (color != Color.TRANSPARENT) content.setBackgroundColor(color);
    }

    // ------------------------------------------------------------------
    // Session
    // ------------------------------------------------------------------

    public static int getCurrentUserId(Context context) {
        return context.getSharedPreferences(PREFS_USER, Context.MODE_PRIVATE)
                .getInt(KEY_CURRENT_USER, -1);
    }

    public static void setCurrentUserId(Context context, int userId) {
        context.getSharedPreferences(PREFS_USER, Context.MODE_PRIVATE)
                .edit().putInt(KEY_CURRENT_USER, userId).apply();
    }

    public static void clearSession(Context context) {
        context.getSharedPreferences(PREFS_USER, Context.MODE_PRIVATE)
                .edit().remove(KEY_CURRENT_USER).apply();
    }

    // ------------------------------------------------------------------
    // Links
    // ------------------------------------------------------------------

    /** Opens a web link without crashing when no browser is installed. */
    public static void openUrl(Context context, String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            context.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, Tr.t(context, "No app found to open this link"), Toast.LENGTH_SHORT).show();
        }
    }

    // ------------------------------------------------------------------
    // Official store websites ("Visit Online Store" button)
    // Key = Store_Name exactly as stored in the Stores table (compared ignoring case).
    // A store that is NOT in this list simply has no link -> the button is hidden.
    // To add a store later: add one line in the static block below.
    // ------------------------------------------------------------------

    private static final Map<String, String> STORE_WEBSITES = new HashMap<>();

    static {
        // Al Noor Mall
        addWebsite("Zara", "https://www.zara.com/sa/en/");
        addWebsite("H&M", "https://sa.hm.com/en/");
        addWebsite("Adidas", "https://www.adidas.com.sa/");
        addWebsite("Apple Store", "https://www.apple.com/sa/");
        addWebsite("Sephora", "https://www.sephora.me/sa-en/");
        addWebsite("McDonald's", "https://www.mcdonalds.com/sa/en-sa.html");
        addWebsite("Pizza Hut", "https://www.pizzahut.com.sa/");
        addWebsite("Starbucks", "https://www.starbucks.com.sa/");
        addWebsite("Cinnabon", "https://www.cinnabon.com/");

        // Al Rashid Mall
        addWebsite("Pull & Bear", "https://www.pullandbear.com/sa/en/");
        addWebsite("Nike Store", "https://www.nike.com/sa/");
        addWebsite("Burger King", "https://www.burgerking.com.sa/");
        // "Dunkin' Donuts": intentionally NOT listed - no verified official link yet.

        // Al Aliya Mall
        addWebsite("Centrepoint", "https://www.centrepointstores.com/sa/en");
        addWebsite("Red Tag", "https://www.redtagfashion.com/");
        addWebsite("KFC", "https://www.kfc.com.sa/");
        addWebsite("Hardee's", "https://www.hardees.com.sa/");

        // Manar Mall
        addWebsite("Jarir Bookstore", "https://www.jarir.com/");
        addWebsite("LC Waikiki", "https://www.lcw.com/");
        addWebsite("Subway", "https://www.subway.com/en-sa");
    }

    private static void addWebsite(String storeName, String url) {
        STORE_WEBSITES.put(storeName.toLowerCase(Locale.ROOT), url);
    }

    /** Official website of the store, or null when we do not have one (never a made-up link). */
    public static String getStoreWebsite(String storeName) {
        if (storeName == null) return null;
        String url = STORE_WEBSITES.get(storeName.trim().toLowerCase(Locale.ROOT));
        return isValidWebUrl(url) ? url : null;
    }

    /** Only http/https links that have a real host (e.g. "www.zara.com") are accepted. */
    public static boolean isValidWebUrl(String url) {
        if (url == null) return false;
        String trimmed = url.trim();
        if (trimmed.isEmpty() || trimmed.contains(" ")) return false;

        Uri uri = Uri.parse(trimmed);
        String scheme = uri.getScheme();
        String host = uri.getHost();

        boolean goodScheme = "https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme);
        return goodScheme && host != null && host.contains(".");
    }

    /**
     * Opens the website in the external browser.
     * Validates the link first and never crashes when no browser is installed.
     */
    public static void openWebsite(Context context, String url) {
        if (!isValidWebUrl(url)) {
            Toast.makeText(context, Tr.t(context, "The website of this store is not available"),
                    Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url.trim()));
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            context.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, Tr.t(context, "No browser found to open this website"),
                    Toast.LENGTH_SHORT).show();
        }
    }

    // ------------------------------------------------------------------
    // Store / mall images (shared by the offer cards)
    // Same drawables and same rules that StoreDetailsActivity already uses.
    // ------------------------------------------------------------------

    /** Small store logo (same mapping as MallDetailsActivity.getStoreImage). */
    public static int getStoreLogoRes(String storeName) {
        if (storeName == null) return R.drawable.logo;
        switch (storeName) {
            case "Zara":        return R.drawable.zara;
            case "H&M":         return R.drawable.handm;
            case "Adidas":      return R.drawable.adidas;
            case "Apple Store": return R.drawable.apple;
            case "Sephora":     return R.drawable.sephora;
            case "McDonald's":  return R.drawable.mcdonalds;
            case "Pizza Hut":   return R.drawable.pizzahut;
            case "Starbucks":   return R.drawable.starbucks;
            case "Cinnabon":        return R.drawable.cinnabon;
            case "Pull & Bear":     return R.drawable.pullandbearlogo;
            case "Nike Store":
            case "Nike":            return R.drawable.nikelogo;
            case "Burger King":     return R.drawable.burgerkinglogo;
            case "Dunkin' Donuts":
            case "Dunkin":          return R.drawable.dunkinlogo;
            case "Centrepoint":
            case "Centerpoint":     return R.drawable.centrepointlogo;
            case "Red Tag":         return R.drawable.redtaglogo;
            case "KFC":             return R.drawable.kfclogo;
            case "Hardee's":        return R.drawable.hardeeslogo;
            case "Jarir Bookstore":
            case "Jarir":           return R.drawable.jarir;
            case "LC Waikiki":      return R.drawable.lcwaikikilogo;
            case "Subway":          return R.drawable.subway;
            default:            return R.drawable.logo;
        }
    }

    /** Mall photo, or the app logo when the mall is unknown. */
    public static int getMallImageRes(String mallName) {
        if ("Al Noor Mall".equals(mallName)) return R.drawable.noormall;
        if ("Al Rashid Mall".equals(mallName)) return R.drawable.rashidmall;
        if ("Al Aliya Mall".equals(mallName)) return R.drawable.aliyamall;
        if ("Manar Mall".equals(mallName)) return R.drawable.manarmall;
        return R.drawable.logo;
    }

    /**
     * Wide picture for an offer card: the store's own banner when it has one,
     * otherwise the photo of the mall it belongs to (same fallback as StoreDetailsActivity).
     */
    public static int getStoreBannerRes(String storeName, String mallName) {
        String n = (storeName == null) ? "" : storeName.toLowerCase();
        if (n.contains("sephora")) return R.drawable.sephoraim;
        if (n.contains("h&m")) return R.drawable.handmim;
        if (n.contains("adidas")) return R.drawable.adidasim;
        if (n.contains("zara")) return R.drawable.zaraim;
        if (n.contains("apple")) return R.drawable.appleim;
        if (n.contains("mcdonald")) return R.drawable.mcdonaldsimm;
        if (n.contains("pizza")) return R.drawable.pizzahutim;
        if (n.contains("starbucks")) return R.drawable.starbucksim;
        if (n.contains("cinnabon")) return R.drawable.cinnabonim;
        if (n.contains("pull")) return R.drawable.pullandbear;
        if (n.contains("nike")) return R.drawable.nike;
        if (n.contains("burger")) return R.drawable.burgerking;
        if (n.contains("dunkin")) return R.drawable.dunkin;
        if (n.contains("centrepoint") || n.contains("centerpoint")) return R.drawable.centerpoint;
        if (n.contains("red tag") || n.contains("redtag")) return R.drawable.redtag;
        if (n.contains("kfc")) return R.drawable.kfc;
        if (n.contains("hardee")) return R.drawable.hardees;
        if (n.contains("jarir")) return R.drawable.jarir;
        if (n.contains("waikiki") || n.contains("lcwaikiki")) return R.drawable.lcwaikiki;
        if (n.contains("subway")) return R.drawable.subway;
        return getMallImageRes(mallName);
    }

    // ------------------------------------------------------------------
    // Search
    // ------------------------------------------------------------------

    /**
     * The search bars have a white background; make sure the typed text and hint stay readable
     * in dark mode as well.
     */
    public static void styleSearchView(SearchView searchView) {
        if (searchView == null) return;
        int id = searchView.getContext().getResources()
                .getIdentifier("android:id/search_src_text", null, null);
        View textView = searchView.findViewById(id);
        if (textView instanceof EditText) {
            ((EditText) textView).setTextColor(0xFF1A214D);
            ((EditText) textView).setHintTextColor(0xFF78909C);
        }
    }
}