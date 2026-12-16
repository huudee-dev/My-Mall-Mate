package com.example.mymallmate;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * SQLite helper for My Mall Mate.
 *
 * Notes:
 *  - The SQLiteOpenHelper owns the connection, so we never call db.close() after each
 *    operation (that caused "connection pool has been closed" crashes when a Cursor was open).
 *  - Database name and existing tables are unchanged. Version 5 adds migrations only.
 *  - Version 6 adds the Offers table (existing data is never touched).
 */
public class DBHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "MyMallMate.db";
    private static final int DB_VERSION = 6;

    private static final String HASH_PREFIX = "sha256$";

    private final Context appContext;

    public DBHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
        this.appContext = context.getApplicationContext();
    }

    // ------------------------------------------------------------------
    // Create / Upgrade
    // ------------------------------------------------------------------

    @Override
    public void onCreate(SQLiteDatabase db) {

        // User table
        db.execSQL("CREATE TABLE User (" +
                "ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "Email TEXT NOT NULL, " +
                "Password TEXT NOT NULL" +
                ");");

        // Stores table
        db.execSQL("CREATE TABLE Stores (" +
                "ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "Store_Name TEXT, " +
                "category TEXT, " +
                "Mall_Name TEXT" +
                ");");

        // Favorites table (one row per user + store)
        db.execSQL("CREATE TABLE FavoritesStore (" +
                "ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "Store_ID INTEGER, " +
                "User_ID INTEGER DEFAULT -1" +
                ");");

        // Feedback table
        db.execSQL("CREATE TABLE Feedback (" +
                "ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "User_ID INTEGER, " +
                "message TEXT, " +
                "rating INTEGER, " +
                "Store_ID INTEGER" +
                ");");

        createOffersTable(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

        if (oldVersion < 4) {
            safeAddColumn(db, "Feedback", "User_ID INTEGER DEFAULT -1");
        }

        if (oldVersion < 5) {
            // Favorites become per-user.
            safeAddColumn(db, "FavoritesStore", "User_ID INTEGER DEFAULT -1");

            // The homepage uses "Al Aliya Mall"; older databases stored "Al Aliat Mall",
            // which made the Al Aliya mall page look empty.
            db.execSQL("UPDATE Stores SET Mall_Name = 'Al Aliya Mall' WHERE Mall_Name = 'Al Aliat Mall'");
        }

        if (oldVersion < 6) {
            // Offers & Discounts. IF NOT EXISTS makes this safe to run more than once.
            createOffersTable(db);
        }
    }

    private void safeAddColumn(SQLiteDatabase db, String table, String columnDef) {
        try {
            db.execSQL("ALTER TABLE " + table + " ADD COLUMN " + columnDef);
        } catch (Exception ignored) {
            // Column already exists - nothing to do.
        }
    }

    // ------------------------------------------------------------------
    // Session helper
    // ------------------------------------------------------------------

    private int currentUserId() {
        SharedPreferences prefs = appContext.getSharedPreferences("user_prefs", Context.MODE_PRIVATE);
        return prefs.getInt("current_user_id", -1);
    }

    // ------------------------------------------------------------------
    // Users
    // ------------------------------------------------------------------

    private static String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(("mymallmate::" + password).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(HASH_PREFIX);
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is always available on Android; fall back to plain text just in case.
            return password;
        }
    }

    public boolean emailExists(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT ID FROM User WHERE LOWER(Email) = LOWER(?)",
                new String[]{email}
        );
        boolean exists = cursor.moveToFirst();
        cursor.close();
        return exists;
    }

    public void addUser(String email, String password) {
        addUserAndGetId(email, password);
    }

    /** Returns the new user id, or -1 if the user could not be created. */
    public int addUserAndGetId(String email, String password) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("Email", email);
        values.put("Password", hashPassword(password));
        long id = db.insert("User", null, values);
        return (int) id;
    }

    /**
     * Returns the user id when the email/password match, otherwise -1.
     * Accounts created by older versions (plain-text password) still work and are upgraded
     * to a hashed password automatically on first successful login.
     */
    public int getUserId(String email, String password) {
        SQLiteDatabase db = this.getWritableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT ID, Password FROM User WHERE LOWER(Email) = LOWER(?)",
                new String[]{email}
        );

        int userId = -1;
        while (cursor.moveToNext()) {
            int id = cursor.getInt(0);
            String stored = cursor.getString(1);
            if (stored == null) continue;

            if (stored.equals(hashPassword(password))) {
                userId = id;
                break;
            }
            if (stored.equals(password)) {
                // legacy plain-text account -> upgrade
                userId = id;
                ContentValues values = new ContentValues();
                values.put("Password", hashPassword(password));
                db.update("User", values, "ID = ?", new String[]{String.valueOf(id)});
                break;
            }
        }
        cursor.close();
        return userId;
    }

    public boolean checkUser(String email, String password) {
        return getUserId(email, password) != -1;
    }

    public String getUserEmail(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT Email FROM User WHERE ID = ?",
                new String[]{String.valueOf(userId)}
        );
        String email = null;
        if (cursor.moveToFirst()) {
            email = cursor.getString(0);
        }
        cursor.close();
        return email;
    }

    // ------------------------------------------------------------------
    // Stores
    // ------------------------------------------------------------------

    public void addStore(String storeName, String category, String mallName) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("Store_Name", storeName);
        values.put("category", category);
        values.put("Mall_Name", mallName);
        db.insert("Stores", null, values);
    }

    public int getStoreId(String storeName) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT ID FROM Stores WHERE Store_Name = ?",
                new String[]{storeName}
        );
        int storeId = -1;
        if (cursor.moveToFirst()) {
            storeId = cursor.getInt(0);
        }
        cursor.close();
        return storeId;
    }

    /** Returns the mall that owns the store, or null if unknown. */
    public String getMallNameByStore(String storeName) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT Mall_Name FROM Stores WHERE Store_Name = ?",
                new String[]{storeName}
        );
        String mall = null;
        if (cursor.moveToFirst()) {
            mall = cursor.getString(0);
        }
        cursor.close();
        return mall;
    }

    /** Returns the stored category of the store, or null if unknown. */
    public String getCategoryByStore(String storeName) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT category FROM Stores WHERE Store_Name = ?",
                new String[]{storeName}
        );
        String category = null;
        if (cursor.moveToFirst()) {
            category = cursor.getString(0);
        }
        cursor.close();
        return category;
    }

    public Cursor getStores() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM Stores", null);
    }

    public Cursor getStoresByMall(String mallName) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM Stores WHERE Mall_Name = ? ORDER BY Store_Name COLLATE NOCASE",
                new String[]{mallName}
        );
    }

    private void addStoreIfMissing(String storeName, String category, String mallName) {
        if (getStoreId(storeName) == -1) {
            addStore(storeName, category, mallName);
        }
    }

    /** Inserts any default store that is not in the database yet (safe to call many times). */
    public void insertDefaultStores() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            // Al Noor mall
            addStoreIfMissing("Zara", "Fashion & Clothing", "Al Noor Mall");
            addStoreIfMissing("H&M", "Fashion & Clothing", "Al Noor Mall");
            addStoreIfMissing("Adidas", "Sportswear", "Al Noor Mall");
            addStoreIfMissing("Apple Store", "Electronics", "Al Noor Mall");
            addStoreIfMissing("Sephora", "Beauty & Perfumes", "Al Noor Mall");

            addStoreIfMissing("McDonald's", "Fast Food", "Al Noor Mall");
            addStoreIfMissing("Pizza Hut", "Pizza", "Al Noor Mall");
            addStoreIfMissing("Starbucks", "Coffee & Cafe", "Al Noor Mall");
            addStoreIfMissing("Cinnabon", "Bakery & Desserts", "Al Noor Mall");

            // Al Rashid mall
            addStoreIfMissing("Pull & Bear", "Casual Fashion", "Al Rashid Mall");
            addStoreIfMissing("Nike Store", "Sportswear", "Al Rashid Mall");
            addStoreIfMissing("Burger King", "Fast Food", "Al Rashid Mall");
            addStoreIfMissing("Dunkin' Donuts", "Coffee & Donuts", "Al Rashid Mall");

            // Al Aliya mall (name matches the homepage card)
            addStoreIfMissing("Centrepoint", "Department Store", "Al Aliya Mall");
            addStoreIfMissing("Red Tag", "Fashion", "Al Aliya Mall");
            addStoreIfMissing("KFC", "Fried Chicken", "Al Aliya Mall");
            addStoreIfMissing("Hardee's", "Fast Food", "Al Aliya Mall");

            // Manar mall
            addStoreIfMissing("Jarir Bookstore", "Books & Tech", "Manar Mall");
            addStoreIfMissing("LC Waikiki", "Family Fashion", "Manar Mall");
            addStoreIfMissing("Subway", "Sandwiches", "Manar Mall");

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ------------------------------------------------------------------
    // Offers & Discounts
    // An offer belongs to a store (Store_ID = Stores.ID); its mall and category always
    // come from that store, so offers can never point to the wrong mall.
    // Dates are stored as text "yyyy-MM-dd", which sorts and compares correctly.
    // ------------------------------------------------------------------

    private void createOffersTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS Offers (" +
                "ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "Store_ID INTEGER NOT NULL, " +
                "Offer_Title TEXT NOT NULL, " +
                "Description TEXT, " +
                "Discount_Percentage INTEGER NOT NULL, " +
                "Start_Date TEXT NOT NULL, " +
                "End_Date TEXT NOT NULL, " +
                "Is_Active INTEGER NOT NULL DEFAULT 1, " +
                "Conditions TEXT" +
                ");");
    }

    /** Date formatted as yyyy-MM-dd, moved by "daysFromToday" days. Locale.ENGLISH = Latin digits. */
    private static String dateString(int daysFromToday) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, daysFromToday);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(cal.getTime());
    }

    private void addOfferIfMissing(SQLiteDatabase db, String storeName, String title,
                                   String description, int discount,
                                   int startOffsetDays, int endOffsetDays,
                                   boolean active, String conditions) {

        int storeId = getStoreId(storeName);
        if (storeId == -1) return;   // store is not in the database -> skip, never guess an id

        // Duplicate check: same store + same title = same offer.
        Cursor cursor = db.rawQuery(
                "SELECT ID FROM Offers WHERE Store_ID = ? AND Offer_Title = ?",
                new String[]{String.valueOf(storeId), title}
        );
        boolean exists = cursor.moveToFirst();
        cursor.close();
        if (exists) return;

        ContentValues values = new ContentValues();
        values.put("Store_ID", storeId);
        values.put("Offer_Title", title);
        values.put("Description", description);
        values.put("Discount_Percentage", discount);
        values.put("Start_Date", dateString(startOffsetDays));
        values.put("End_Date", dateString(endOffsetDays));
        values.put("Is_Active", active ? 1 : 0);
        values.put("Conditions", conditions);
        db.insert("Offers", null, values);
    }

    /**
     * Inserts the sample offers that are not in the database yet (safe to call many times,
     * never creates duplicates). Call it AFTER insertDefaultStores().
     * Sample offers start a few days ago and end after different numbers of days (1 to 60),
     * so the "Ends soon" badge can be seen. Dates are counted from the first run.
     * The last two rows are deliberately NOT visible (expired / switched off) so the
     * "expired offers are hidden" rule can be tested.
     */
    public void insertDefaultOffers() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            final String std = "Valid on selected items only. Cannot be combined with other offers.";

            // Al Noor Mall
            addOfferIfMissing(db, "Zara", "Season Sale",
                    "Enjoy a big discount on selected men's and women's seasonal pieces.",
                    30, -3, 45, true, std);
            addOfferIfMissing(db, "Sephora", "Beauty Week",
                    "Save on makeup, skincare and selected fragrances all week long.",
                    20, -3, 5, true, "Valid on selected brands. One use per customer.");
            addOfferIfMissing(db, "Apple Store", "Student Offer",
                    "Special discount on accessories for students.",
                    10, -3, 60, true, "Valid student ID required. Accessories only.");
            addOfferIfMissing(db, "McDonald's", "Family Meal Deal",
                    "Get a discount on any family meal for four.",
                    25, -3, 2, true, "Dine-in and takeaway only. Not valid on delivery.");
            addOfferIfMissing(db, "Starbucks", "Handcrafted Drinks",
                    "A discount on all handcrafted hot and cold drinks.",
                    15, -3, 30, true, "Valid once per day per customer.");

            // Al Rashid Mall
            addOfferIfMissing(db, "Nike Store", "New Season Kicks",
                    "Discount on the latest sports shoes and training wear.",
                    20, -3, 14, true, std);
            addOfferIfMissing(db, "Burger King", "Whopper Combo",
                    "Save on the Whopper combo meal.",
                    20, -3, 1, true, "Dine-in and takeaway only.");

            // Al Aliya Mall
            addOfferIfMissing(db, "Red Tag", "Mega Clearance",
                    "Huge reductions on end-of-season fashion.",
                    40, -3, 20, true, "While stocks last. No returns on clearance items.");
            addOfferIfMissing(db, "KFC", "Bucket Saver",
                    "Discount on the large chicken bucket meal.",
                    30, -3, 3, true, "Dine-in and takeaway only.");

            // Manar Mall
            addOfferIfMissing(db, "Jarir Bookstore", "Back to School",
                    "Discount on stationery, books and school tech.",
                    15, -3, 40, true, "Valid on selected items only.");
            addOfferIfMissing(db, "LC Waikiki", "Family Fashion Days",
                    "Save on kids' and family clothing.",
                    25, -3, 9, true, std);

            // Test rows - must NEVER be shown to the user.
            addOfferIfMissing(db, "H&M", "Winter Clearance (expired sample)",
                    "This offer ended in the past and must stay hidden.",
                    50, -40, -5, true, std);
            addOfferIfMissing(db, "Adidas", "Weekend Deal (inactive sample)",
                    "This offer is switched off and must stay hidden.",
                    35, -3, 90, false, std);

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private static final String ACTIVE_OFFER_SELECT =
            "SELECT Offers.ID, Offers.Store_ID, Offers.Offer_Title, Offers.Description, " +
                    "Offers.Discount_Percentage, Offers.Start_Date, Offers.End_Date, " +
                    "Offers.Conditions, Stores.Store_Name, Stores.category, Stores.Mall_Name " +
                    "FROM Offers INNER JOIN Stores ON Stores.ID = Offers.Store_ID " +
                    // Active = switched on AND today is inside [Start_Date, End_Date].
                    "WHERE Offers.Is_Active = 1 " +
                    "AND Offers.Start_Date <= ? AND Offers.End_Date >= ? ";

    private static final String ACTIVE_OFFER_ORDER =
            " ORDER BY Offers.Discount_Percentage DESC, Offers.ID ASC";

    private List<Offer> readOffers(Cursor cursor) {
        List<Offer> list = new ArrayList<>();
        while (cursor.moveToNext()) {
            Offer o = new Offer();
            o.id = cursor.getInt(0);
            o.storeId = cursor.getInt(1);
            o.title = cursor.getString(2);
            o.description = cursor.getString(3);
            o.discountPercentage = cursor.getInt(4);
            o.startDate = cursor.getString(5);
            o.endDate = cursor.getString(6);
            o.conditions = cursor.getString(7);
            o.storeName = cursor.getString(8);
            o.category = (cursor.getString(9) == null) ? "" : cursor.getString(9);
            o.mallName = (cursor.getString(10) == null) ? "" : cursor.getString(10);
            list.add(o);
        }
        cursor.close();
        return list;
    }

    /** Every currently valid offer in every mall, biggest discount first. */
    public List<Offer> getActiveOffers() {
        String today = dateString(0);
        SQLiteDatabase db = this.getReadableDatabase();
        return readOffers(db.rawQuery(ACTIVE_OFFER_SELECT + ACTIVE_OFFER_ORDER,
                new String[]{today, today}));
    }

    /** Currently valid offers of ONE mall only (Mall_Name must match the Stores table). */
    public List<Offer> getActiveOffersByMall(String mallName) {
        String today = dateString(0);
        SQLiteDatabase db = this.getReadableDatabase();
        return readOffers(db.rawQuery(
                ACTIVE_OFFER_SELECT + "AND Stores.Mall_Name = ? " + ACTIVE_OFFER_ORDER,
                new String[]{today, today, mallName}));
    }

    /** The best currently valid offer of a store, or null when the store has none. */
    public Offer getActiveOfferForStore(int storeId) {
        if (storeId == -1) return null;
        String today = dateString(0);
        SQLiteDatabase db = this.getReadableDatabase();
        List<Offer> list = readOffers(db.rawQuery(
                ACTIVE_OFFER_SELECT + "AND Offers.Store_ID = ? " + ACTIVE_OFFER_ORDER + " LIMIT 1",
                new String[]{today, today, String.valueOf(storeId)}));
        return list.isEmpty() ? null : list.get(0);
    }

    // ------------------------------------------------------------------
    // Favorites (per logged-in user)
    // ------------------------------------------------------------------

    public void addFavorite(int storeID) {
        if (isFavorite(storeID)) return;
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("Store_ID", storeID);
        values.put("User_ID", currentUserId());
        db.insert("FavoritesStore", null, values);
    }

    public void removeFavorite(int storeID) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete("FavoritesStore", "Store_ID = ? AND User_ID = ?",
                new String[]{String.valueOf(storeID), String.valueOf(currentUserId())});
    }

    public boolean isFavorite(int storeID) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT ID FROM FavoritesStore WHERE Store_ID = ? AND User_ID = ?",
                new String[]{String.valueOf(storeID), String.valueOf(currentUserId())}
        );
        boolean exists = cursor.moveToFirst();
        cursor.close();
        return exists;
    }

    public Cursor getFavoriteStores() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT Stores.* FROM Stores " +
                        "INNER JOIN FavoritesStore " +
                        "ON Stores.ID = FavoritesStore.Store_ID " +
                        "WHERE FavoritesStore.User_ID = ? " +
                        "ORDER BY Stores.Store_Name COLLATE NOCASE",
                new String[]{String.valueOf(currentUserId())}
        );
    }

    // ------------------------------------------------------------------
    // Feedback
    // ------------------------------------------------------------------

    public void addFeedback(String message, int rating, int storeId) {
        addFeedbackWithUser(currentUserId(), message, rating, storeId);
    }

    public void addFeedbackWithUser(int userId, String message, int rating, int storeId) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("User_ID", userId);
        values.put("message", message);
        values.put("rating", rating);
        values.put("Store_ID", storeId);
        db.insert("Feedback", null, values);
    }

    /** Store comments, newest first. Columns: ID, User_ID, message, rating, Store_ID, Email. */
    public Cursor getFeedbackByStore(int storeId) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT Feedback.*, User.Email AS Email FROM Feedback " +
                        "LEFT JOIN User ON User.ID = Feedback.User_ID " +
                        "WHERE Feedback.Store_ID = ? ORDER BY Feedback.ID DESC",
                new String[]{String.valueOf(storeId)}
        );
    }

    /** Feedback written by one user, newest first. Columns: ID, User_ID, message, rating, Store_ID, Store_Name. */
    public Cursor getFeedbackByUserId(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT Feedback.*, Stores.Store_Name AS Store_Name FROM Feedback " +
                        "LEFT JOIN Stores ON Stores.ID = Feedback.Store_ID " +
                        "WHERE Feedback.User_ID = ? ORDER BY Feedback.ID DESC",
                new String[]{String.valueOf(userId)}
        );
    }
}