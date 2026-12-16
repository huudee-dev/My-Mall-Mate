package com.example.mymallmate;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.os.Build;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.checkbox.MaterialCheckBox;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Smart Shopping Planner - "Help me complete my shopping".
 *
 * The user picks a mall and what he needs (gift, meal, coffee...). The planner builds a
 * checklist and suggests real stores of that mall for every item (the ones with an active
 * offer first). Items can be ticked off, the plan can be shared, and a reminder
 * notification can be scheduled for items that are still not bought.
 *
 * Stored on the phone only (SharedPreferences, one plan per logged-in user): no database
 * change, no internet. It is a bottom sheet, so no new Activity is involved.
 */
public final class PlannerHelper {

    private static final String PREFS = "mymallmate_planner";
    private static final int ALARM_REQUEST_CODE = 7001;

    private static final List<String> MALLS =
            Arrays.asList("Al Noor Mall", "Al Rashid Mall", "Al Aliya Mall", "Manar Mall");

    // ------------------------------------------------------------------
    // The shopping tasks and the store categories (exactly as in the Stores table) they use
    // ------------------------------------------------------------------

    private static final class Task {
        final String id;
        final String label;
        final String[] categories;

        Task(String id, String label, String... categories) {
            this.id = id;
            this.label = label;
            this.categories = categories;
        }
    }

    private static final Task[] TASKS = {
            new Task("gift", "Buy a gift", "Beauty & Perfumes", "Electronics", "Books & Tech"),
            new Task("meal", "Have a meal", "Fast Food", "Pizza", "Fried Chicken", "Sandwiches"),
            new Task("coffee", "Coffee & dessert", "Coffee & Cafe", "Bakery & Desserts", "Coffee & Donuts"),
            new Task("fashion", "Clothes & fashion", "Fashion & Clothing", "Casual Fashion",
                    "Fashion", "Family Fashion", "Department Store"),
            new Task("sport", "Sportswear", "Sportswear"),
            new Task("tech", "Electronics & tech", "Electronics", "Books & Tech"),
            new Task("beauty", "Perfume & beauty", "Beauty & Perfumes"),
            new Task("books", "Books & stationery", "Books & Tech"),
            new Task("pharmacy", "Pharmacy")   // no pharmacy in our malls yet
    };

    private static Task findTask(String id) {
        for (Task task : TASKS) {
            if (task.id.equals(id)) return task;
        }
        return null;
    }

    private PlannerHelper() {
    }

    // ------------------------------------------------------------------
    // Storage (one plan per logged-in user)
    // ------------------------------------------------------------------

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String key(Context context, String name) {
        return "u" + AppUtils.getCurrentUserId(context) + "_" + name;
    }

    private static String mall(Context context) {
        return prefs(context).getString(key(context, "mall"), "");
    }

    private static List<String> readList(Context context, String name) {
        String value = prefs(context).getString(key(context, name), "");
        return value.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(value.split(",")));
    }

    private static void writeList(Context context, String name, List<String> values) {
        StringBuilder sb = new StringBuilder();
        for (String value : values) {
            if (sb.length() > 0) sb.append(",");
            sb.append(value);
        }
        prefs(context).edit().putString(key(context, name), sb.toString()).apply();
    }

    private static boolean hasPlan(Context context) {
        return !mall(context).isEmpty() && !readList(context, "tasks").isEmpty();
    }

    private static void savePlan(Context context, String mall, List<String> taskIds) {
        prefs(context).edit().putString(key(context, "mall"), mall).apply();
        writeList(context, "tasks", taskIds);
        writeList(context, "done", new ArrayList<>());
    }

    private static void setDone(Context context, String taskId, boolean done) {
        List<String> doneIds = readList(context, "done");
        doneIds.remove(taskId);
        if (done) doneIds.add(taskId);
        writeList(context, "done", doneIds);
    }

    private static void clearPlan(Context context) {
        cancelReminder(context);
        prefs(context).edit()
                .remove(key(context, "mall"))
                .remove(key(context, "tasks"))
                .remove(key(context, "done"))
                .remove(key(context, "pending_remind_at"))
                .apply();
    }

    /** Names of the items that are not ticked yet (used by the reminder notification). */
    public static List<String> pendingLabels(Context context) {
        List<String> labels = new ArrayList<>();
        List<String> done = readList(context, "done");
        for (String id : readList(context, "tasks")) {
            Task task = findTask(id);
            if (task != null && !done.contains(id)) labels.add(Tr.t(context, task.label));
        }
        return labels;
    }

    public static String join(List<String> values) {
        StringBuilder sb = new StringBuilder();
        for (String value : values) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(value);
        }
        return sb.toString();
    }

    /** Second line of the homepage card. */
    public static String cardSubtitle(Context context) {
        if (!hasPlan(context)) return Tr.t(context, "Help me complete my shopping");
        int pending = pendingLabels(context).size();
        if (pending == 0) return Tr.t(context, "All done - tap to plan another visit");
        if (pending == 1) return Tr.t(context, "1 item left on your list");
        if (pending == 2) return Tr.t(context, "2 items left on your list");
        return Tr.f(context, pending <= 10 ? "%d items left on your list" : "%d items left on your list (11+)", pending);
    }

    // ------------------------------------------------------------------
    // Store suggestions (real stores of the chosen mall, offers first)
    // ------------------------------------------------------------------

    private static final class StoreRow {
        final String name;
        final String category;
        final int discount;   // 0 = no active offer

        StoreRow(String name, String category, int discount) {
            this.name = name;
            this.category = category;
            this.discount = discount;
        }
    }

    private static List<StoreRow> loadStores(Context context, String mall) {
        DBHelper db = new DBHelper(context);

        Map<String, Integer> discounts = new HashMap<>();
        for (Offer offer : db.getActiveOffersByMall(mall)) {
            Integer old = discounts.get(offer.storeName);
            if (old == null || offer.discountPercentage > old) {
                discounts.put(offer.storeName, offer.discountPercentage);
            }
        }

        List<StoreRow> rows = new ArrayList<>();
        Cursor cursor = db.getStoresByMall(mall);
        while (cursor.moveToNext()) {
            String name = cursor.getString(cursor.getColumnIndexOrThrow("Store_Name"));
            String category = cursor.getString(cursor.getColumnIndexOrThrow("category"));
            Integer discount = discounts.get(name);
            rows.add(new StoreRow(name, category == null ? "" : category, discount == null ? 0 : discount));
        }
        cursor.close();
        return rows;
    }

    /** Up to 3 store names for the task, stores with an offer first: "Sephora (20% OFF)". */
    private static List<String> suggestions(Context context, List<StoreRow> stores, Task task) {
        List<StoreRow> matches = new ArrayList<>();
        for (StoreRow store : stores) {
            for (String category : task.categories) {
                if (category.equals(store.category)) {
                    matches.add(store);
                    break;
                }
            }
        }

        Collections.sort(matches, (a, b) -> {
            if (a.discount != b.discount) return b.discount - a.discount;
            return a.name.compareToIgnoreCase(b.name);
        });

        List<String> names = new ArrayList<>();
        for (int i = 0; i < matches.size() && i < 3; i++) {
            StoreRow store = matches.get(i);
            names.add(store.discount > 0 ? store.name + " (" + Tr.f(context, "%d%% OFF", store.discount) + ")" : store.name);
        }
        return names;
    }

    private static String suggestionText(Context context, List<StoreRow> stores, Task task) {
        if (task.categories.length == 0) return Tr.t(context, "No pharmacy listed yet - coming soon");
        List<String> names = suggestions(context, stores, task);
        return names.isEmpty() ? Tr.t(context, "No matching store in this mall")
                : Tr.f(context, "Try: %s", join(names));
    }

    // ------------------------------------------------------------------
    // The bottom sheet
    // ------------------------------------------------------------------

    public static void show(Activity activity, Runnable onChanged,
                            ActivityResultLauncher<String> permissionLauncher) {
        BottomSheetDialog dialog = new BottomSheetDialog(activity);
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_shopping_planner, null);
        dialog.setContentView(view);

        // Open fully (the plan can be long).
        dialog.setOnShowListener(d -> {
            View sheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (sheet != null) {
                BottomSheetBehavior.from(sheet).setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        });
        // Whatever happened inside, refresh the homepage card when the sheet closes.
        dialog.setOnDismissListener(d -> {
            if (onChanged != null) onChanged.run();
        });

        Sheet sheet = new Sheet(activity, dialog, view, permissionLauncher);
        if (hasPlan(activity)) {
            sheet.showPlan();
        } else {
            sheet.showBuilder(false);
        }
        dialog.show();
    }

    private static final class Sheet {
        final Activity activity;
        final BottomSheetDialog dialog;
        final ActivityResultLauncher<String> permissionLauncher;

        final View layoutBuilder;
        final View layoutPlan;
        final Spinner spMall;
        final LinearLayout containerTasks;
        final LinearLayout containerRows;
        final TextView tvHeader;
        final TextView tvProgress;
        final View btnRemind;
        final List<MaterialCheckBox> taskBoxes = new ArrayList<>();

        Sheet(Activity activity, BottomSheetDialog dialog, View view,
              ActivityResultLauncher<String> permissionLauncher) {
            this.activity = activity;
            this.dialog = dialog;
            this.permissionLauncher = permissionLauncher;

            layoutBuilder = view.findViewById(R.id.layoutPlannerBuilder);
            layoutPlan = view.findViewById(R.id.layoutPlannerPlan);
            spMall = view.findViewById(R.id.spinnerPlannerMall);
            containerTasks = view.findViewById(R.id.containerPlannerTasks);
            containerRows = view.findViewById(R.id.containerPlanRows);
            tvHeader = view.findViewById(R.id.tvPlanHeader);
            tvProgress = view.findViewById(R.id.tvPlanProgress);
            btnRemind = view.findViewById(R.id.btnPlanRemind);

            view.findViewById(R.id.btnCreatePlan).setOnClickListener(v -> createPlan());
            btnRemind.setOnClickListener(this::askReminder);
            view.findViewById(R.id.btnPlanShare).setOnClickListener(v -> sharePlan());
            view.findViewById(R.id.btnPlanEdit).setOnClickListener(v -> showBuilder(true));
            view.findViewById(R.id.btnPlanClear).setOnClickListener(v -> {
                clearPlan(activity);
                Toast.makeText(activity, Tr.t(activity, "Plan cleared"), Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
        }

        int dp(int value) {
            return Math.round(value * activity.getResources().getDisplayMetrics().density);
        }

        int secondaryTextColor() {
            TypedValue value = new TypedValue();
            activity.getTheme().resolveAttribute(android.R.attr.textColorSecondary, value, true);
            if (value.resourceId != 0) {
                ColorStateList list = ContextCompat.getColorStateList(activity, value.resourceId);
                if (list != null) return list.getDefaultColor();
            }
            return 0xFF607D8B;   // grey-blue fallback
        }

        // ---------- Step 1: choose mall + tasks ----------

        void showBuilder(boolean editing) {
            layoutBuilder.setVisibility(View.VISIBLE);
            layoutPlan.setVisibility(View.GONE);

            List<String> mallNames = new ArrayList<>();
            for (String name : MALLS) mallNames.add(Tr.t(activity, name));
            spMall.setAdapter(new ArrayAdapter<>(activity,
                    android.R.layout.simple_spinner_dropdown_item, mallNames));

            List<String> selected = new ArrayList<>();
            if (editing) {
                int index = MALLS.indexOf(mall(activity));
                if (index >= 0) spMall.setSelection(index);
                selected = readList(activity, "tasks");
            }

            containerTasks.removeAllViews();
            taskBoxes.clear();
            for (Task task : TASKS) {
                MaterialCheckBox box = new MaterialCheckBox(activity);
                box.setText(Tr.t(activity, task.label));
                box.setTextSize(15);
                box.setTag(task.id);
                box.setChecked(selected.contains(task.id));
                containerTasks.addView(box);
                taskBoxes.add(box);
            }
        }

        void createPlan() {
            List<String> chosen = new ArrayList<>();
            for (MaterialCheckBox box : taskBoxes) {
                if (box.isChecked()) chosen.add((String) box.getTag());
            }
            if (chosen.isEmpty()) {
                Toast.makeText(activity, Tr.t(activity, "Pick at least one thing you need"), Toast.LENGTH_SHORT).show();
                return;
            }

            cancelReminder(activity);   // a new plan starts without an old reminder
            savePlan(activity, MALLS.get(spMall.getSelectedItemPosition()), chosen);
            showPlan();
        }

        // ---------- Step 2: the plan ----------

        void showPlan() {
            layoutBuilder.setVisibility(View.GONE);
            layoutPlan.setVisibility(View.VISIBLE);

            String mall = mall(activity);
            tvHeader.setText(Tr.f(activity, "Your plan for %s", Tr.t(activity, mall)));

            List<StoreRow> stores = loadStores(activity, mall);
            List<String> done = readList(activity, "done");

            containerRows.removeAllViews();
            for (String id : readList(activity, "tasks")) {
                Task task = findTask(id);
                if (task == null) continue;

                MaterialCheckBox box = new MaterialCheckBox(activity);
                box.setText(Tr.t(activity, task.label));
                box.setTextSize(16);
                box.setChecked(done.contains(id));
                box.setOnCheckedChangeListener((button, checked) -> {
                    setDone(activity, id, checked);
                    updateProgress();
                });
                containerRows.addView(box);

                TextView hint = new TextView(activity);
                hint.setText(suggestionText(activity, stores, task));
                hint.setTextSize(13);
                hint.setTextColor(secondaryTextColor());
                hint.setPaddingRelative(dp(48), 0, 0, dp(10));
                containerRows.addView(hint);
            }
            updateProgress();
        }

        void updateProgress() {
            int total = readList(activity, "tasks").size();
            int pending = pendingLabels(activity).size();

            if (pending == 0) {
                tvProgress.setText(Tr.t(activity, "All done - great job!"));
                cancelReminder(activity);   // nothing left to remind about
            } else {
                tvProgress.setText(Tr.f(activity, "%d of %d done", total - pending, total));
            }
            btnRemind.setEnabled(pending > 0);
            btnRemind.setAlpha(pending > 0 ? 1f : 0.5f);
        }

        void sharePlan() {
            List<StoreRow> stores = loadStores(activity, mall(activity));
            List<String> done = readList(activity, "done");

            StringBuilder text = new StringBuilder(Tr.f(activity, "My shopping plan at %s:", Tr.t(activity, mall(activity))) + "\n");
            for (String id : readList(activity, "tasks")) {
                Task task = findTask(id);
                if (task == null) continue;
                text.append(done.contains(id) ? "[x] " : "[ ] ").append(Tr.t(activity, task.label));
                List<String> names = suggestions(activity, stores, task);
                if (!names.isEmpty()) text.append(" - ").append(join(names));
                text.append("\n");
            }
            text.append("\n").append(Tr.t(activity, "Made with My Mall Mate"));

            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, text.toString());
            activity.startActivity(Intent.createChooser(send, Tr.t(activity, "Share plan")));
        }

        // ---------- Reminder ----------

        void askReminder(View anchor) {
            PopupMenu menu = new PopupMenu(activity, anchor);
            menu.getMenu().add(0, 1, 0, Tr.t(activity, "In 1 hour"));
            menu.getMenu().add(0, 2, 1, Tr.t(activity, "In 2 hours"));
            if (eveningTime() > System.currentTimeMillis()) {
                menu.getMenu().add(0, 3, 2, Tr.t(activity, "This evening (8 PM)"));
            }
            menu.getMenu().add(0, 4, 3, Tr.t(activity, "Tomorrow morning (10 AM)"));

            menu.setOnMenuItemClickListener(item -> {
                long now = System.currentTimeMillis();
                long at;
                switch (item.getItemId()) {
                    case 1:  at = now + 60L * 60 * 1000; break;
                    case 2:  at = now + 2L * 60 * 60 * 1000; break;
                    case 3:  at = eveningTime(); break;
                    default: at = tomorrowMorning(); break;
                }
                requestReminder(activity, at, permissionLauncher);
                return true;
            });
            menu.show();
        }
    }

    // ------------------------------------------------------------------
    // Reminder scheduling (AlarmManager + notification, see ReminderReceiver)
    // ------------------------------------------------------------------

    private static long eveningTime() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 20);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    private static long tomorrowMorning() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, 1);
        cal.set(Calendar.HOUR_OF_DAY, 10);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    private static PendingIntent reminderIntent(Context context) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        return PendingIntent.getBroadcast(context, ALARM_REQUEST_CODE, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void cancelReminder(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) alarmManager.cancel(reminderIntent(context));
    }

    private static boolean needsNotificationPermission(Context context) {
        return Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED;
    }

    private static void requestReminder(Activity activity, long triggerAt,
                                        ActivityResultLauncher<String> permissionLauncher) {
        prefs(activity).edit().putLong(key(activity, "pending_remind_at"), triggerAt).apply();

        if (needsNotificationPermission(activity)) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            scheduleSavedReminder(activity);
        }
    }

    /** Called by the homepage with the answer of the notification permission dialog. */
    public static void onNotificationPermissionResult(Activity activity, boolean granted, Runnable onChanged) {
        if (granted) {
            scheduleSavedReminder(activity);
        } else {
            prefs(activity).edit().remove(key(activity, "pending_remind_at")).apply();
            Toast.makeText(activity,
                    Tr.t(activity, "Notifications are off, so we cannot remind you. You can turn them on in the phone settings."),
                    Toast.LENGTH_LONG).show();
        }
        if (onChanged != null) onChanged.run();
    }

    private static void scheduleSavedReminder(Context context) {
        long at = prefs(context).getLong(key(context, "pending_remind_at"), 0L);
        if (at <= 0) return;
        prefs(context).edit().remove(key(context, "pending_remind_at")).apply();

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;
        alarmManager.set(AlarmManager.RTC_WAKEUP, at, reminderIntent(context));   // inexact: needs no extra permission

        Calendar target = Calendar.getInstance();
        target.setTimeInMillis(at);
        boolean sameDay = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR);
        String when = new SimpleDateFormat("h:mm a", Tr.dateLocale(context)).format(target.getTime());
        Toast.makeText(context,
                Tr.f(context, sameDay ? "Reminder set for today at %s" : "Reminder set for tomorrow at %s", when),
                Toast.LENGTH_LONG).show();
    }
}
