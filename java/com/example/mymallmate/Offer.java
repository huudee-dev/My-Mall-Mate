package com.example.mymallmate;

import android.content.Context;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * One row of the Offers table, already joined with its store (name, category, mall).
 * Plain data class - no Android dependencies.
 */
public class Offer {

    public int id;
    public int storeId;
    public String storeName;
    public String category;
    public String mallName;
    public String title;
    public String description;
    public int discountPercentage;
    public String startDate;   // yyyy-MM-dd
    public String endDate;     // yyyy-MM-dd
    public String conditions;

    /** "20% OFF" */
    public String discountLabel(Context context) {
        return Tr.f(context, "%d%% OFF", discountPercentage);
    }

    /** "05 Nov 2026 - 21 Dec 2026" */
    public String validityLabel(Context context) {
        return prettyDate(context, startDate) + " - " + prettyDate(context, endDate);
    }

    /** "07 Feb 2027" - the last valid day. */
    public String endDateLabel(Context context) {
        return prettyDate(context, endDate);
    }

    /** Whole days from today until the offer ends (0 = ends today). 9999 if the date is unreadable. */
    public int daysLeft() {
        try {
            Date end = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).parse(endDate);
            if (end == null) return 9999;

            Calendar today = Calendar.getInstance();
            today.set(Calendar.HOUR_OF_DAY, 0);
            today.set(Calendar.MINUTE, 0);
            today.set(Calendar.SECOND, 0);
            today.set(Calendar.MILLISECOND, 0);

            return (int) Math.round((end.getTime() - today.getTimeInMillis()) / 86400000.0);
        } catch (ParseException | NullPointerException e) {
            return 9999;
        }
    }

    /** "Ends today" / "Ends tomorrow" / "Ends in 5 days", or null when it is not ending soon (> 14 days). */
    public String endsLabel(Context context) {
        int days = daysLeft();
        if (days < 0 || days > 14) return null;
        if (days == 0) return Tr.t(context, "Ends today");
        if (days == 1) return Tr.t(context, "Ends tomorrow");
        if (days == 2) return Tr.t(context, "Ends in 2 days");
        // Arabic uses a different word form for 3-10 and 11+, so there are two texts.
        return Tr.f(context, days <= 10 ? "Ends in %d days" : "Ends in %d days (11+)", days);
    }

    private static String prettyDate(Context context, String iso) {
        if (iso == null) return "";
        try {
            Date date = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).parse(iso);
            if (date == null) return iso;
            return new SimpleDateFormat("dd MMM yyyy", Tr.dateLocale(context)).format(date);
        } catch (ParseException e) {
            return iso;
        }
    }
}