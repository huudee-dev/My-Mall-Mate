package com.example.mymallmate;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import androidx.core.os.ConfigurationCompat;

import java.util.Locale;

/**
 * Small translation helper.
 *
 * Tr.t(context, "Some English text") returns the text from the string resources of the current
 * app language (values/strings.xml = English, values-ar/strings.xml = Arabic). If a text has no
 * resource, the English text itself is returned, so nothing ever crashes or goes blank.
 * The resource name is made from the English text, exactly like the tool that generated the files.
 */
public final class Tr {

    private Tr() {
    }

    /** Resource name of an English text, e.g. "Buy a gift" -> t_buy_a_gift_6f2a1c3. */
    public static String key(String text) {
        StringBuilder slug = new StringBuilder();
        boolean lastUnderscore = true;
        for (int i = 0; i < text.length() && slug.length() < 40; i++) {
            char ch = text.charAt(i);
            if (ch >= 'A' && ch <= 'Z') ch = (char) (ch + 32);
            if ((ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9')) {
                slug.append(ch);
                lastUnderscore = false;
            } else if (!lastUnderscore) {
                slug.append('_');
                lastUnderscore = true;
            }
        }
        while (slug.length() > 0 && slug.charAt(slug.length() - 1) == '_') {
            slug.setLength(slug.length() - 1);
        }
        return "t_" + slug + "_" + Integer.toHexString(text.hashCode());
    }

    /** Translated text (or the same text when there is no translation). */
    public static String t(Context context, String text) {
        if (context == null || text == null || text.isEmpty()) return text;
        int id = context.getResources().getIdentifier(key(text), "string", context.getPackageName());
        return id != 0 ? context.getString(id) : text;
    }

    /** Translated text with values, e.g. Tr.f(c, "Your plan for %s", mall). Digits stay 0-9. */
    public static String f(Context context, String format, Object... args) {
        return String.format(Locale.US, t(context, format), args);
    }

    public static boolean isArabic(Context context) {
        Locale locale = ConfigurationCompat.getLocales(context.getResources().getConfiguration()).get(0);
        return locale != null && "ar".equals(locale.getLanguage());
    }

    /** Locale for dates and times: Arabic month names but normal 0-9 digits and the Gregorian calendar. */
    public static Locale dateLocale(Context context) {
        return isArabic(context) ? Locale.forLanguageTag("ar-u-nu-latn") : Locale.ENGLISH;
    }

    /**
     * A context that uses the language the user chose in Settings. Needed for things that are not
     * screens (like the reminder notification), which do not follow the in-app language by themselves.
     */
    public static Context localized(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("setting", Context.MODE_PRIVATE);
        String lang = prefs.getString("language", "");
        if (lang.isEmpty()) return context;

        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(new Locale(lang));
        return context.createConfigurationContext(config);
    }
}
