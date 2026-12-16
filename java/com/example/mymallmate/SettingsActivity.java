package com.example.mymallmate;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SettingsActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "setting";
    private static final String KEY_BG_COLOR = "bg_color";
    private static final String KEY_LANG = "language";

    private TextView tvCity;
    private TextView tvTemp;
    private TextView tvCondition;
    private TextView tvCurrentLanguage;
    private TextView tvCurrentBgColor;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // OpenWeatherMap API Key
    private static final String API_KEY = "9d81503c296184056267b01a9fd1e018";

    private static final String WEATHER_URL =
            "https://api.openweathermap.org/data/2.5/weather"
                    + "?lat=24.47&lon=39.61"
                    + "&appid=" + API_KEY
                    + "&units=metric";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        AppUtils.applyNightMode(this);

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean isDarkMode = prefs.getBoolean("dark_mode", false);

        setContentView(R.layout.activity_settings);
        AppUtils.applyBackground(this);
        AppUtils.highlightNav(this, R.id.navSettings);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Views
        ImageButton btnBack = findViewById(R.id.btnBackSettings);
        CardView cardProfile = findViewById(R.id.cardProfile);
        CardView cardLanguage = findViewById(R.id.cardLanguage);
        CardView cardBgColor = findViewById(R.id.cardBgColor);
        CardView cardHelp = findViewById(R.id.cardHelp);
        CardView cardFeedback = findViewById(R.id.cardFeedback);
        Button btnLogout = findViewById(R.id.btnLogout);

        com.google.android.material.switchmaterial.SwitchMaterial switchDarkMode =
                findViewById(R.id.switchDarkModeSettings);

        tvCity = findViewById(R.id.tvCity);
        tvTemp = findViewById(R.id.tvTemp);
        tvCondition = findViewById(R.id.tvCondition);
        tvCurrentLanguage = findViewById(R.id.tvCurrentLanguage);
        tvCurrentBgColor = findViewById(R.id.tvCurrentBgColor);

        // Load Weather Data
        loadWeatherData();

        // Back Button
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        // Profile Click
        if (cardProfile != null) {
            cardProfile.setOnClickListener(v -> showProfileDialog());
        }

        // Language Click
        if (cardLanguage != null) {
            cardLanguage.setOnClickListener(v -> showLanguageDialog());
        }

        // Background Color Click
        if (cardBgColor != null) {
            cardBgColor.setOnClickListener(v -> showBackgroundColorDialog());
        }

        // Help Click
        if (cardHelp != null) {
            cardHelp.setOnClickListener(v -> showHelpDialog());
        }

        // Feedback Click -> Opens feedback activity
        if (cardFeedback != null) {
            cardFeedback.setOnClickListener(v -> {
                Intent intent = new Intent(SettingsActivity.this, feedback.class);
                startActivity(intent);
            });
        }

        // Logout Click
        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> showLogoutDialog());
        }

        // Dark Mode Switch
        if (switchDarkMode != null) {
            switchDarkMode.setChecked(isDarkMode);
            switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
                // A custom background colour is removed so text always stays readable.
                prefs.edit()
                        .putBoolean("dark_mode", isChecked)
                        .remove(KEY_BG_COLOR)
                        .apply();
                AppCompatDelegate.setDefaultNightMode(
                        isChecked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO
                );
            });
        }

        // Apply Saved Background Color
        updateBgColorLabel(prefs.getInt(KEY_BG_COLOR, Color.TRANSPARENT));

        // Apply Saved Language Label
        if (tvCurrentLanguage != null) {
            tvCurrentLanguage.setText(Tr.isArabic(this) ? "العربية" : "English");
        }

        // Setup Bottom Navigation
        setupBottomNavigation();
    }

    private void setupBottomNavigation() {
        ImageButton navHome = findViewById(R.id.navHome);
        ImageButton navFavorites = findViewById(R.id.navFavorites);
        ImageButton navNotifications = findViewById(R.id.navNotifications);

        if (navHome != null) {
            navHome.setOnClickListener(v -> {
                Intent intent = new Intent(this, homepage.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
            });
        }

        if (navFavorites != null) {
            navFavorites.setOnClickListener(v -> {
                Intent intent = new Intent(this, FavoritesActivity.class);
                startActivity(intent);
            });
        }

        if (navNotifications != null) {
            navNotifications.setOnClickListener(v ->
                    Toast.makeText(this, Tr.t(this, "Notifications coming soon"), Toast.LENGTH_SHORT).show()
            );
        }
    }

    private void loadWeatherData() {
        if (API_KEY.trim().isEmpty() || API_KEY.equals("<API_KEY>") || API_KEY.equals("YOUR_API_KEY")) {
            if (tvCondition != null) {
                tvCondition.setText(Tr.t(this, "Weather service is currently unavailable"));
            }
            return;
        }

        if (!isOnline()) {
            showError("No internet connection");
            return;
        }

        executor.execute(() -> {
            HttpURLConnection connection = null;

            try {

                URL url = new URL(WEATHER_URL);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                int responseCode = connection.getResponseCode();
                Log.d("WeatherAPI", "Response Code: " + responseCode);

                if (responseCode == HttpURLConnection.HTTP_UNAUTHORIZED) {
                    showError("API Key activating (wait 10-20 mins) or invalid (401)");
                    return;
                }

                if (responseCode != HttpURLConnection.HTTP_OK) {
                    showError(Tr.f(SettingsActivity.this, "Weather server error (%d)", responseCode));
                    return;
                }

                StringBuilder response = new StringBuilder();

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                }

                JSONObject json = new JSONObject(response.toString());
                String cityName = json.getString("name");

                JSONObject mainObject = json.getJSONObject("main");
                double temperature = mainObject.getDouble("temp");

                JSONArray weatherArray = json.getJSONArray("weather");
                String condition = "Unknown";
                if (weatherArray.length() > 0) {
                    condition = weatherArray.getJSONObject(0).getString("description");
                }

                String finalCondition = condition;
                String finalTemperature = String.format(
                        java.util.Locale.getDefault(),
                        "%.1f °C",
                        temperature
                );

                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (tvCity != null) tvCity.setText(cityName);
                    if (tvTemp != null) tvTemp.setText(finalTemperature);
                    if (tvCondition != null) tvCondition.setText(finalCondition);
                });

            } catch (SocketTimeoutException e) {
                showError("Request timed out. Please try again");
            } catch (UnknownHostException e) {
                showError("No internet connection");
            } catch (JSONException e) {
                showError("Unexpected server response");
            } catch (IOException e) {
                showError("Network error. Please try again");
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private boolean isOnline() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;

        Network network = cm.getActiveNetwork();
        if (network == null) return false;

        NetworkCapabilities capabilities = cm.getNetworkCapabilities(network);
        return capabilities != null && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    private void showError(String message) {
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            if (tvCondition != null) {
                tvCondition.setText(Tr.t(SettingsActivity.this, message));
            }
            Toast.makeText(SettingsActivity.this, Tr.t(SettingsActivity.this, message), Toast.LENGTH_SHORT).show();
        });
    }

    private void showLanguageDialog() {
        String[] languages = {"العربية", "English"};   // each language is shown in its own name
        int checked = Tr.isArabic(this) ? 0 : 1;

        new AlertDialog.Builder(this)
                .setTitle(Tr.t(this, "Select Language"))
                .setSingleChoiceItems(languages, checked, (dialog, which) -> {
                    String tag = (which == 0) ? "ar" : "en";

                    // Remember it (also used by the reminder notification), then switch the whole app.
                    getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().putString(KEY_LANG, tag).apply();
                    dialog.dismiss();
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag));
                })
                .setNegativeButton(Tr.t(this, "Cancel"), null)
                .show();
    }

    private void showBackgroundColorDialog() {
        String[] colors = {
                Tr.t(this, "Classic Light"),
                Tr.t(this, "Ocean Blue"),
                Tr.t(this, "Midnight Dark")
        };

        new AlertDialog.Builder(this)
                .setTitle(Tr.t(this, "Select Background Color"))
                .setItems(colors, (dialog, which) -> {
                    SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
                    SharedPreferences.Editor editor = prefs.edit();
                    boolean darkMode;

                    if (which == 1) {
                        // Ocean Blue (light screens)
                        editor.putInt(KEY_BG_COLOR, Color.parseColor("#E3F2FD"));
                        darkMode = false;
                    } else if (which == 2) {
                        // Midnight Dark (needs light text -> dark mode)
                        editor.putInt(KEY_BG_COLOR, Color.parseColor("#1A214D"));
                        darkMode = true;
                    } else {
                        // Classic Light = default theme background
                        editor.remove(KEY_BG_COLOR);
                        darkMode = false;
                    }

                    editor.putBoolean("dark_mode", darkMode).apply();

                    Toast.makeText(this, Tr.t(this, "Background color changed!"), Toast.LENGTH_SHORT).show();

                    // Switching dark/light recreates the screen (the saved colour is applied
                    // on every screen). If nothing needs to change, refresh this one directly.
                    boolean wasDark = (getResources().getConfiguration().uiMode
                            & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                            == android.content.res.Configuration.UI_MODE_NIGHT_YES;
                    if (wasDark == darkMode) {
                        recreate();
                    } else {
                        AppCompatDelegate.setDefaultNightMode(
                                darkMode ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO
                        );
                    }
                })
                .setNegativeButton(Tr.t(this, "Cancel"), null)
                .show();
    }

    private void updateBgColorLabel(int color) {
        if (tvCurrentBgColor == null) return;

        boolean isDark = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getBoolean("dark_mode", false);

        if (color == Color.parseColor("#E3F2FD")) {
            tvCurrentBgColor.setText(Tr.t(this, "Ocean Blue"));
        } else if (color == Color.parseColor("#1A214D") || isDark) {
            tvCurrentBgColor.setText(Tr.t(this, "Midnight Dark"));
        } else {
            tvCurrentBgColor.setText(Tr.t(this, "Classic Light"));
        }
    }

    private void showProfileDialog() {
        String accountEmail = new DBHelper(this).getUserEmail(AppUtils.getCurrentUserId(this));
        if (accountEmail == null) accountEmail = Tr.t(this, "Not available");

        String name = accountEmail.contains("@")
                ? accountEmail.substring(0, accountEmail.indexOf('@'))
                : accountEmail;

        new AlertDialog.Builder(this)
                .setTitle(Tr.t(this, "User Profile"))
                .setMessage(Tr.t(this, "Name") + ": " + name + "\n" +
                        Tr.t(this, "Email") + ": " + accountEmail + "\n" +
                        Tr.t(this, "Account Status: Active"))
                .setPositiveButton(Tr.t(this, "OK"), null)
                .show();
    }

    private void showHelpDialog() {
        new AlertDialog.Builder(this)
                .setTitle(Tr.t(this, "Help & Support"))
                .setMessage(Tr.t(this, "How can we help you?") + "\n\n" +
                        Tr.t(this, "1. How to search for malls? Use the top search bar in Homepage.") + "\n" +
                        Tr.t(this, "2. How to view stores & restaurants? Click any mall card on the homepage.") + "\n" +
                        Tr.t(this, "3. How to check store hours & products? Click any store card inside the mall page.") + "\n\n" +
                        Tr.t(this, "Support Hotline") + ": +966 800 123 4567\n" +
                        Tr.t(this, "Email Support") + ": support@mymallmate.com")
                .setPositiveButton(Tr.t(this, "OK"), null)
                .show();
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle(Tr.t(this, "Logout"))
                .setMessage(Tr.t(this, "Are you sure you want to logout?"))
                .setPositiveButton(Tr.t(this, "Yes"), (dialog, which) -> {
                    AppUtils.clearSession(this);
                    Toast.makeText(this, Tr.t(this, "Logged out successfully"), Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(this, WelcomeActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton(Tr.t(this, "Cancel"), null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}