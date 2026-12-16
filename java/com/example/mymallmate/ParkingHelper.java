package com.example.mymallmate;

import android.app.Activity;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * "Where's my car?" - the user saves where he parked (mall, floor, zone/pillar, and optionally
 * a photo) and sees it again later. The app does NOT detect the car by itself: the user
 * enters the details and the photo, and the app remembers them.
 *
 * Everything is stored on the phone (SharedPreferences + a private folder for the photo,
 * one spot per logged-in user), so there is no database change and no internet is needed.
 * It is shown as dialogs, so no new Activity is involved.
 */
public final class ParkingHelper {

    /** Lets the homepage start the camera (it owns the ActivityResult launcher). */
    public interface PhotoLauncher {
        void launch(Uri output);
    }

    private static final String PREFS = "mymallmate_parking";

    private static final List<String> MALLS =
            Arrays.asList("Al Noor Mall", "Al Rashid Mall", "Al Aliya Mall", "Manar Mall");
    private static final List<String> FLOORS =
            Arrays.asList("B3", "B2", "B1", "Ground", "Level 1", "Level 2", "Level 3");

    private ParkingHelper() {
    }

    // ------------------------------------------------------------------
    // Storage (one parking spot per logged-in user)
    // ------------------------------------------------------------------

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String key(Context context, String name) {
        return "u" + AppUtils.getCurrentUserId(context) + "_" + name;
    }

    public static boolean hasSpot(Context context) {
        return prefs(context).getLong(key(context, "time"), 0L) > 0;
    }

    private static String get(Context context, String name) {
        return prefs(context).getString(key(context, name), "");
    }

    private static void save(Context context, String mall, String floor, String zone) {
        prefs(context).edit()
                .putString(key(context, "mall"), mall)
                .putString(key(context, "floor"), floor)
                .putString(key(context, "zone"), zone)
                .putLong(key(context, "time"), System.currentTimeMillis())
                .apply();
    }

    private static void clear(Context context) {
        deleteFile(get(context, "photo"));
        deleteFile(get(context, "pending_photo"));
        prefs(context).edit()
                .remove(key(context, "mall"))
                .remove(key(context, "floor"))
                .remove(key(context, "zone"))
                .remove(key(context, "time"))
                .remove(key(context, "photo"))
                .remove(key(context, "pending_photo"))
                .apply();
    }

    private static void deleteFile(String path) {
        if (path != null && !path.isEmpty()) {
            //noinspection ResultOfMethodCallIgnored
            new File(path).delete();
        }
    }

    // ------------------------------------------------------------------
    // Text helpers
    // ------------------------------------------------------------------

    /** One line for the homepage card, e.g. "Al Noor Mall - B2 - C-14 (2h 10m ago)". */
    public static String summary(Context context) {
        String zone = get(context, "zone");
        return Tr.t(context, get(context, "mall")) + " - " + Tr.t(context, get(context, "floor"))
                + (zone.isEmpty() ? "" : " - " + zone)
                + " (" + timeAgo(context, prefs(context).getLong(key(context, "time"), 0L)) + ")";
    }

    private static String timeAgo(Context context, long savedAt) {
        long minutes = Math.max(0, (System.currentTimeMillis() - savedAt) / 60000);
        if (minutes < 1) return Tr.t(context, "just now");
        if (minutes < 60) return Tr.f(context, "%d min ago", minutes);
        long hours = minutes / 60;
        if (hours < 24) return Tr.f(context, "%dh %dm ago", hours, minutes % 60);
        long days = hours / 24;
        if (days == 1) return Tr.t(context, "1 day ago");
        if (days == 2) return Tr.t(context, "2 days ago");
        // Arabic needs a different word form for 3-10 and 11+
        return Tr.f(context, days <= 10 ? "%d days ago" : "%d days ago (11+)", days);
    }

    private static String timeOfDay(Context context, long millis) {
        return new SimpleDateFormat("h:mm a", Tr.dateLocale(context)).format(new Date(millis));
    }

    private static String details(Context context) {
        String zone = get(context, "zone");
        long savedAt = prefs(context).getLong(key(context, "time"), 0L);
        return Tr.t(context, "Mall") + ": " + Tr.t(context, get(context, "mall")) + "\n"
                + Tr.t(context, "Floor") + ": " + Tr.t(context, get(context, "floor")) + "\n"
                + Tr.t(context, "Zone / pillar") + ": " + (zone.isEmpty() ? "-" : zone) + "\n\n"
                + Tr.f(context, "Parked %s (saved at %s)", timeAgo(context, savedAt), timeOfDay(context, savedAt));
    }

    /** Names shown in the spinners (the saved values stay in English). */
    private static List<String> labels(Context context, List<String> values) {
        List<String> shown = new ArrayList<>();
        for (String value : values) shown.add(Tr.t(context, value));
        return shown;
    }

    // ------------------------------------------------------------------
    // Dialogs
    // ------------------------------------------------------------------

    /** Opens the right dialog: the saved spot if there is one, otherwise the save form. */
    public static void showDialog(Activity activity, Runnable onChanged, PhotoLauncher launcher) {
        if (hasSpot(activity)) {
            showSavedDialog(activity, onChanged, launcher);
        } else {
            showFormDialog(activity, onChanged, launcher, false);
        }
    }

    private static void showSavedDialog(Activity activity, Runnable onChanged, PhotoLauncher launcher) {
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_parking_saved, null);
        TextView tvDetails = view.findViewById(R.id.tvParkingDetails);
        ImageView img = view.findViewById(R.id.imgParkingPhoto);
        TextView btnPhoto = view.findViewById(R.id.btnParkingPhoto);

        tvDetails.setText(details(activity));

        Bitmap photo = loadPhoto(get(activity, "photo"));
        if (photo != null) {
            img.setImageBitmap(photo);
            img.setVisibility(View.VISIBLE);
            btnPhoto.setText(Tr.t(activity, "Retake photo"));
        } else {
            img.setVisibility(View.GONE);
            btnPhoto.setText(Tr.t(activity, "Add a photo of the spot"));
        }

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(Tr.t(activity, "Your car is here"))
                .setView(view)
                .setPositiveButton(Tr.t(activity, "Share"), (d, w) -> shareSpot(activity))
                .setNeutralButton(Tr.t(activity, "Update"), (d, w) -> showFormDialog(activity, onChanged, launcher, true))
                .setNegativeButton(Tr.t(activity, "I found it"), (d, w) -> {
                    clear(activity);
                    Toast.makeText(activity, Tr.t(activity, "Parking spot cleared"), Toast.LENGTH_SHORT).show();
                    if (onChanged != null) onChanged.run();
                })
                .create();

        btnPhoto.setOnClickListener(v -> {
            dialog.dismiss();
            startPhoto(activity, launcher);
        });

        dialog.show();
    }

    private static void showFormDialog(Activity activity, Runnable onChanged,
                                       PhotoLauncher launcher, boolean update) {
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_parking_form, null);
        Spinner spMall = view.findViewById(R.id.spinnerParkingMall);
        Spinner spFloor = view.findViewById(R.id.spinnerParkingFloor);
        EditText etZone = view.findViewById(R.id.etParkingZone);

        spMall.setAdapter(new ArrayAdapter<>(activity,
                android.R.layout.simple_spinner_dropdown_item, labels(activity, MALLS)));
        spFloor.setAdapter(new ArrayAdapter<>(activity,
                android.R.layout.simple_spinner_dropdown_item, labels(activity, FLOORS)));

        if (update) {   // start from the values that are already saved
            int m = MALLS.indexOf(get(activity, "mall"));
            int f = FLOORS.indexOf(get(activity, "floor"));
            if (m >= 0) spMall.setSelection(m);
            if (f >= 0) spFloor.setSelection(f);
            etZone.setText(get(activity, "zone"));
        }

        new AlertDialog.Builder(activity)
                .setTitle(Tr.t(activity, update ? "Update parking spot" : "Save my parking spot"))
                .setView(view)
                .setPositiveButton(Tr.t(activity, "Save"), (d, w) -> {
                    save(activity,
                            MALLS.get(spMall.getSelectedItemPosition()),
                            FLOORS.get(spFloor.getSelectedItemPosition()),
                            etZone.getText().toString().trim());
                    Toast.makeText(activity, Tr.t(activity, "Parking spot saved"), Toast.LENGTH_SHORT).show();
                    if (onChanged != null) onChanged.run();
                    // Offer the photo right away - it is the most useful part when you come back.
                    showSavedDialog(activity, onChanged, launcher);
                })
                .setNegativeButton(Tr.t(activity, "Cancel"), null)
                .show();
    }

    // ------------------------------------------------------------------
    // Photo of the spot (taken by the phone's camera app, kept in private app storage)
    // ------------------------------------------------------------------

    private static String authority(Context context) {
        return context.getPackageName() + ".fileprovider";
    }

    private static void startPhoto(Activity activity, PhotoLauncher launcher) {
        File dir = new File(activity.getFilesDir(), "parking");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        File file = new File(dir, "spot_" + System.currentTimeMillis() + ".jpg");

        // Remember the file in prefs (not in memory) in case the phone closes the app while the camera is open.
        prefs(activity).edit().putString(key(activity, "pending_photo"), file.getAbsolutePath()).apply();

        launcher.launch(FileProvider.getUriForFile(activity, authority(activity), file));
    }

    /** Called by the homepage when the camera app comes back. */
    public static void onPhotoTaken(Activity activity, boolean success, Runnable onChanged,
                                    PhotoLauncher launcher) {
        String pending = get(activity, "pending_photo");
        File photo = pending.isEmpty() ? null : new File(pending);

        if (success && photo != null && photo.exists() && photo.length() > 0 && hasSpot(activity)) {
            deleteFile(get(activity, "photo"));   // replace the old photo
            prefs(activity).edit().putString(key(activity, "photo"), photo.getAbsolutePath()).apply();
            Toast.makeText(activity, Tr.t(activity, "Photo saved"), Toast.LENGTH_SHORT).show();
        } else {
            deleteFile(pending);
        }
        prefs(activity).edit().remove(key(activity, "pending_photo")).apply();

        if (hasSpot(activity)) {
            showSavedDialog(activity, onChanged, launcher);   // show the result
        }
        if (onChanged != null) onChanged.run();
    }

    /** Decodes a smaller copy of the photo (saves memory) and fixes the camera rotation. */
    private static Bitmap loadPhoto(String path) {
        if (path == null || path.isEmpty() || !new File(path).exists()) return null;

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, bounds);

        int sample = 1;
        while (bounds.outWidth / sample > 1200) sample *= 2;

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        Bitmap bitmap = BitmapFactory.decodeFile(path, options);
        if (bitmap == null) return null;

        int rotation = 0;
        try {
            int orientation = new ExifInterface(path).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            if (orientation == ExifInterface.ORIENTATION_ROTATE_90) rotation = 90;
            else if (orientation == ExifInterface.ORIENTATION_ROTATE_180) rotation = 180;
            else if (orientation == ExifInterface.ORIENTATION_ROTATE_270) rotation = 270;
        } catch (IOException ignored) {
            // no rotation info -> show as it is
        }

        if (rotation != 0) {
            Matrix matrix = new Matrix();
            matrix.postRotate(rotation);
            bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        }
        return bitmap;
    }

    // ------------------------------------------------------------------
    // Share (WhatsApp, Messages, ... - whatever the phone offers); the photo goes with it
    // ------------------------------------------------------------------

    private static void shareSpot(Activity activity) {
        String zone = get(activity, "zone");
        long savedAt = prefs(activity).getLong(key(activity, "time"), 0L);

        String text = Tr.f(activity, "My car is parked at %s", Tr.t(activity, get(activity, "mall"))) + "\n"
                + Tr.t(activity, "Floor") + ": " + Tr.t(activity, get(activity, "floor")) + "\n"
                + (zone.isEmpty() ? "" : Tr.t(activity, "Zone / pillar") + ": " + zone + "\n")
                + Tr.f(activity, "Since %s", timeOfDay(activity, savedAt)) + "\n\n"
                + Tr.t(activity, "Sent from My Mall Mate");

        String photoPath = get(activity, "photo");
        File photo = photoPath.isEmpty() ? null : new File(photoPath);

        Intent send = new Intent(Intent.ACTION_SEND);
        if (photo != null && photo.exists()) {
            Uri uri = FileProvider.getUriForFile(activity, authority(activity), photo);
            send.setType("image/jpeg");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.putExtra(Intent.EXTRA_TEXT, text);
            send.setClipData(ClipData.newRawUri("", uri));
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } else {
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, text);
        }
        activity.startActivity(Intent.createChooser(send, Tr.t(activity, "Share parking spot")));
    }
}
