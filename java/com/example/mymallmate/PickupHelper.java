package com.example.mymallmate;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * "Pick me up": gets the phone's current location and opens the share sheet with a Google Maps
 * link, so the driver can open it in Maps and drive to exactly the same gate / spot.
 *
 * No API key and no extra library: it uses the phone's own location service, and the
 * receiver opens the link in whatever maps app he has. The user is asked for the location
 * permission only when he taps the button, and the location is never stored.
 */
public final class PickupHelper {

    private static final long FIX_TIMEOUT_MS = 12000;

    // The optional gate text the user typed (kept while the permission dialog is open).
    private static String pendingNote = "";

    private PickupHelper() {
    }

    // ------------------------------------------------------------------
    // Step 1: small dialog (optional gate name), then permission, then location
    // ------------------------------------------------------------------

    public static void start(Activity activity, ActivityResultLauncher<String[]> permissionLauncher) {
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_pickup_form, null);
        EditText etNote = view.findViewById(R.id.etPickupNote);

        new AlertDialog.Builder(activity)
                .setTitle(Tr.t(activity, "Pick me up"))
                .setView(view)
                .setPositiveButton(Tr.t(activity, "Share my location"), (d, w) -> {
                    pendingNote = etNote.getText().toString().trim();
                    if (hasPermission(activity)) {
                        fetchAndShare(activity);
                    } else {
                        permissionLauncher.launch(new String[]{
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION});
                    }
                })
                .setNegativeButton(Tr.t(activity, "Cancel"), null)
                .show();
    }

    /** Called by the homepage with the result of the permission dialog. */
    public static void onPermissionResult(Activity activity, Map<String, Boolean> result) {
        boolean granted = false;
        for (Boolean value : result.values()) {
            if (Boolean.TRUE.equals(value)) granted = true;
        }

        if (granted) {
            fetchAndShare(activity);
        } else {
            Toast.makeText(activity, Tr.t(activity, "Location permission is needed to share your location"),
                    Toast.LENGTH_LONG).show();
        }
    }

    private static boolean hasPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    // ------------------------------------------------------------------
    // Step 2: get a fresh location (GPS and/or network), fall back to the last known one
    // ------------------------------------------------------------------

    @SuppressLint("MissingPermission")   // the permission is checked before this is called
    private static void fetchAndShare(Activity activity) {
        LocationManager manager = (LocationManager) activity.getSystemService(Context.LOCATION_SERVICE);
        if (manager == null) {
            Toast.makeText(activity, Tr.t(activity, "Location is not available on this phone"), Toast.LENGTH_LONG).show();
            return;
        }

        List<String> providers = new ArrayList<>();
        try {
            if (manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                providers.add(LocationManager.GPS_PROVIDER);
            }
            if (manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                providers.add(LocationManager.NETWORK_PROVIDER);
            }
        } catch (SecurityException ignored) {
            // handled below: no provider -> message
        }

        if (providers.isEmpty()) {
            Toast.makeText(activity, Tr.t(activity, "Please turn on Location (GPS) on your phone and try again"),
                    Toast.LENGTH_LONG).show();
            return;
        }

        // Most recent known location = backup if a fresh one does not arrive in time.
        Location newest = null;
        for (String provider : providers) {
            try {
                Location last = manager.getLastKnownLocation(provider);
                if (last != null && (newest == null || last.getTime() > newest.getTime())) {
                    newest = last;
                }
            } catch (SecurityException ignored) {
                // no permission -> no backup location
            }
        }
        final Location lastKnown = newest;

        Toast.makeText(activity, Tr.t(activity, "Getting your location..."), Toast.LENGTH_SHORT).show();

        final boolean[] finished = {false};
        final Handler handler = new Handler(Looper.getMainLooper());

        final LocationListener listener = new LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                if (finished[0]) return;
                finished[0] = true;
                handler.removeCallbacksAndMessages(null);
                stop(manager, this);
                shareLocation(activity, location, false);
            }

            // Kept (empty) for phones with Android 10 or older, where these are not optional.
            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
            }

            @Override
            public void onProviderEnabled(String provider) {
            }

            @Override
            public void onProviderDisabled(String provider) {
            }
        };

        try {
            for (String provider : providers) {
                manager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper());
            }
        } catch (SecurityException e) {
            Toast.makeText(activity, Tr.t(activity, "Location permission is needed to share your location"),
                    Toast.LENGTH_LONG).show();
            return;
        }

        // No fresh fix after a few seconds -> use the last known one, or explain.
        handler.postDelayed(() -> {
            if (finished[0]) return;
            finished[0] = true;
            stop(manager, listener);

            if (lastKnown != null) {
                shareLocation(activity, lastKnown, true);
            } else {
                Toast.makeText(activity,
                        Tr.t(activity, "Could not get your location. Move near an open area, make sure GPS is on, then try again."),
                        Toast.LENGTH_LONG).show();
            }
        }, FIX_TIMEOUT_MS);
    }

    private static void stop(LocationManager manager, LocationListener listener) {
        try {
            manager.removeUpdates(listener);
        } catch (SecurityException ignored) {
            // nothing to stop
        }
    }

    // ------------------------------------------------------------------
    // Step 3: the message + Google Maps link
    // ------------------------------------------------------------------

    private static void shareLocation(Activity activity, Location location, boolean fromMemory) {
        if (activity.isFinishing()) return;

        String link = String.format(Locale.US,
                "https://www.google.com/maps/search/?api=1&query=%.6f,%.6f",
                location.getLatitude(), location.getLongitude());

        StringBuilder text = new StringBuilder(Tr.t(activity, "I am waiting for you here.") + "\n");
        if (!pendingNote.isEmpty()) {
            text.append(Tr.t(activity, "Gate / spot")).append(": ").append(pendingNote).append("\n");
        }
        text.append(Tr.t(activity, "Open in Maps")).append(": ").append(link).append("\n");
        if (location.hasAccuracy()) {
            text.append(Tr.f(activity, "(Accuracy: about %d m)", Math.round(location.getAccuracy()))).append("\n");
        }
        if (fromMemory) {
            text.append(Tr.t(activity, "(Last known location - it may be a few minutes old)")).append("\n");
        }
        text.append("\n").append(Tr.t(activity, "Sent from My Mall Mate"));

        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, text.toString());
        activity.startActivity(Intent.createChooser(send, Tr.t(activity, "Send my location")));
    }
}
