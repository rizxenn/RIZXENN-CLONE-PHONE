package com.rizxenn.clonephone;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(8, 10, 14);
    private static final int CARD = Color.rgb(24, 28, 36);
    private static final int ACCENT = Color.rgb(45, 212, 191);
    private static final int TEXT = Color.WHITE;
    private static final int MUTED = Color.rgb(156, 163, 175);

    private final List<JSONObject> sessions = new ArrayList<>();
    private LinearLayout root;
    private TextView statsView;
    private GridLayout grid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadSessions();
        buildUi();
        render();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(20), dp(16), dp(20));
        scroll.addView(root);

        TextView title = text("Sessions", 32, TEXT, true);
        root.addView(title);
        statsView = text("", 14, MUTED, false);
        root.addView(statsView);

        TextView banner = text("LIFETIME  •  NO EXPIRATION  •  UNLIMITED CLONE DEPEND ON DEVICE", 12, ACCENT, true);
        banner.setPadding(0, dp(10), 0, dp(10));
        root.addView(banner);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button add = button("+ Tambah Clone");
        add.setOnClickListener(v -> showAddDialog());
        Button startAll = button("Start Semua");
        startAll.setOnClickListener(v -> {
            for (JSONObject s : sessions) setRunning(s, true);
            saveSessions(); render();
            Toast.makeText(this, "Semua sesi ditandai berjalan", Toast.LENGTH_SHORT).show();
        });
        Button stopAll = button("Stop Semua");
        stopAll.setOnClickListener(v -> {
            for (JSONObject s : sessions) setRunning(s, false);
            saveSessions(); render();
        });
        actions.addView(add, weight());
        actions.addView(startAll, weight());
        actions.addView(stopAll, weight());
        root.addView(actions);

        grid = new GridLayout(this);
        grid.setColumnCount(3);
        grid.setPadding(0, dp(12), 0, 0);
        root.addView(grid);

        TextView about = text("\nClone Phone ringan untuk HP. Sesi membuka aplikasi target yang sama; Android bawaan tidak mengizinkan data terpisah per clone tanpa container virtual.", 12, MUTED, false);
        root.addView(about);
        setContentView(scroll);
    }

    private void render() {
        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        if (am != null) am.getMemoryInfo(mi);
        long totalGb = mi.totalMem / (1024L * 1024L * 1024L);
        long availGb = mi.availMem / (1024L * 1024L * 1024L);
        int cores = Runtime.getRuntime().availableProcessors();
        statsView.setText(sessions.size() + " sessions  •  " + cores + " CPU cores\nRAM tersedia ±" + availGb + " GB dari " + totalGb + " GB");

        grid.removeAllViews();
        for (int i = 0; i < sessions.size(); i++) {
            final int index = i;
            JSONObject s = sessions.get(i);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundColor(CARD);
            card.setPadding(dp(10), dp(10), dp(10), dp(10));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = 0;
            lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            card.setLayoutParams(lp);

            card.addView(text("#" + (i + 1) + "   " + s.optInt("memoryMb", 850) + " MB", 11, MUTED, false));
            card.addView(text(s.optString("name", "Clone"), 16, TEXT, true));
            card.addView(text(s.optBoolean("running") ? "Running" : "Stopped", 12, s.optBoolean("running") ? ACCENT : MUTED, false));
            TextView live = text("Live view", 13, ACCENT, true);
            live.setPadding(0, dp(8), 0, dp(4));
            live.setOnClickListener(v -> launchSession(s));
            card.addView(live);
            card.setOnClickListener(v -> showSessionDialog(index));
            grid.addView(card);
        }
    }

    private void showAddDialog() {
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> apps = new ArrayList<>();
        for (ApplicationInfo app : pm.getInstalledApplications(PackageManager.GET_META_DATA)) {
            if (pm.getLaunchIntentForPackage(app.packageName) != null) apps.add(app);
        }
        Collections.sort(apps, (a, b) -> pm.getApplicationLabel(a).toString().compareToIgnoreCase(pm.getApplicationLabel(b).toString()));
        String[] labels = new String[apps.size()];
        for (int i = 0; i < apps.size(); i++) labels[i] = pm.getApplicationLabel(apps.get(i)).toString();
        new AlertDialog.Builder(this)
            .setTitle("Pilih aplikasi untuk di-clone")
            .setItems(labels, (dialog, which) -> {
                ApplicationInfo app = apps.get(which);
                String base = pm.getApplicationLabel(app).toString();
                long count = sessions.stream().filter(s -> s.optString("package").equals(app.packageName)).count();
                String name = count == 0 ? base : base + " (" + (count + 1) + ")";
                JSONObject s = new JSONObject();
                try {
                    s.put("name", name);
                    s.put("package", app.packageName);
                    s.put("memoryMb", 800 + (int) (Math.random() * 300));
                    s.put("running", false);
                } catch (JSONException ignored) {}
                sessions.add(s);
                saveSessions(); render();
            })
            .setNegativeButton("Batal", null)
            .show();
    }

    private void showSessionDialog(int index) {
        JSONObject s = sessions.get(index);
        String[] items = {"Buka aplikasi", s.optBoolean("running") ? "Stop sesi" : "Start sesi", "Duplikat clone", "Ganti nama", "Hapus clone"};
        new AlertDialog.Builder(this)
            .setTitle(s.optString("name", "Clone"))
            .setItems(items, (dialog, which) -> {
                switch (which) {
                    case 0: launchSession(s); break;
                    case 1: setRunning(s, !s.optBoolean("running")); saveSessions(); render(); break;
                    case 2:
                        try {
                            JSONObject copy = new JSONObject(s.toString());
                            copy.put("name", s.optString("name") + " copy");
                            copy.put("running", false);
                            sessions.add(copy);
                        } catch (JSONException ignored) {}
                        saveSessions(); render(); break;
                    case 3: showRenameDialog(index); break;
                    case 4: sessions.remove(index); saveSessions(); render(); break;
                }
            })
            .show();
    }

    private void showRenameDialog(int index) {
        EditText input = new EditText(this);
        input.setText(sessions.get(index).optString("name"));
        new AlertDialog.Builder(this)
            .setTitle("Ganti nama clone")
            .setView(input)
            .setPositiveButton("Simpan", (d, w) -> {
                try { sessions.get(index).put("name", input.getText().toString()); } catch (JSONException ignored) {}
                saveSessions(); render();
            })
            .setNegativeButton("Batal", null)
            .show();
    }

    private void launchSession(JSONObject s) {
        String pkg = s.optString("package");
        Intent intent = getPackageManager().getLaunchIntentForPackage(pkg);
        if (intent == null) {
            Toast.makeText(this, "Aplikasi tidak ditemukan: " + pkg, Toast.LENGTH_LONG).show();
            return;
        }
        setRunning(s, true);
        saveSessions(); render();
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
        startActivity(intent);
    }

    private void setRunning(JSONObject s, boolean running) {
        try { s.put("running", running); } catch (JSONException ignored) {}
    }

    private void loadSessions() {
        SharedPreferences prefs = getSharedPreferences("clone_phone", MODE_PRIVATE);
        String raw = prefs.getString("sessions", null);
        if (raw != null) {
            try {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) sessions.add(arr.getJSONObject(i));
                return;
            } catch (JSONException ignored) {}
        }
        for (int i = 1; i <= 13; i++) {
            JSONObject s = new JSONObject();
            try {
                s.put("name", i == 1 ? "Roblox" : "Roblox (" + i + ")");
                s.put("package", "com.roblox.client");
                s.put("memoryMb", 830 + i * 7);
                s.put("running", false);
            } catch (JSONException ignored) {}
            sessions.add(s);
        }
    }

    private void saveSessions() {
        JSONArray arr = new JSONArray();
        for (JSONObject s : sessions) arr.put(s);
        getSharedPreferences("clone_phone", MODE_PRIVATE).edit().putString("sessions", arr.toString()).apply();
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(value);
        tv.setTextSize(sp);
        tv.setTextColor(color);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(12);
        b.setAllCaps(false);
        return b;
    }

    private LinearLayout.LayoutParams weight() {
        return new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
