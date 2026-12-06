package com.sololeveling.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;
import android.content.Intent;
import android.provider.MediaStore;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.speech.tts.TextToSpeech;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.content.pm.PackageManager;
import java.io.OutputStream;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.widget.FrameLayout;
import java.util.*;
import java.text.SimpleDateFormat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import org.json.JSONObject;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

public class MainActivity extends Activity {

    SharedPreferences save;

    int level, exp, totalExp;
    int str, agi, vit, intel;

    LinearLayout page;
    String currentMenu = "SYSTEM";\n    final ArrayList<String> menuHistory = new ArrayList<>();
    String hunterName = "HUNTER";
    String avatarUri = "";
    String language = "id";
    LocationManager locationManager;
    WebView joggingMap;
    TextView joggingStats;
    boolean joggingActive = false;
    long joggingStart = 0L, joggingElapsedBeforePause = 0L;
    String joggingSessionId = "";
    Location lastJogLocation;
    double joggingMeters = 0;
    final ArrayList<double[]> joggingPoints = new ArrayList<>();
    static final String JOG_ACTION = "com.sololeveling.app.JOG_GPS_POINT";
    private final android.content.BroadcastReceiver jogReceiver = new android.content.BroadcastReceiver() {
        @Override public void onReceive(android.content.Context context, Intent intent) {
            if (intent == null || !JOG_ACTION.equals(intent.getAction())) return;
            double lat = intent.getDoubleExtra("lat", Double.NaN);
            double lon = intent.getDoubleExtra("lon", Double.NaN);
            double meters = intent.getDoubleExtra("meters", joggingMeters);
            if (Double.isNaN(lat) || Double.isNaN(lon)) return;
            joggingMeters = Math.max(joggingMeters, meters);
            if (joggingPoints.isEmpty() ||
                joggingPoints.get(joggingPoints.size()-1)[0] != lat ||
                joggingPoints.get(joggingPoints.size()-1)[1] != lon) {
                joggingPoints.add(new double[]{lat, lon});
                lastJogLocation = new Location("foreground-service");
                lastJogLocation.setLatitude(lat); lastJogLocation.setLongitude(lon);
                if (joggingMap != null) joggingMap.evaluateJavascript("updateTrack("+lat+","+lon+")", null);
                if (joggingStats != null) joggingStats.setText(jogStatsText());
                saveJoggingDraft();
            }
        }
    };
    TextToSpeech npcVoice;
    private ToneGenerator systemTone;
    boolean npcVoiceReady = false;
    static final int LOCATION_PERMISSION_REQUEST = 8801;
    static final int PRAYER_LOCATION_PERMISSION_REQUEST = 8802;
    static final int NOTIFICATION_PERMISSION_REQUEST = 8803;
    TextView prayerTimesView;
    static final int PICK_AVATAR = 2101;
    static final int PICK_FOOD = 2102;\n    static final int EXPORT_HUNTER_DATA = 3101;\n    static final int IMPORT_HUNTER_DATA = 3102;
    private boolean activityResumed = false;
    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private TextView clockView;
    private final Runnable clockTick = new Runnable() {
        @Override public void run() {
            if (clockView != null) clockView.setText(realTimeLabel());
            clockHandler.postDelayed(this, 1000);
        }
    };

    final int BLUE = Color.rgb(0,170,255);
    final int BG = Color.rgb(3,8,25);

    String[] push = {
        "Dumbbell Chest Press",
        "Dumbbell Shoulder Press",
        "Dumbbell Lateral Raise",
        "Dumbbell Overhead Tricep Extension"
    };

    String[] pushTarget = {
        "3 set x 8-12 repetisi",
        "3 set x 8-12 repetisi",
        "3 set x 12-15 repetisi",
        "3 set x 10-12 repetisi"
    };

    String[] pull = {
        "Dumbbell One Arm Row",
        "Band Lat Pulldown",
        "Dumbbell Bicep Curl",
        "Band Face Pull"
    };

    String[] pullTarget = {
        "3 set x 10-12 repetisi",
        "3 set x 12-15 repetisi",
        "3 set x 10-12 repetisi",
        "3 set x 15 repetisi"
    };

    String[] legs = {
        "Dumbbell Goblet Squat",
        "Dumbbell Lunges",
        "Dumbbell Romanian Deadlift",
        "Plank / Crunch"
    };

    String[] legsTarget = {
        "3 set x 10-12 repetisi",
        "3 set x 10 repetisi per kaki",
        "3 set x 10-12 repetisi",
        "3 set x 30-45 detik / 15-20 repetisi"
    };

    // Seluruh siklus harian Hunter memakai Waktu Indonesia Timur (WIT).
    TimeZone hunterTimeZone() { return TimeZone.getTimeZone("Asia/Jayapura"); }

    Calendar hunterCalendar() {
        Calendar calendar = Calendar.getInstance(hunterTimeZone(), Locale.getDefault());
        return calendar;
    }

    String date() {
        SimpleDateFormat format = new SimpleDateFormat("yyyyMMdd", Locale.US);
        format.setTimeZone(hunterTimeZone());
        return format.format(new Date());
    }

    String day() {
        Calendar c = hunterCalendar();

        String[] days = {
            "", "Minggu", "Senin", "Selasa",
            "Rabu", "Kamis", "Jumat", "Sabtu"
        };

        return days[c.get(Calendar.DAY_OF_WEEK)];
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        save = getSharedPreferences(
            "HunterData", MODE_PRIVATE
        );

        loadData();
        applyNotificationDestination(getIntent());
        ReminderScheduler.createChannels(this);
        ReminderScheduler.scheduleDailyQuestReminder(this);
        ReminderScheduler.scheduleFailureChecks(this);
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATION_PERMISSION_REQUEST);
        }
        restoreJoggingDraft();
        android.content.IntentFilter jogFilter = new android.content.IntentFilter(JOG_ACTION);
        if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(jogReceiver, jogFilter, RECEIVER_NOT_EXPORTED);
        else registerReceiver(jogReceiver, jogFilter);
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        npcVoice = new TextToSpeech(this, status -> npcVoiceReady = status == TextToSpeech.SUCCESS);
        clockHandler.post(clockTick);
        final boolean openingFailure = getIntent() != null && getIntent().getBooleanExtra("show_npc_failure", false);
        showSystemInitialization(() -> {
            buildUI();
            if (!openingFailure) new Handler(Looper.getMainLooper()).postDelayed(this::showWelcomeHunter, 350);
            else new Handler(Looper.getMainLooper()).postDelayed(this::showNpcFailureFromIntent, 500);
        });
    }

    private void showSystemInitialization(Runnable onComplete) {
        final int bg = Color.rgb(2, 7, 18);
        final FrameLayout screen = new FrameLayout(this);
        screen.setBackgroundColor(bg);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(28, 24, 28, 24);
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(-1, -1);
        screen.addView(panel, pp);

        TextView emblem = text("◈", 58, BLUE);
        emblem.setGravity(Gravity.CENTER);
        panel.addView(emblem, new LinearLayout.LayoutParams(-1, 76));
        TextView title = text("SYSTEM INITIALIZATION", 22, Color.WHITE);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        panel.addView(title);
        TextView subtitle = text("HUNTER INTERFACE  //  " + hunterName, 11, BLUE);
        subtitle.setGravity(Gravity.CENTER);
        panel.addView(subtitle);
        spaceOn(panel, 34);

        TextView log = text("> CONNECTING TO HUNTER DATABASE", 12, Color.rgb(110, 190, 235));
        log.setGravity(Gravity.CENTER);
        panel.addView(log);
        spaceOn(panel, 14);
        ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgress(0);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(BLUE));
        progress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(18, 39, 62)));
        panel.addView(progress, new LinearLayout.LayoutParams(-1, 5));
        spaceOn(panel, 12);
        TextView percent = text("INITIALIZING  0%", 10, Color.LTGRAY);
        percent.setGravity(Gravity.CENTER);
        panel.addView(percent);
        setContentView(screen);

        final String[] stages = {"> CONNECTING TO HUNTER DATABASE", "> VERIFYING HUNTER PROFILE", "> SYNCHRONIZING QUEST RECORDS", "> SHADOW ENERGY STABILIZED", "> SYSTEM ONLINE"};
        android.animation.ValueAnimator animator = android.animation.ValueAnimator.ofInt(0, 100);
        animator.setDuration(isReducedMotionEnabled() ? 450 : 2200);
        animator.addUpdateListener(a -> {
            int value = (Integer) a.getAnimatedValue();
            progress.setProgress(value);
            percent.setText("INITIALIZING  " + value + "%");
            int stage = Math.min(stages.length - 1, value / 21);
            log.setText(stages[stage]);
            float pulse = 0.82f + ((float)Math.sin(value / 7.0) * 0.12f);
            emblem.setAlpha(pulse);
        });
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator animation) {
                if (!isFinishing() && !isDestroyed()) {
                    playInitializationFeedback(emblem);
                    screen.animate().alpha(0.72f).setDuration(motionDuration(150)).withEndAction(() -> {
                        if (!isFinishing() && !isDestroyed()) onComplete.run();
                    }).start();
                }
            }
        });
        animator.start();
    }

    private void playInitializationFeedback(View target) {
        // Getaran ringan mengikuti preferensi haptic Android; nada singkat menandai SYSTEM ONLINE.
        if (save.getBoolean("haptic_enabled", true)) {
            try {
                if (target != null) {
                    int feedback = android.os.Build.VERSION.SDK_INT >= 30
                        ? android.view.HapticFeedbackConstants.CONFIRM
                        : android.view.HapticFeedbackConstants.VIRTUAL_KEY;
                    target.performHapticFeedback(feedback);
                }
            } catch (Exception ignored) { }
        }
        if (save.getBoolean("system_sound_enabled", true)) {
            try {
                if (systemTone == null) systemTone = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 55);
                systemTone.startTone(ToneGenerator.TONE_PROP_ACK, 180);
            } catch (Exception ignored) { }
        }
    }

    private void applyNotificationDestination(Intent intent) {
        if (intent == null) return;
        String destination = intent.getStringExtra("open_menu");
        if ("PRAYER".equals(destination) || "QUEST".equals(destination) || "TRAINING".equals(destination)) currentMenu = destination;
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        applyNotificationDestination(intent);
        if (page != null) buildUI();
        if (intent != null && intent.getBooleanExtra("show_npc_failure", false)) {
            new Handler(Looper.getMainLooper()).postDelayed(this::showNpcFailureFromIntent, 350);
        }
    }

    private void showNpcFailureFromIntent() {
        Intent intent = getIntent();
        if (intent == null || !intent.getBooleanExtra("show_npc_failure", false)) return;
        String title = intent.getStringExtra("npc_title");
        String message = intent.getStringExtra("npc_message");
        intent.removeExtra("show_npc_failure");
        showNpcEncounter(title == null ? tr("QUEST GAGAL", "QUEST FAILED") : title,
            message == null ? tr("HAHAHA! Hunter, sistem mencatat kegagalanmu.", "HAHAHA! Hunter, your failure has been recorded.") : message);
    }

    void loadData() {
        // Clamp corrupted/out-of-range values instead of allowing a damaged
        // preference value to break the Hunter dashboard on startup.
        level = Math.max(1, Math.min(999, save.getInt("level", 1)));
        exp = Math.max(0, save.getInt("exp", 0));
        totalExp = Math.max(0, save.getInt("totalExp", 0));
        str = Math.max(0, save.getInt("str", 5));
        agi = Math.max(0, save.getInt("agi", 5));
        vit = Math.max(0, save.getInt("vit", 5));
        intel = Math.max(0, save.getInt("intel", 5));
        hunterName = save.getString("hunterName", "HUNTER");
        if (hunterName == null || hunterName.trim().isEmpty()) hunterName = "HUNTER";
        avatarUri = save.getString("avatarUri", "");
        if (avatarUri == null) avatarUri = "";
        language = "en".equals(save.getString("language", "id")) ? "en" : "id";
        // Normalize legacy/corrupt EXP overflow using the current level curve.
        while (exp >= expRequiredForLevel() && level < 999) {
            exp -= expRequiredForLevel();
            level++;
            save.edit().putInt("availablePoints", save.getInt("availablePoints", 0) + 1).apply();
        }
        saveData();
    }

    void saveData() {
        // commit() is intentional for critical Hunter progression: callers can
        // immediately rely on these values surviving process termination.
        save.edit()
            .putInt("level", level)
            .putInt("exp", exp)
            .putInt("totalExp", totalExp)
            .putInt("str", str)
            .putInt("agi", agi)
            .putInt("vit", vit)
            .putInt("intel", intel)
            .putString("hunterName", hunterName)
            .putString("avatarUri", avatarUri)
            .putString("language", language)
            .commit();
    }

    String rank() {
        if (level >= 50) return "S";
        if (level >= 30) return "A";
        if (level >= 20) return "B";
        if (level >= 10) return "C";
        if (level >= 5) return "D";
        return "E";
    }

    GradientDrawable box(int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(5);
        bg.setStroke(0, Color.TRANSPARENT);
        return bg;
    }

    TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(10, 10, 10, 10);
        t.setTypeface(Typeface.create("sans-serif-condensed", Typeface.NORMAL));
        return t;
    }

    void heading(String value) {
        TextView t = text(value, 19, BLUE);
        t.setTypeface(null, Typeface.BOLD);
        page.addView(t);
    }

    void space(int h) {
        TextView v = new TextView(this);
        page.addView(v,
            new LinearLayout.LayoutParams(-1,h));
    }

    EditText input(String hint, String type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextColor(Color.WHITE);
        e.setHintTextColor(Color.GRAY);
        e.setSingleLine(true);
        e.setTextSize(14);
        e.setInputType(
            android.text.InputType.TYPE_CLASS_NUMBER |
            (type.equals("decimal")
                ? android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                : 0)
        );
        e.setPadding(12,5,12,5);
        e.setBackground(box(
            Color.rgb(12,25,45)
        ));
        return e;
    }

    // Audio cues ringan berbasis ToneGenerator: tidak membutuhkan file audio tambahan.
    private void playSystemCue(boolean promotion) {
        if (!save.getBoolean("system_sound_enabled", true)) return;
        try {
            if (systemTone == null) systemTone = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 60);
            if (promotion) {
                systemTone.startTone(ToneGenerator.TONE_PROP_ACK, 260);
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    if (!isFinishing() && !isDestroyed() && systemTone != null) {
                        try { systemTone.startTone(ToneGenerator.TONE_PROP_BEEP2, 220); } catch (Exception ignored) { }
                    }
                }, 190);
            } else {
                systemTone.startTone(ToneGenerator.TONE_PROP_BEEP, 130);
            }
        } catch (Exception ignored) { }
    }

    // Kebutuhan EXP meningkat setiap level: 100, 200, 300, 400, ...
    int expRequiredForLevel() {
        return Math.max(100, level * 100);
    }

    // Claim marker, EXP, level, status points and history are committed in
    // ONE SharedPreferences transaction. A crash cannot consume a claim while
    // losing its reward (or grant the reward twice).
    synchronized boolean claimQuestRewardOnce(String claimKey, int amount, String historyEntry) {
        return claimQuestRewardOnce(claimKey, amount, historyEntry, null, null);
    }

    // Optional jogging history and route are committed in the SAME transaction
    // as the claim marker and EXP, so a crash cannot split these records.
    synchronized boolean claimQuestRewardOnce(String claimKey, int amount, String historyEntry,
                                               String joggingHistoryEntry, String route) {
        if (amount <= 0 || claimKey == null || claimKey.trim().isEmpty() || save.getBoolean(claimKey, false)) return false;

        // Use long intermediates for every progression calculation. At level 999,
        // excess EXP is retained (within the SharedPreferences int storage limit).
        int nextLevel = Math.max(1, Math.min(999, level));
        long pendingExp = (long) Math.max(0, exp) + (long) amount;
        long totalWithReward = (long) Math.max(0, totalExp) + (long) amount;
        int nextTotal = (int) Math.min(Integer.MAX_VALUE, totalWithReward);
        int gainedLevels = 0;
        while (nextLevel < 999) {
            long required = Math.max(100L, (long) nextLevel * 100L);
            if (pendingExp < required) break;
            pendingExp -= required;
            nextLevel++;
            gainedLevels++;
        }
        int nextExp = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, pendingExp));
        long pointsWithReward = (long) Math.max(0, save.getInt("availablePoints", 0)) + gainedLevels;
        int nextPoints = (int) Math.min(Integer.MAX_VALUE, pointsWithReward);

        SharedPreferences.Editor editor = save.edit()
            .putBoolean(claimKey, true)
            .putInt("level", nextLevel)
            .putInt("exp", nextExp)
            .putInt("totalExp", nextTotal);
        if (gainedLevels > 0) editor.putInt("availablePoints", nextPoints);
        if (historyEntry != null && !historyEntry.isEmpty()) {
            editor.putString("history", historyEntry + " +" + amount + " EXP\n" + save.getString("history", ""));
        }
        if (joggingHistoryEntry != null && route != null) {
            editor.putString("jog_history", joggingHistoryEntry + "\n" + save.getString("jog_history", ""))
                  .putString("last_jog_route", route);
        }
        if (!editor.commit()) {
            Toast.makeText(this, tr("Hadiah belum tersimpan. Coba lagi.", "Reward could not be saved. Please try again."), Toast.LENGTH_LONG).show();
            return false;
        }

        int oldLevel = level;
        level = nextLevel;
        exp = nextExp;
        totalExp = nextTotal;
        if (level > oldLevel) showLevelUpDialog(oldLevel);
        else playSystemCue(false);
        return true;
    }

    // Legacy/non-claim progression entry point uses the same bounded arithmetic
    // and persists level, EXP, total EXP and earned status points together.
    synchronized void addEXP(int amount) {
        if (amount <= 0) return;
        int oldLevel = Math.max(1, Math.min(999, level));
        int nextLevel = oldLevel;
        long pendingExp = (long) Math.max(0, exp) + (long) amount;
        long totalWithReward = (long) Math.max(0, totalExp) + (long) amount;
        int nextTotal = (int) Math.min(Integer.MAX_VALUE, totalWithReward);
        int pointsGained = 0;
        while (nextLevel < 999) {
            long required = Math.max(100L, (long) nextLevel * 100L);
            if (pendingExp < required) break;
            pendingExp -= required;
            nextLevel++;
            pointsGained++;
        }
        int nextExp = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, pendingExp));
        int currentPoints = Math.max(0, save.getInt("availablePoints", 0));
        int nextPoints = (int) Math.min(Integer.MAX_VALUE, (long) currentPoints + pointsGained);
        SharedPreferences.Editor editor = save.edit()
            .putInt("level", nextLevel)
            .putInt("exp", nextExp)
            .putInt("totalExp", nextTotal);
        if (pointsGained > 0) editor.putInt("availablePoints", nextPoints);
        if (!editor.commit()) return;
        level = nextLevel;
        exp = nextExp;
        totalExp = nextTotal;
        if (level > oldLevel) showLevelUpDialog(oldLevel);
        else playSystemCue(false);
    }

    String rankForLevel(int value) {
        if (value >= 50) return "S";
        if (value >= 30) return "A";
        if (value >= 20) return "B";
        if (value >= 10) return "C";
        if (value >= 5) return "D";
        return "E";
    }

    void showLevelUpDialog(int oldLevel) {
        final String oldRank = rankForLevel(oldLevel);
        final String newRank = rankForLevel(level);
        final boolean rankChanged = !oldRank.equals(newRank);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(22, 24, 22, 20);
        GradientDrawable frame = new GradientDrawable();
        frame.setColor(Color.rgb(4, 17, 38));
        frame.setCornerRadius(14);
        frame.setStroke(2, Color.rgb(0, 190, 255));
        panel.setBackground(frame);

        TextView emblem = text("✦", 48, Color.rgb(70, 205, 255));
        emblem.setGravity(Gravity.CENTER);
        TextView headline = text(tr("LEVEL NAIK", "LEVEL UP"), 25, Color.WHITE);
        headline.setTypeface(null, Typeface.BOLD);
        headline.setGravity(Gravity.CENTER);
        TextView levels = text("LV. " + oldLevel + "   ➜   LV. " + level, 21, Color.rgb(80, 210, 255));
        levels.setTypeface(null, Typeface.BOLD);
        levels.setGravity(Gravity.CENTER);
        TextView rankLine = text(tr("RANK HUNTER : ", "HUNTER RANK: ") + oldRank + "  ➜  " + newRank,
            17, rankChanged ? Color.rgb(255, 205, 90) : Color.LTGRAY);
        rankLine.setGravity(Gravity.CENTER);
        TextView points = text(tr("Kamu memperoleh ", "You earned ") + (level - oldLevel) +
            tr(" POIN STATUS", " STATUS POINTS"), 15, Color.WHITE);
        points.setGravity(Gravity.CENTER);
        panel.addView(emblem); panel.addView(headline); panel.addView(levels);
        panel.addView(rankLine); panel.addView(points);
        if (rankChanged) {
            TextView promotion = text(tr("◆ PROMOSI RANK BERHASIL ◆", "◆ HUNTER RANK PROMOTED ◆"), 14, Color.rgb(255, 205, 90));
            promotion.setGravity(Gravity.CENTER);
            panel.addView(promotion);
        }
        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("✦ SYSTEM NOTIFICATION ✦")
            .setView(panel)
            .setPositiveButton(tr("LANJUTKAN", "CONTINUE"), (d, w) -> buildUI())
            .setCancelable(false)
            .create();
        final android.animation.ValueAnimator pulse = android.animation.ValueAnimator.ofFloat(0.72f, 1.0f);
        pulse.setDuration(850);
        pulse.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        pulse.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        pulse.addUpdateListener(a -> {
            float scale = (Float) a.getAnimatedValue();
            emblem.setScaleX(scale); emblem.setScaleY(scale);
            emblem.setAlpha(0.65f + 0.35f * scale);
        });
        dialog.setOnShowListener(v -> {
            pulse.start();
            if (rankChanged) playSystemCue(true);
        });
        dialog.setOnDismissListener(v -> pulse.cancel());
        dialog.show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            boolean granted = false;
            for (int result : grantResults) if (result == PackageManager.PERMISSION_GRANTED) granted = true;
            if (granted) {
                startJogging();
                buildUI();
            } else {
                showSystemPopup(tr("IZIN LOKASI DITOLAK", "LOCATION PERMISSION DENIED"),
                    tr("Izin lokasi diperlukan untuk merekam rute jogging.", "Location permission is required to record your jogging route."));
            }
        } else if (requestCode == PRAYER_LOCATION_PERMISSION_REQUEST) {
            boolean granted = false;
            for (int result : grantResults) if (result == PackageManager.PERMISSION_GRANTED) granted = true;
            if (granted) loadPrayerTimes();
            else if (prayerTimesView != null) prayerTimesView.setText(tr("Izin lokasi ditolak. Aktifkan izin lokasi untuk menghitung jadwal.", "Location permission denied. Allow location access to calculate the schedule."));
        } else if (requestCode == NOTIFICATION_PERMISSION_REQUEST) {
            boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            Toast.makeText(this, granted ? tr("Notifikasi Hunter System aktif.", "Hunter System notifications enabled.") : tr("Izin notifikasi ditolak. Pengingat tidak dapat tampil di luar aplikasi.", "Notification permission denied. Off-app reminders cannot be shown."), Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onResume() {
        super.onResume();
        activityResumed = true;
        if (clockView != null) {
            clockHandler.removeCallbacks(clockTick);
            clockHandler.post(clockTick);
        }
        if (joggingMap != null) {
            try { joggingMap.onResume(); } catch (Exception ignored) { }
        }
    }

    @Override protected void onPause() {
        activityResumed = false;
        clockHandler.removeCallbacks(clockTick);
        if (joggingMap != null) {
            try { joggingMap.onPause(); } catch (Exception ignored) { }
        }
        super.onPause();
    }

    @Override protected void onDestroy() {
        if (systemTone != null) {
            try { systemTone.release(); } catch (Exception ignored) { }
            systemTone = null;
        }
        if (joggingPoints.size() > 0) saveJoggingDraft();
        clockHandler.removeCallbacks(clockTick);
        try { unregisterReceiver(jogReceiver); } catch (IllegalArgumentException ignored) { }
        if (npcVoice != null) npcVoice.shutdown();
        if (joggingMap != null) joggingMap.destroy();
        super.onDestroy();
    }

    String realTimeLabel() {
        Locale id = new Locale("id", "ID");
        SimpleDateFormat fmt = new SimpleDateFormat("EEEE, d MMMM yyyy", id);
        SimpleDateFormat time = new SimpleDateFormat("HH:mm:ss", id);
        TimeZone zone = hunterTimeZone();
        fmt.setTimeZone(zone);
        time.setTimeZone(zone);
        Date now = new Date();
        return "● " + time.format(now) + "\n" +
            fmt.format(now) + "\nZona waktu: WIT (" + zone.getID() + ")";
    }

    void addClockCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(14, 10, 14, 10);
        card.setBackground(box(Color.rgb(10, 25, 50)));
        clockView = text(realTimeLabel(), 16, Color.WHITE);
        clockView.setGravity(Gravity.CENTER);
        clockView.setTypeface(null, Typeface.BOLD);
        card.addView(clockView);
        page.addView(card);
    }

    // ===== SOLO LEVELING V2 : FULL PAGE VISUAL REBUILD =====
    private void navigateMenu(String destination) {
        if (destination == null || destination.equals(currentMenu)) return;
        menuHistory.add(currentMenu);
        currentMenu = destination;
        buildUI();
    }

    private void goBackMenu() {
        if (!menuHistory.isEmpty()) {
            currentMenu = menuHistory.remove(menuHistory.size() - 1);
        } else {
            currentMenu = "SYSTEM";
        }
        buildUI();
    }

    @Override
    public void onBackPressed() {
        if (!"SYSTEM".equals(currentMenu) || !menuHistory.isEmpty()) {
            goBackMenu();
        } else {
            super.onBackPressed();
        }
    }

    void buildUI() {
        final int ink = Color.rgb(1, 5, 16);
        final int muted = Color.rgb(132, 170, 205);

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable shellBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.rgb(1, 4, 13), Color.rgb(2, 10, 25), Color.rgb(0, 2, 9)});
        shell.setBackground(shellBg);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setBackgroundColor(ink);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(13), dp(12), dp(13), dp(18));
        root.setBackgroundColor(ink);
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));

        // Futuristic title plate, consistent with every screen in the reference.
        HoloFrameLayout brandPlate = new HoloFrameLayout(this);
        brandPlate.setGravity(Gravity.CENTER);
        brandPlate.setPadding(dp(10), dp(12), dp(10), dp(12));
        TextView brand = text("S O L O   L E V E L I N G", 22, Color.WHITE);
        brand.setGravity(Gravity.CENTER);
        brand.setTypeface(Typeface.create("serif", Typeface.BOLD_ITALIC));
        brand.setShadowLayer(9, 0, 0, BLUE);
        brandPlate.addView(brand);
        TextView subtitle = text("H U N T E R   S Y S T E M", 9, Color.rgb(151, 213, 255));
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setLetterSpacing(0.24f);
        brandPlate.addView(subtitle);
        root.addView(brandPlate, new LinearLayout.LayoutParams(-1, -2));
        spaceOn(root, 10);

        // Page title with a clear back affordance on all inner screens.
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.setPadding(dp(5), dp(5), dp(5), dp(9));
        if (!"SYSTEM".equals(currentMenu)) {
            TextView back = text("‹", 34, Color.rgb(155, 220, 255));
            back.setGravity(Gravity.CENTER);
            titleRow.addView(back, new LinearLayout.LayoutParams(dp(42), dp(42)));
            back.setOnClickListener(v -> goBackMenu());
        }
        String pageTitle = "SYSTEM".equals(currentMenu) ? tr("BERANDA", "HOME")
            : "TRAINING".equals(currentMenu) ? tr("LATIHAN (PPL)", "TRAINING (PPL)")
            : "QUEST".equals(currentMenu) ? tr("MISI HARIAN", "DAILY QUEST")
            : "ANALYTICS".equals(currentMenu) ? tr("STATISTIK", "STATISTICS")
            : "INVENTORY".equals(currentMenu) ? "INVENTORY"
            : currentMenu.equals("SETTINGS") ? tr("PENGATURAN", "SETTINGS")
            : currentMenu.equals("STATUS") ? "STATUS" : currentMenu;
        TextView title = text(pageTitle, 19, Color.WHITE);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        title.setLetterSpacing(0.08f);
        title.setShadowLayer(9, 0, 0, BLUE);
        titleRow.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView online = text("●", 13, Color.rgb(75, 230, 190));
        titleRow.addView(online);
        root.addView(titleRow);

        // Home identity card mirrors the compact Hunter profile in the mockup.
        if ("SYSTEM".equals(currentMenu)) {
            HoloFrameLayout identity = new HoloFrameLayout(this);
            identity.setPadding(dp(13), dp(11), dp(13), dp(11));
            identity.setOrientation(LinearLayout.HORIZONTAL);
            TextView emblem = text("✧", 42, BLUE);
            emblem.setGravity(Gravity.CENTER);
            emblem.setShadowLayer(18, 0, 0, BLUE);
            identity.addView(emblem, new LinearLayout.LayoutParams(dp(58), dp(62)));
            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            TextView hunter = text(hunterName, 16, Color.WHITE);
            hunter.setTypeface(null, Typeface.BOLD);
            info.addView(hunter);
            info.addView(text("Lv. " + level + "  |  Rank " + rank(), 11, muted));
            info.addView(text("EXP  " + exp + " / " + expRequiredForLevel(), 10, Color.rgb(132, 218, 255)));
            identity.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
            TextView edit = text("✎", 20, Color.WHITE);
            edit.setGravity(Gravity.CENTER);
            identity.addView(edit, new LinearLayout.LayoutParams(dp(32), -1));
            root.addView(identity, new LinearLayout.LayoutParams(-1, -2));
            spaceOn(root, 12);

            TextView menuHeading = text(tr("MENU HUNTER", "HUNTER MENU"), 12, Color.rgb(140, 213, 255));
            menuHeading.setTypeface(null, Typeface.BOLD);
            menuHeading.setLetterSpacing(0.12f);
            root.addView(menuHeading);
            spaceOn(root, 5);
            addHomeMenuGrid(root);
            spaceOn(root, 10);
        }

        // Each feature keeps its existing business logic; this shell standardizes its visual frame.
        HoloFrameLayout contentFrame = new HoloFrameLayout(this);
        contentFrame.setPadding(dp(8), dp(9), dp(8), dp(9));
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(2), dp(2), dp(2), dp(2));
        contentFrame.addView(page, new LinearLayout.LayoutParams(-1, -2));
        root.addView(contentFrame, new LinearLayout.LayoutParams(-1, -2));
        showMenuContent();

        TextView footer = text("HUNTER SYSTEM  //  REAL LIFE LEVELING", 8, muted);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(12), 0, dp(4));
        root.addView(footer);

        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        // Persistent bottom navigation; More opens secondary destinations.
        LinearLayout dock = new LinearLayout(this);
        dock.setGravity(Gravity.CENTER);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setPadding(dp(5), dp(7), dp(5), dp(7));
        dock.setBackgroundColor(Color.rgb(2, 8, 19));
        String[] labels = {"⌂\n" + tr("HOME", "HOME"), "▤\n" + tr("MISI", "QUEST"),
            "⚔\n" + tr("LATIHAN", "TRAIN"), "⌖\nJOG", "•••\n" + tr("LAINNYA", "MORE")};
        String[] keys = {"SYSTEM", "QUEST", "TRAINING", "JOGGING", "MORE"};
        for (int i = 0; i < keys.length; i++) {
            final String key = keys[i];
            boolean selected = currentMenu.equals(key);
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(2), dp(4), dp(2), dp(3));
            TextView label = text(labels[i], 9, selected ? Color.WHITE : muted);
            label.setGravity(Gravity.CENTER);
            label.setLineSpacing(0, 0.92f);
            if (selected) label.setShadowLayer(10, 0, 0, BLUE);
            item.addView(label);
            if (selected) {
                View indicator = new View(this);
                indicator.setBackgroundColor(BLUE);
                LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(dp(24), dp(2));
                ip.topMargin = dp(3);
                item.addView(indicator, ip);
            }
            dock.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
            item.setOnClickListener(v -> {
                if ("MORE".equals(key)) {
                    String[] names = {tr("Status", "Status"), tr("Inventory", "Inventory"),
                        tr("Statistik", "Analytics"), tr("Prayer Quest", "Prayer Quest"),
                        tr("Prestasi", "Achievements"), tr("Tentang", "About"), tr("Pengaturan", "Settings")};
                    String[] destinations = {"STATUS", "INVENTORY", "ANALYTICS", "PRAYER", "ACHIEVEMENTS", "ABOUT", "SETTINGS"};
                    new AlertDialog.Builder(this).setTitle(tr("MENU HUNTER", "HUNTER MENU"))
                        .setItems(names, (dialog, which) -> { navigateMenu(destinations[which]); }).show();
                } else {
                    navigateMenu(key);
                }
            });
        }
        shell.addView(dock, new LinearLayout.LayoutParams(-1, -2));
        setContentView(shell);
    }

    // Home launcher grid inspired by the supplied multi-screen Hunter System reference.
    void addHomeMenuGrid(LinearLayout root) {
        String[] labels = {
            "▥\nSTATUS", "▤\nMISI / QUEST", "⚔\nLATIHAN", "▣\nINVENTORY",
            "⌖\nJOGGING", "◷\nSTATISTIK", "✦\nPRAYER QUEST", "🏆\nPRESTASI",
            "ⓘ\nTENTANG", "⚙\nPENGATURAN"
        };
        String[] keys = {"STATUS", "QUEST", "TRAINING", "INVENTORY", "JOGGING", "ANALYTICS", "PRAYER", "ACHIEVEMENTS", "ABOUT", "SETTINGS"};
        for (int i = 0; i < keys.length; i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int j = i; j < Math.min(i + 2, keys.length); j++) {
                final String key = keys[j];
                HoloFrameLayout tile = new HoloFrameLayout(this);
                tile.setGravity(Gravity.CENTER);
                tile.setPadding(dp(8), dp(13), dp(8), dp(13));
                TextView title = text(labels[j], 13, Color.WHITE);
                title.setGravity(Gravity.CENTER);
                title.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
                title.setLineSpacing(dp(4), 1f);
                title.setShadowLayer(9, 0, 0, BLUE);
                tile.addView(title, new LinearLayout.LayoutParams(-1, -2));
                LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, dp(76), 1f);
                tp.setMargins(dp(4), dp(4), dp(4), dp(4));
                row.addView(tile, tp);
                tile.setOnClickListener(v -> navigateMenu(key));
                tile.setOnTouchListener((v, event) -> {
                    if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                        v.animate().scaleX(.96f).scaleY(.96f).setDuration(75).start();
                    } else if (event.getAction() == android.view.MotionEvent.ACTION_UP || event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(110).start();
                    }
                    return false;
                });
            }
            root.addView(row, new LinearLayout.LayoutParams(-1, -2));
        }
    }

    View statTile(String label, String value) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        TextView valueView = text(value, 17, Color.WHITE);
        valueView.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        tile.addView(valueView);
        TextView labelView = text(label, 8, Color.rgb(111, 159, 193));
        labelView.setLetterSpacing(0.08f);
        tile.addView(labelView);
        return tile;
    }

    void showMoreSystemPages() {
        String[] labels = {
            tr("STATUS HUNTER", "HUNTER STATUS"), tr("INVENTORI", "INVENTORY"),
            tr("DOA & WAKTU", "PRAYER & TIME"), tr("STATISTIK", "ANALYTICS"),
            tr("PRESTASI", "ACHIEVEMENTS"), tr("TENTANG", "ABOUT"), tr("PENGATURAN", "SETTINGS")
        };
        String[] keys = {"STATUS", "INVENTORY", "PRAYER", "ANALYTICS", "ACHIEVEMENTS", "ABOUT", "SETTINGS"};
        new AlertDialog.Builder(this)
            .setTitle(tr("SEMUA MENU SISTEM", "ALL SYSTEM PAGES"))
            .setItems(labels, (dialog, which) -> { navigateMenu(keys[which]); })
            .setNegativeButton(tr("TUTUP", "CLOSE"), null)
            .show();
    }

    int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    void spaceOn(LinearLayout target, int height) {
        View spacer = new View(this);
        target.addView(spacer, new LinearLayout.LayoutParams(1, height));
    }

    Button holoButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setTextSize(13);
        b.setMinHeight(dp(46));
        b.setAllCaps(false);
        b.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        GradientDrawable buttonBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.rgb(8, 53, 91), Color.rgb(2, 15, 37)});
        buttonBg.setCornerRadius(dp(5)); buttonBg.setStroke(dp(1), Color.rgb(0, 170, 255));
        b.setBackground(buttonBg);
        b.setPadding(4, 2, 4, 2);
        b.setShadowLayer(10, 0, 0, BLUE);
        return b;
    }

    // V2 page identity: cinematic title plate plus compact live Hunter metrics.
    void addV2PageHero(String eyebrow, String headline, String detail, String metricA, String metricB, String metricC) {
        HoloFrameLayout hero = new HoloFrameLayout(this);
        hero.setPadding(dp(15), dp(14), dp(15), dp(13));
        hero.setBackground(v2PlateBackground());
        TextView over = text("✦  " + eyebrow.toUpperCase(Locale.ROOT) + "  //  SYSTEM ONLINE", 9, Color.rgb(104, 205, 255));
        over.setLetterSpacing(0.16f);
        over.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        hero.addView(over);
        TextView title = text(headline, 22, Color.WHITE);
        title.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        title.setShadowLayer(13, 0, 0, Color.rgb(0, 145, 255));
        title.setPadding(0, dp(4), 0, dp(2));
        hero.addView(title);
        TextView sub = text(detail, 11, Color.rgb(171, 207, 235));
        hero.addView(sub);
        View divider = new View(this); divider.setBackgroundColor(Color.rgb(0, 142, 220));
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, dp(1)); dl.setMargins(0, dp(9), 0, dp(8)); hero.addView(divider, dl);
        LinearLayout metrics = new LinearLayout(this); metrics.setOrientation(LinearLayout.HORIZONTAL);
        String[] values = {metricA, metricB, metricC};
        for (String value : values) {
            TextView cell = text(value, 10, Color.WHITE); cell.setGravity(Gravity.CENTER);
            cell.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            GradientDrawable cellBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Color.rgb(8, 42, 76), Color.rgb(2, 12, 29)});
            cellBg.setCornerRadius(dp(3)); cellBg.setStroke(0, Color.TRANSPARENT); cell.setBackground(cellBg);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, dp(38), 1f); cp.setMargins(dp(2), 0, dp(2), 0); metrics.addView(cell, cp);
        }
        hero.addView(metrics);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2); hp.setMargins(0, 0, 0, dp(10));
        page.addView(hero, hp);
        if (!isReducedMotionEnabled()) {
            hero.setAlpha(0.82f); hero.animate().alpha(1f).setDuration(motionDuration(420)).start();
        }
    }

    GradientDrawable v2PlateBackground() {
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.rgb(3, 16, 34), Color.rgb(1, 5, 16), Color.rgb(2, 12, 27)});
        bg.setCornerRadius(dp(3));
        bg.setStroke(0, Color.TRANSPARENT);
        return bg;
    }

    HoloFrameLayout panel(String title) {
        HoloFrameLayout frame = new HoloFrameLayout(this);
        frame.setPadding(dp(14), dp(14), dp(14), dp(14));
        frame.setBackgroundColor(Color.TRANSPARENT);
        if (title != null && !title.isEmpty()) {
            TextView heading = text(title.toUpperCase(Locale.ROOT), 16, Color.rgb(125, 205, 255));
            heading.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            heading.setLetterSpacing(0.07f);
            heading.setGravity(Gravity.CENTER);
            heading.setShadowLayer(5, 0, 0, Color.rgb(0, 105, 220));
            frame.addView(heading);
            View line = new View(this);
            line.setBackgroundColor(Color.rgb(0, 115, 190));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 1);
            lp.setMargins(4, 3, 4, 8);
            frame.addView(line, lp);
        }
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
        fp.setMargins(0, 5, 0, 10);
        page.addView(frame, fp);
        return frame;
    }

    void addPanelText(LinearLayout target, String value, int size, int color) {
        TextView t = text(value, size, color);
        target.addView(t);
    }

    void showMenuContent() {
        switch (currentMenu) {
            case "STATUS": showStatusMenu(); break;
            case "QUEST": showQuestMenu(); break;
            case "TRAINING": showTrainingMenu(); break;
            case "INVENTORY": showInventoryMenu(); break;
            case "JOGGING": showJoggingMenu(); break;
            case "PRAYER": showPrayerMenu(); break;
            case "ANALYTICS": showAnalyticsMenu(); break;
            case "ACHIEVEMENTS": showAchievementsMenu(); break;
            case "ABOUT": showAboutMenu(); break;
            case "SETTINGS": showSettingsMenu(); break;
            default: showSystemMenu(); break;
        }
    }

    String tr(String id, String en) { return language.equals("id") ? id : en; }

    // Preferensi performa: hormati pilihan pengguna dan Battery Saver Android.
    private boolean isReducedMotionEnabled() {
        boolean deviceSaver = false;
        try {
            android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);
            deviceSaver = pm != null && android.os.Build.VERSION.SDK_INT >= 21 && pm.isPowerSaveMode();
        } catch (Exception ignored) { }
        return save.getBoolean("reduce_motion", false) ||
               save.getBoolean("hunter_battery_saver", false) || deviceSaver;
    }

    private long motionDuration(long normalMs) {
        return isReducedMotionEnabled() ? Math.min(90L, normalMs / 4L) : normalMs;
    }

    void showSettingsMenu() {
        addV2PageHero("Hunter Configuration", tr("PENGATURAN SISTEM", "SYSTEM SETTINGS"), tr("Kendali antarmuka dan protokol perangkat", "Interface controls and device protocols"), "LANG  " + (language.equals("id") ? "ID" : "EN"), "ALARM  " + (save.getBoolean("quest_reminders_enabled", true) ? "ON" : "OFF"), "THEME  BLUE");
        HoloFrameLayout p = panel(tr("PENGATURAN SISTEM", "SYSTEM SETTINGS"));
        addPanelText(p, tr("Pilih satu bahasa untuk seluruh antarmuka. Pilihan akan disimpan.", "Choose one language for the entire interface. Your choice will be saved."), 14, Color.WHITE);
        HoloFrameLayout feedbackPanel = panel(tr("EFEK SISTEM", "SYSTEM FEEDBACK"));
        addPanelText(feedbackPanel, tr("Atur suara dan getaran tanpa memengaruhi alarm quest.", "Control sound and vibration independently from quest alarms."), 12, Color.WHITE);
        CheckBox soundToggle = new CheckBox(this);
        soundToggle.setText(tr("Suara efek sistem", "System sound effects"));
        soundToggle.setTextColor(Color.WHITE);
        soundToggle.setButtonTintList(android.content.res.ColorStateList.valueOf(BLUE));
        soundToggle.setChecked(save.getBoolean("system_sound_enabled", true));
        soundToggle.setOnCheckedChangeListener((button, checked) -> {
            save.edit().putBoolean("system_sound_enabled", checked).apply();
            Toast.makeText(this, tr(checked ? "Suara sistem aktif" : "Suara sistem nonaktif", checked ? "System sounds enabled" : "System sounds disabled"), Toast.LENGTH_SHORT).show();
        });
        feedbackPanel.addView(soundToggle);
        CheckBox hapticToggle = new CheckBox(this);
        hapticToggle.setText(tr("Getaran / haptic feedback", "Vibration / haptic feedback"));
        hapticToggle.setTextColor(Color.WHITE);
        hapticToggle.setButtonTintList(android.content.res.ColorStateList.valueOf(BLUE));
        hapticToggle.setChecked(save.getBoolean("haptic_enabled", true));
        hapticToggle.setOnCheckedChangeListener((button, checked) -> {
            save.edit().putBoolean("haptic_enabled", checked).apply();
            Toast.makeText(this, tr(checked ? "Getaran aktif" : "Getaran nonaktif", checked ? "Haptic feedback enabled" : "Haptic feedback disabled"), Toast.LENGTH_SHORT).show();
        });
        feedbackPanel.addView(hapticToggle);
        p.addView(feedbackPanel);

        HoloFrameLayout performancePanel = panel(tr("PERFORMA & ANIMASI", "PERFORMANCE & ANIMATION"));
        addPanelText(performancePanel, tr("Kurangi gerakan visual dan efek berulang untuk kenyamanan serta menghemat baterai. Battery Saver Android juga otomatis mengurangi sebagian animasi.", "Reduce visual motion and repeated effects for comfort and battery savings. Android Battery Saver also automatically reduces some animations."), 12, Color.WHITE);
        CheckBox motionToggle = new CheckBox(this);
        motionToggle.setText(tr("Kurangi animasi / Reduce Motion", "Reduce motion / simpler transitions"));
        motionToggle.setTextColor(Color.WHITE);
        motionToggle.setButtonTintList(android.content.res.ColorStateList.valueOf(BLUE));
        motionToggle.setChecked(save.getBoolean("reduce_motion", false));
        motionToggle.setOnCheckedChangeListener((button, checked) -> {
            save.edit().putBoolean("reduce_motion", checked).apply();
            Toast.makeText(this, tr(checked ? "Animasi dikurangi" : "Animasi normal", checked ? "Reduced motion enabled" : "Normal animations enabled"), Toast.LENGTH_SHORT).show();
        });
        performancePanel.addView(motionToggle);
        CheckBox saverToggle = new CheckBox(this);
        saverToggle.setText(tr("Mode hemat baterai Hunter", "Hunter battery saver mode"));
        saverToggle.setTextColor(Color.WHITE);
        saverToggle.setButtonTintList(android.content.res.ColorStateList.valueOf(BLUE));
        saverToggle.setChecked(save.getBoolean("hunter_battery_saver", false));
        saverToggle.setOnCheckedChangeListener((button, checked) -> {
            save.edit().putBoolean("hunter_battery_saver", checked).apply();
            Toast.makeText(this, tr(checked ? "Efek visual dikurangi untuk hemat baterai" : "Efek visual normal", checked ? "Visual effects reduced to save battery" : "Normal visual effects restored"), Toast.LENGTH_SHORT).show();
        });
        performancePanel.addView(saverToggle);
        addPanelText(performancePanel, tr("Catatan: mode ini mengurangi durasi transisi dan umpan balik visual; tidak mematikan GPS saat Jogging Quest aktif.", "Note: this mode shortens transitions and visual feedback; it does not disable GPS during an active Jogging Quest."), 11, Color.LTGRAY);
        p.addView(performancePanel);
        Button id = holoButton("🇮🇩  BAHASA INDONESIA");
        Button en = holoButton("🇬🇧  ENGLISH");
        id.setOnClickListener(v -> setLanguage("id"));
        en.setOnClickListener(v -> setLanguage("en"));
        p.addView(id); p.addView(en);
        addPanelText(p, tr("Bahasa aktif: ", "Active language: ") + (language.equals("id") ? "Bahasa Indonesia" : "English"), 13, BLUE);

        HoloFrameLayout reminders = panel(tr("PENGINGAT QUEST DI LUAR APLIKASI", "OFF-APP QUEST REMINDERS"));
        addPanelText(reminders, tr("Notifikasi tetap dapat muncul saat aplikasi ditutup. Jika latihan belum lengkap hingga 23.55 atau tantangan salat belum ditandai 45 menit setelah jadwal, sistem mengirim peringatan kegagalan NPC. Tidak ada pengurangan EXP.", "Notifications can appear while the app is closed. If training is incomplete by 23:55 or a prayer challenge is not checked within 45 minutes after its scheduled time, the NPC failure alert is sent. No EXP is deducted."), 12, Color.WHITE);
        CheckBox prayerToggle = new CheckBox(this);
        prayerToggle.setText(tr("Alarm 5 waktu salat", "Five daily prayer reminders"));
        prayerToggle.setTextColor(Color.WHITE);
        prayerToggle.setButtonTintList(android.content.res.ColorStateList.valueOf(BLUE));
        prayerToggle.setChecked(save.getBoolean("prayer_reminders_enabled", true));
        prayerToggle.setOnCheckedChangeListener((button, checked) -> {
            save.edit().putBoolean("prayer_reminders_enabled", checked).apply();
            if (checked) ReminderScheduler.schedulePrayerReminders(this); else ReminderScheduler.cancelPrayerReminders(this);
            ReminderScheduler.scheduleFailureChecks(this);
            Toast.makeText(this, tr(checked ? "Pengingat salat diaktifkan" : "Pengingat salat dimatikan", checked ? "Prayer reminders enabled" : "Prayer reminders disabled"), Toast.LENGTH_SHORT).show();
        });
        reminders.addView(prayerToggle);
        CheckBox questToggle = new CheckBox(this);
        questToggle.setText(tr("Pengingat Main Quest & Daily Side Quest", "Main Quest & Daily Side Quest reminder"));
        questToggle.setTextColor(Color.WHITE);
        questToggle.setButtonTintList(android.content.res.ColorStateList.valueOf(BLUE));
        questToggle.setChecked(save.getBoolean("quest_reminders_enabled", true));
        questToggle.setOnCheckedChangeListener((button, checked) -> {
            save.edit().putBoolean("quest_reminders_enabled", checked).apply();
            if (checked) ReminderScheduler.scheduleDailyQuestReminder(this); else ReminderScheduler.cancelDailyQuestReminder(this);
            ReminderScheduler.scheduleFailureChecks(this);
        });
        reminders.addView(questToggle);
        Button questTime = holoButton(tr("⏰  ATUR JAM PENGINGAT QUEST", "⏰  SET QUEST REMINDER TIME"));
        questTime.setOnClickListener(v -> {
            int hour = save.getInt("quest_reminder_hour", 18);
            int minute = save.getInt("quest_reminder_minute", 0);
            new TimePickerDialog(this, (view, h, m) -> {
                save.edit().putInt("quest_reminder_hour", h).putInt("quest_reminder_minute", m).apply();
                ReminderScheduler.scheduleDailyQuestReminder(this);
                Toast.makeText(this, String.format(Locale.getDefault(), tr("Pengingat quest: %02d:%02d", "Quest reminder: %02d:%02d"), h, m), Toast.LENGTH_SHORT).show();
            }, hour, minute, true).show();
        });
        reminders.addView(questTime);
        Button permission = holoButton(tr("AKTIFKAN IZIN NOTIFIKASI", "ENABLE NOTIFICATION PERMISSION"));
        permission.setOnClickListener(v -> {
            if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATION_PERMISSION_REQUEST);
            else Toast.makeText(this, tr("Izin notifikasi sudah aktif.", "Notification permission is already enabled."), Toast.LENGTH_SHORT).show();
        });
        reminders.addView(permission);
        p.addView(reminders);

        HoloFrameLayout dataPanel = panel(tr("KELOLA DATA HUNTER", "HUNTER DATA MANAGEMENT"));
        addPanelText(dataPanel,
            tr("Cadangkan progres ke file lalu simpan di Google Drive menggunakan akun Gmail pribadi. Setelah memasang ulang aplikasi, impor file yang sama untuk memulihkan progres.", 
               "Back up your progress to a file and save it in Google Drive using your personal Gmail account. After reinstalling the app, import the same file to restore your progress."),
            12, Color.WHITE);
        Button export = holoButton(tr("☁  CADANGKAN DATA / SIMPAN KE DRIVE", "☁  BACK UP DATA / SAVE TO DRIVE"));
        export.setOnClickListener(v -> exportHunterData());
        dataPanel.addView(export);
        Button restore = holoButton(tr("↻  PULIHKAN DATA DARI DRIVE", "↻  RESTORE DATA FROM DRIVE"));
        restore.setOnClickListener(v -> importHunterData());
        dataPanel.addView(restore);
        addPanelText(dataPanel,
            tr("Catatan: pilih Google Drive pada pemilih file dan gunakan Gmail pribadi. Sinkronisasi otomatis belum aktif; file cadangan perlu diperbarui setelah progres penting.", 
               "Note: choose Google Drive in the file picker and use your personal Gmail. Automatic sync is not enabled; update the backup after important progress."),
            11, Color.LTGRAY);
        p.addView(dataPanel);
    }

    private void exportHunterData() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "SoloLeveling-Hunter-Backup.json");
        startActivityForResult(intent, EXPORT_HUNTER_DATA);
    }

    private void importHunterData() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, IMPORT_HUNTER_DATA);
    }

    private JSONObject createHunterBackup() throws Exception {
        JSONObject root = new JSONObject();
        root.put("app", "Solo Leveling");
        root.put("formatVersion", 1);
        root.put("createdAt", System.currentTimeMillis());
        JSONObject values = new JSONObject();
        for (Map.Entry<String, ?> entry : save.getAll().entrySet()) {
            Object value = entry.getValue();
            if (value instanceof Set) {
                org.json.JSONArray array = new org.json.JSONArray();
                for (Object item : (Set<?>) value) array.put(String.valueOf(item));
                values.put(entry.getKey(), new JSONObject().put("type", "set").put("value", array));
            } else if (value instanceof Boolean) {
                values.put(entry.getKey(), new JSONObject().put("type", "boolean").put("value", value));
            } else if (value instanceof Integer) {
                values.put(entry.getKey(), new JSONObject().put("type", "int").put("value", value));
            } else if (value instanceof Long) {
                values.put(entry.getKey(), new JSONObject().put("type", "long").put("value", value));
            } else if (value instanceof Float) {
                values.put(entry.getKey(), new JSONObject().put("type", "float").put("value", value));
            } else if (value instanceof String) {
                values.put(entry.getKey(), new JSONObject().put("type", "string").put("value", value));
            }
        }
        root.put("preferences", values);
        return root;
    }

    private void restoreHunterBackup(Uri uri) {
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(getContentResolver().openInputStream(uri), "UTF-8"));
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
            reader.close();
            JSONObject root = new JSONObject(body.toString());
            if (!"Solo Leveling".equals(root.optString("app")) || root.optInt("formatVersion", 0) != 1)
                throw new Exception("Invalid backup format");
            JSONObject values = root.getJSONObject("preferences");
            SharedPreferences.Editor editor = save.edit().clear();
            java.util.Iterator<String> keys = values.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                JSONObject item = values.getJSONObject(key);
                String type = item.getString("type");
                Object value = item.get("value");
                if ("boolean".equals(type)) editor.putBoolean(key, (Boolean) value);
                else if ("int".equals(type)) editor.putInt(key, ((Number) value).intValue());
                else if ("long".equals(type)) editor.putLong(key, ((Number) value).longValue());
                else if ("float".equals(type)) editor.putFloat(key, ((Number) value).floatValue());
                else if ("string".equals(type)) editor.putString(key, String.valueOf(value));
                else if ("set".equals(type)) {
                    java.util.HashSet<String> set = new java.util.HashSet<>();
                    org.json.JSONArray array = (org.json.JSONArray) value;
                    for (int n = 0; n < array.length(); n++) set.add(array.getString(n));
                    editor.putStringSet(key, set);
                }
            }
            editor.commit();
            loadData();
            Toast.makeText(this, tr("Data Hunter berhasil dipulihkan. Aplikasi akan dimuat ulang.", "Hunter data restored. The app will reload."), Toast.LENGTH_LONG).show();
            menuHistory.clear();
            currentMenu = "SYSTEM";
            buildUI();
        } catch (Exception e) {
            Toast.makeText(this, tr("File cadangan tidak valid atau tidak dapat dibaca.", "Backup file is invalid or cannot be read."), Toast.LENGTH_LONG).show();
        }
    }

    void setLanguage(String value) {
        language = value;
        save.edit().putString("language", value).apply();
        buildUI();
        Toast.makeText(this, value.equals("id") ? "Bahasa Indonesia aktif" : "English enabled", Toast.LENGTH_SHORT).show();
    }

    void showPrayerMenu() {
        addV2PageHero("Special Side Quest", tr("PRAYER QUEST", "PRAYER QUEST"), tr("Tantangan harian dan jadwal waktu salat", "Daily challenges and prayer schedule"), "5  DAILY", "EXP  +20", "WIT  TIME");
        HoloFrameLayout p = panel(tr("SPECIAL SIDE QUEST / TANTANGAN SALAT", "SPECIAL SIDE QUEST / PRAYER CHALLENGE"));
        addPanelText(p, tr("Jadwal salat harian dihitung berdasarkan koordinat lokasi perangkat. Setiap tantangan memberi +20 EXP satu kali per hari.", "Daily prayer times are calculated from your device location. Each challenge grants +20 EXP once per day."), 13, Color.WHITE);
        prayerTimesView = text(tr("Tekan PERBARUI JADWAL untuk mengambil waktu salat berdasarkan lokasi.", "Tap REFRESH SCHEDULE to retrieve prayer times for your location."), 13, Color.WHITE);
        prayerTimesView.setPadding(12, 12, 12, 12);
        prayerTimesView.setBackground(box(Color.rgb(5,24,48)));
        p.addView(prayerTimesView);
        Button refresh = holoButton(tr("⌖  PERBARUI JADWAL", "⌖  REFRESH SCHEDULE"));
        refresh.setOnClickListener(v -> {
            if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION}, PRAYER_LOCATION_PERMISSION_REQUEST);
            } else loadPrayerTimes();
        });
        p.addView(refresh);
        String[] names = language.equals("id") ? new String[]{"Subuh", "Dzuhur", "Ashar", "Maghrib", "Isya"} : new String[]{"Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"};
        String[] keys = {"fajr", "dhuhr", "asr", "maghrib", "isha"};
        for (int i=0;i<names.length;i++) {
            final String key = "prayer_"+keys[i]+"_"+date();
            CheckBox cb = new CheckBox(this);
            cb.setText(names[i] + "  •  +20 EXP"); cb.setTextColor(Color.WHITE);
            cb.setButtonTintList(android.content.res.ColorStateList.valueOf(BLUE));
            boolean done = save.getBoolean(key,false); cb.setChecked(done); cb.setEnabled(!done);
            final String prayerName = names[i];
            cb.setOnCheckedChangeListener((b, checked) -> {
                if (checked && claimQuestRewardOnce(key, 20, "PRAYER QUEST: " + prayerName)) buildUI();
                else if (!save.getBoolean(key, false)) cb.setChecked(false);
            });
            p.addView(cb);
        }
        addPanelText(p, tr("Catatan: jadwal mengikuti metode perhitungan Kementerian Agama RI. Klaim salat tetap dilakukan manual setelah selesai salat.", "Note: schedule uses the Indonesian Ministry of Religious Affairs calculation method. Prayer completion is still checked manually."), 11, Color.LTGRAY);
        String cached = save.getString("prayer_times_"+date(), "");
        if (!cached.isEmpty()) prayerTimesView.setText(cached);
        if (save.getBoolean("prayer_reminders_enabled", true)) ReminderScheduler.schedulePrayerReminders(this);
    }

    void loadPrayerTimes() {
        if (prayerTimesView != null) prayerTimesView.setText(tr("Mengambil koordinat dan jadwal salat...", "Getting location and prayer schedule..."));
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                Location loc = null;
                if (locationManager != null) {
                    if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) loc = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                    if (loc == null && checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) loc = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                }
                if (loc == null) throw new Exception("NO_LOCATION");
                SimpleDateFormat prayerDateFormat = new SimpleDateFormat("dd-MM-yyyy", Locale.US);
                prayerDateFormat.setTimeZone(hunterTimeZone());
                String today = prayerDateFormat.format(new Date());
                String url = "https://api.aladhan.com/v1/timings/" + today + "?latitude=" + loc.getLatitude() + "&longitude=" + loc.getLongitude() + "&method=20";
                connection = (HttpURLConnection) new URL(url).openConnection();
                connection.setRequestMethod("GET"); connection.setConnectTimeout(10000); connection.setReadTimeout(10000);
                BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), "UTF-8"));
                StringBuilder body = new StringBuilder(); String line;
                while ((line = reader.readLine()) != null) body.append(line);
                reader.close();
                JSONObject timings = new JSONObject(body.toString()).getJSONObject("data").getJSONObject("timings");
                String result = tr("JADWAL SALAT HARI INI\n", "TODAY'S PRAYER TIMES\n") +
                    "Subuh / Fajr      " + cleanPrayerTime(timings.getString("Fajr")) + "\n" +
                    "Dzuhur / Dhuhr  " + cleanPrayerTime(timings.getString("Dhuhr")) + "\n" +
                    "Ashar / Asr       " + cleanPrayerTime(timings.getString("Asr")) + "\n" +
                    "Maghrib             " + cleanPrayerTime(timings.getString("Maghrib")) + "\n" +
                    "Isya / Isha         " + cleanPrayerTime(timings.getString("Isha"));
                save.edit().putString("prayer_times_"+date(), result)
                    .putString("prayer_fajr_time", cleanPrayerTime(timings.getString("Fajr")))
                    .putString("prayer_dhuhr_time", cleanPrayerTime(timings.getString("Dhuhr")))
                    .putString("prayer_asr_time", cleanPrayerTime(timings.getString("Asr")))
                    .putString("prayer_maghrib_time", cleanPrayerTime(timings.getString("Maghrib")))
                    .putString("prayer_isha_time", cleanPrayerTime(timings.getString("Isha"))).apply();
                ReminderScheduler.schedulePrayerReminders(this);
                ReminderScheduler.scheduleFailureChecks(this);
                runOnUiThread(() -> { if (prayerTimesView != null) prayerTimesView.setText(result); });
            } catch (Exception e) {
                String message = "NO_LOCATION".equals(e.getMessage()) ? tr("Lokasi belum tersedia. Aktifkan GPS, lalu coba lagi.", "Location is unavailable. Turn on GPS and try again.") : tr("Jadwal gagal dimuat. Periksa koneksi internet dan coba lagi.", "Could not load prayer times. Check your internet connection and try again.");
                runOnUiThread(() -> { if (prayerTimesView != null) prayerTimesView.setText(message); });
            } finally { if (connection != null) connection.disconnect(); }
        }).start();
    }

    String cleanPrayerTime(String value) {
        return value == null ? "--:--" : value.split(" ")[0];
    }

    void showJoggingMenu() {
        addV2PageHero("Field Tracking", "JOGGING QUEST", tr("Peta rute dan pelacakan GPS dunia nyata", "Real-world GPS route tracking and map"), String.format(Locale.US, "%.2f KM", joggingMeters / 1000.0), joggingActive ? "TRACK  ON" : "TRACK  READY", "GPS  LIVE");
        HoloFrameLayout p = panel(tr("JOGGING QUEST / GPS DUNIA NYATA", "JOGGING QUEST / REAL-WORLD GPS"));
        addPanelText(p, tr("Peta OpenStreetMap dan rekaman jalur GPS. Izinkan akses lokasi saat diminta.", "OpenStreetMap and GPS route recording. Allow location access when requested."), 12, Color.WHITE);
        joggingMap = new WebView(this);
        joggingMap.getSettings().setJavaScriptEnabled(true);
        joggingMap.setBackgroundColor(Color.rgb(6, 19, 38));
        joggingMap.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                // Restore the complete saved route in one operation. This avoids
                // repeatedly moving the camera while replaying older GPS points.
                StringBuilder savedRoute = new StringBuilder("[");
                for (int i = 0; i < joggingPoints.size(); i++) {
                    double[] point = joggingPoints.get(i);
                    if (i > 0) savedRoute.append(',');
                    savedRoute.append("[").append(point[0]).append(',').append(point[1]).append("]");
                }
                savedRoute.append(']');
                view.evaluateJavascript("restoreTrack(" + savedRoute + ")", null);
            }
        });
        joggingMap.loadDataWithBaseURL("https://www.openstreetmap.org", mapHtml(), "text/html", "UTF-8", null);
        p.addView(joggingMap, new LinearLayout.LayoutParams(-1, 300));
        joggingStats = text(jogStatsText(), 14, Color.WHITE); p.addView(joggingStats);
        LinearLayout controls = new LinearLayout(this); controls.setOrientation(LinearLayout.HORIZONTAL);
        Button start = holoButton(joggingActive ? tr("JEDA", "PAUSE") : (joggingElapsedBeforePause > 0 ? tr("LANJUTKAN", "RESUME") : tr("MULAI", "START")));
        Button finish = holoButton(tr("SELESAI", "FINISH"));
        controls.addView(start,new LinearLayout.LayoutParams(0,-2,1));
        controls.addView(finish,new LinearLayout.LayoutParams(0,-2,1));
        p.addView(controls);
        start.setOnClickListener(v -> {
            if (!hasLocationPermission()) requestLocationPermission();
            else if (joggingActive) pauseJogging();
            else startJogging();
            buildUI();
        });
        finish.setOnClickListener(v -> finishJogging());
        HoloFrameLayout history = panel(tr("RIWAYAT JOGGING", "JOGGING HISTORY"));
        addPanelText(history, save.getString("jog_history", tr("Belum ada rekaman.", "No recorded sessions yet.")), 12, Color.WHITE);
    }

    String mapHtml() {
        return "<!doctype html><html><head><meta name='viewport' content='width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no'>"
            + "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>"
            + "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>"
            + "<style>html,body,#map{height:100%;width:100%;margin:0;background:#061326}</style></head>"
            + "<body><div id='map'></div><script>"
            + "var map=L.map('map',{zoomControl:true}).setView([-2.5,118],4);"
            + "L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'© OpenStreetMap contributors'}).addTo(map);"
            + "var line=L.polyline([],{color:'#00c8ff',weight:5,opacity:.95}).addTo(map);var marker=null;"
            + "function setMarker(p){if(!marker)marker=L.circleMarker(p,{radius:8,color:'#fff',weight:2,fillColor:'#00c8ff',fillOpacity:1}).addTo(map);else marker.setLatLng(p);}"
            + "function updateTrack(lat,lon){var p=[lat,lon];line.addLatLng(p);map.setView(p,17);setMarker(p);}"
            + "function restoreTrack(points){line.setLatLngs(points||[]);if(points&&points.length){setMarker(points[points.length-1]);"
            + "if(points.length>1){var bounds=line.getBounds();if(bounds.isValid())map.fitBounds(bounds.pad(0.15));}else map.setView(points[0],17);}}"
            + "setTimeout(function(){map.invalidateSize();},250);</script></body></html>";
    }

    boolean hasLocationPermission() { return checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED || checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED; }
    void requestLocationPermission() { requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION},LOCATION_PERMISSION_REQUEST); }
    // Save the unfinished route after every GPS update so it survives Activity recreation.
    // Continuous tracking with the screen off still requires the dedicated foreground service.
    void saveJoggingDraft() {
        StringBuilder route = new StringBuilder();
        for (double[] point : joggingPoints) {
            if (route.length() > 0) route.append(';');
            route.append(point[0]).append(',').append(point[1]);
        }
        save.edit()
            .putString("jog_draft_route", route.toString())
            .putFloat("jog_draft_meters", (float) joggingMeters)
            .putLong("jog_draft_elapsed", joggingElapsedBeforePause +
                (joggingActive ? System.currentTimeMillis() - joggingStart : 0L))
            .putBoolean("jog_draft_exists", !joggingPoints.isEmpty())
            .putString("jog_session_id", joggingSessionId)
            .apply();
    }

    void restoreJoggingDraft() {
        if (!save.getBoolean("jog_draft_exists", false)) return;
        joggingSessionId = save.getString("jog_session_id", "");
        if (joggingSessionId == null) joggingSessionId = "";
        joggingMeters = Math.max(save.getFloat("jog_draft_meters", 0f), getSharedPreferences("JoggingService", MODE_PRIVATE).getFloat("meters", 0f));
        joggingElapsedBeforePause = save.getLong("jog_draft_elapsed", 0L);
        String route = save.getString("jog_draft_route", "");
        if (route != null && !route.isEmpty()) {
            for (String item : route.split(";")) {
                String[] pair = item.split(",");
                if (pair.length != 2) continue;
                try {
                    joggingPoints.add(new double[]{Double.parseDouble(pair[0]), Double.parseDouble(pair[1])});
                } catch (NumberFormatException ignored) { }
            }
            if (!joggingPoints.isEmpty()) {
                double[] last = joggingPoints.get(joggingPoints.size() - 1);
                lastJogLocation = new Location("restored");
                lastJogLocation.setLatitude(last[0]);
                lastJogLocation.setLongitude(last[1]);
            }
        }
    }

    void clearJoggingDraft() {
        save.edit().remove("jog_draft_route").remove("jog_draft_meters")
            .remove("jog_draft_elapsed").remove("jog_draft_exists")
            .remove("jog_session_id").apply();
        joggingSessionId = "";
    }

    void startJogging() {
        if (joggingActive) return;
        if (!hasLocationPermission()) { requestLocationPermission(); return; }
        if (locationManager == null || !locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            showSystemPopup(tr("GPS TIDAK AKTIF", "GPS IS DISABLED"),
                tr("Aktifkan lokasi/GPS HP sebelum memulai jogging.", "Turn on your phone location/GPS before starting a run."));
            return;
        }
        try {
            if (joggingSessionId.isEmpty()) joggingSessionId = java.util.UUID.randomUUID().toString();
            Intent service = new Intent(this, JoggingLocationService.class);
            service.setAction(JoggingLocationService.ACTION_START);
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(service); else startService(service);
            joggingStart = System.currentTimeMillis();
            joggingActive = true;
            saveJoggingDraft();
            Toast.makeText(this, tr("GPS jogging aktif di latar belakang", "Background GPS tracking started"), Toast.LENGTH_SHORT).show();
        } catch (SecurityException | IllegalStateException e) {
            joggingActive = false;
            showSystemPopup(tr("GPS TIDAK DAPAT DIMULAI", "GPS COULD NOT START"),
                tr("Periksa izin lokasi dan coba lagi.", "Check location permission and try again."));
        }
    }

    void pauseJogging() {
        if (joggingActive) joggingElapsedBeforePause += Math.max(0L, System.currentTimeMillis() - joggingStart);
        joggingActive = false;
        Intent service = new Intent(this, JoggingLocationService.class);
        service.setAction(JoggingLocationService.ACTION_PAUSE);
        startService(service);
        saveJoggingDraft();
    }

    LocationListener jogLocationListener = new LocationListener() {
        @Override public void onLocationChanged(Location loc) {
            if (!joggingActive || loc == null) return;
            // Ignore obviously inaccurate fixes to avoid inflating distance.
            if (loc.hasAccuracy() && loc.getAccuracy() > 50f) return;
            if (lastJogLocation != null) {
                float[] distance = new float[1];
                Location.distanceBetween(lastJogLocation.getLatitude(), lastJogLocation.getLongitude(),
                    loc.getLatitude(), loc.getLongitude(), distance);
                if (distance[0] >= 0.5f && distance[0] < 100f) joggingMeters += distance[0];
            }
            lastJogLocation = loc;
            joggingPoints.add(new double[]{loc.getLatitude(), loc.getLongitude()});
            if (joggingMap != null) {
                joggingMap.evaluateJavascript("updateTrack(" + loc.getLatitude() + "," + loc.getLongitude() + ")", null);
            }
            if (joggingStats != null) joggingStats.setText(jogStatsText());
            saveJoggingDraft();
        }
        @Override public void onProviderEnabled(String provider) { }
        @Override public void onProviderDisabled(String provider) {
            if (joggingActive) {
                pauseJogging();
                runOnUiThread(() -> showSystemPopup(tr("GPS DIMATIKAN", "GPS DISABLED"),
                    tr("Rekaman dijeda karena GPS dimatikan.", "Tracking was paused because GPS was disabled.")));
            }
        }
        @Override public void onStatusChanged(String provider, int status, android.os.Bundle extras) { }
    };
    String jogStatsText() {
        long sec = Math.max(0L, (joggingElapsedBeforePause +
            (joggingActive ? System.currentTimeMillis() - joggingStart : 0L)) / 1000L);
        double km = joggingMeters / 1000.0;
        double pace = km > 0.01 ? (sec / 60.0) / km : 0.0;
        int paceMin = (int) pace;
        int paceSec = (int) Math.round((pace - paceMin) * 60.0);
        if (paceSec >= 60) { paceMin++; paceSec = 0; }
        int calories = (int) Math.round(km * 60.0); // rough estimate, assumes ~60 kcal/km
        String paceText = km > 0.01 ? String.format(Locale.US, "%d:%02d min/km", paceMin, paceSec) : "--:-- min/km";
        return String.format(Locale.US,
            "DISTANCE %.2f km\nTIME %02d:%02d:%02d\nPACE %s\nEST. CALORIES %d kcal\nGPS POINTS %d",
            km, sec / 3600, (sec % 3600) / 60, sec % 60, paceText, calories, joggingPoints.size());
    }
    void finishJogging() {
        if (joggingActive) pauseJogging();
        Intent stopService = new Intent(this, JoggingLocationService.class);
        stopService.setAction(JoggingLocationService.ACTION_STOP);
        startService(stopService);
        if(joggingPoints.size()<2 || joggingMeters<100){showSystemPopup(tr("REKAMAN BELUM CUKUP", "TRACK TOO SHORT"),tr("Rekam rute minimal 100 meter sebelum menyimpan sesi.","Record at least 100 meters before saving."));return;}
        long sec=joggingElapsedBeforePause/1000; String route=""; for(double[] pt:joggingPoints)route+=pt[0]+","+pt[1]+";";
        SimpleDateFormat joggingStamp = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        joggingStamp.setTimeZone(hunterTimeZone());
        String entry=String.format(Locale.US,"\n%s WIT | %.2f km | %02d:%02d | %d GPS points",joggingStamp.format(new Date()),joggingMeters/1000,sec/60,sec%60,joggingPoints.size());
        int reward=Math.max(10,Math.min(100,(int)(joggingMeters/1000*20)));
        // Stable session key survives Activity recreation; repeated FINISH taps
        // cannot mint a fresh claim key for the same recorded route.
        if (joggingSessionId.isEmpty()) {
            joggingSessionId = save.getString("jog_session_id", "");
            if (joggingSessionId == null || joggingSessionId.isEmpty()) {
                joggingSessionId = java.util.UUID.randomUUID().toString();
                save.edit().putString("jog_session_id", joggingSessionId).commit();
            }
        }
        String joggingClaim = "jog_claim_" + joggingSessionId;
        if (!claimQuestRewardOnce(joggingClaim, reward, "JOGGING QUEST " + entry, entry, route)) return;
        joggingMeters=0;joggingElapsedBeforePause=0;joggingStart=0;lastJogLocation=null;joggingPoints.clear();
        getSharedPreferences("JoggingService", MODE_PRIVATE).edit().clear().apply();
        clearJoggingDraft(); buildUI();
    }
    void appendHistory(String entry) { save.edit().putString("history",entry+"\n"+save.getString("history","")).apply(); }

    // Grafik perkembangan 7 hari terakhir menggunakan tanggal WIT.
    void addWeeklyDistanceChart(HoloFrameLayout target, double[] dailyKm) {
        View chart = new View(this) {
            final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);
                float width = getWidth(), height = getHeight();
                float left = dp(28), right = width - dp(12), top = dp(18), bottom = height - dp(30);
                paint.setColor(Color.rgb(55,75,105)); paint.setStrokeWidth(dp(1));
                canvas.drawLine(left, bottom, right, bottom, paint);
                double max = 1.0; for (double value : dailyKm) max = Math.max(max, value);
                float slot = (right-left) / 7f;
                for (int i=0; i<7; i++) {
                    float barHeight = (float)(dailyKm[i] / max) * (bottom-top);
                    float x = left + i*slot + slot*0.22f;
                    paint.setColor(BLUE);
                    canvas.drawRoundRect(x, bottom-barHeight, x+slot*0.56f, bottom, dp(5), dp(5), paint);
                    paint.setColor(Color.LTGRAY); paint.setTextSize(dp(9)); paint.setTextAlign(Paint.Align.CENTER);
                    Calendar c = hunterCalendar(); c.add(Calendar.DAY_OF_YEAR, i-6);
                    String label = new SimpleDateFormat("EE", new Locale(language.equals("id")?"id":"en")).format(c.getTime());
                    canvas.drawText(label, x+slot*0.28f, height-dp(9), paint);
                    if (dailyKm[i] > 0) {
                        paint.setColor(Color.WHITE); paint.setTextSize(dp(8));
                        canvas.drawText(String.format(Locale.US,"%.1f",dailyKm[i]), x+slot*0.28f, Math.max(top+dp(9),bottom-barHeight-dp(4)), paint);
                    }
                }
            }
        };
        target.addView(chart, new LinearLayout.LayoutParams(-1, dp(150)));
    }

    void showAnalyticsMenu() {
        addV2PageHero("Hunter Records", tr("STATISTIK HUNTER", "HUNTER ANALYTICS"), tr("Pantau perkembangan dan konsistensi aktivitas", "Track progress and activity consistency"), "LV. " + level, "EXP  " + totalExp, "RANK  " + rank());
        HoloFrameLayout overview = panel(tr("PROGRES HUNTER", "HUNTER PROGRESS"));
        int required = Math.max(100, level * 100);
        addPanelText(overview, String.format(Locale.US, "LEVEL %d   •   %s\nTOTAL EXP : %d\nEXP : %d / %d", level, rank(), totalExp, exp, required), 16, Color.WHITE);
        ProgressBar levelBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        levelBar.setMax(required); levelBar.setProgress(Math.min(exp, required));
        levelBar.setProgressTintList(android.content.res.ColorStateList.valueOf(BLUE));
        overview.addView(levelBar, new LinearLayout.LayoutParams(-1, dp(12)));
        addPanelText(overview, tr("Setiap kenaikan level memberikan poin status sesuai sistem Hunter.", "Each level-up grants status points according to the Hunter system."), 11, Color.LTGRAY);

        HoloFrameLayout trend = panel(tr("AKTIVITAS 7 HARI", "7-DAY ACTIVITY"));
        String history = save.getString("jog_history", "");
        java.util.regex.Pattern rowPattern = java.util.regex.Pattern.compile("\\|\\s*([0-9]+(?:\\.[0-9]+)?)\\s*km\\s*\\|\\s*(\\d+):(\\d+)");
        SimpleDateFormat stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US); stamp.setTimeZone(hunterTimeZone());
        Calendar today = hunterCalendar(); today.set(Calendar.HOUR_OF_DAY,0); today.set(Calendar.MINUTE,0); today.set(Calendar.SECOND,0); today.set(Calendar.MILLISECOND,0);
        double[] dailyKm = new double[7]; int weeklySessions = 0; double weeklyKm = 0; long weeklySeconds = 0;
        for (String record : (history == null ? "" : history).split("\\n")) {
            try {
                int split = record.indexOf(" | "); if (split <= 0) continue;
                Date recorded = stamp.parse(record.substring(0, split).trim());
                Matcher m = rowPattern.matcher(record); if (recorded == null || !m.find()) continue;
                Calendar dayCal = Calendar.getInstance(hunterTimeZone()); dayCal.setTime(recorded);
                long dayDiff = (today.getTimeInMillis() - dayCal.getTimeInMillis()) / 86400000L;
                if (dayDiff >= 0 && dayDiff < 7) {
                    int index = 6 - (int)dayDiff; double km = Double.parseDouble(m.group(1));
                    dailyKm[index] += km; weeklyKm += km; weeklySessions++;
                    weeklySeconds += Long.parseLong(m.group(2))*60L + Long.parseLong(m.group(3));
                }
            } catch (Exception ignored) { }
        }
        addWeeklyDistanceChart(trend, dailyKm);
        addPanelText(trend, String.format(Locale.US, tr("%d SESI  •  %.2f KM  •  %d MENIT", "%d SESSIONS  •  %.2f KM  •  %d MINUTES"), weeklySessions, weeklyKm, weeklySeconds/60), 13, BLUE);

        HoloFrameLayout milestones = panel(tr("PENCAPAIAN", "ACHIEVEMENTS"));
        int nextMilestone = ((totalExp / 500) + 1) * 500;
        addPanelText(milestones, String.format(Locale.US, tr("EXP BERIKUTNYA : %d\nSISA : %d EXP", "NEXT EXP MILESTONE: %d\nREMAINING: %d EXP"), nextMilestone, Math.max(0,nextMilestone-totalExp)), 14, Color.WHITE);
        addPanelText(milestones, tr("Statistik aktivitas berasal dari sesi jogging yang tersimpan. Grafik menampilkan tujuh hari terakhir menurut kalender WIT.", "Activity statistics come from saved jogging sessions. The chart shows the last seven days using WIT calendar dates."), 11, Color.LTGRAY);
    }

    void showAchievementsMenu() {
        addV2PageHero("Hunter Archive", tr("PRESTASI HUNTER", "HUNTER ACHIEVEMENTS"), tr("Koleksi pencapaian yang terbuka dari progres nyata", "Achievements unlocked through real progress"), "RANK  " + rank(), "LEVEL  " + level, "EXP  " + totalExp);
        String history = save.getString("jog_history", "");
        int sessions = 0;
        double totalKm = 0.0;
        java.util.regex.Pattern distancePattern = java.util.regex.Pattern.compile("\\|\\s*([0-9]+(?:\\.[0-9]+)?)\\s*km");
        for (String record : (history == null ? "" : history).split("\\n")) {
            Matcher matcher = distancePattern.matcher(record);
            if (matcher.find()) {
                try { totalKm += Double.parseDouble(matcher.group(1)); sessions++; }
                catch (NumberFormatException ignored) { }
            }
        }

        class Badge {
            final String id, titleId, titleEn, detailId, detailEn;
            final boolean unlocked;
            Badge(String id, String titleId, String titleEn, String detailId, String detailEn, boolean unlocked) {
                this.id=id; this.titleId=titleId; this.titleEn=titleEn; this.detailId=detailId; this.detailEn=detailEn; this.unlocked=unlocked;
            }
        }
        ArrayList<Badge> badges = new ArrayList<>();
        badges.add(new Badge("first_level", "AWAKENED", "AWAKENED", "Capai Level 2", "Reach Level 2", level >= 2));
        badges.add(new Badge("exp_500", "ENERGY CORE", "ENERGY CORE", "Kumpulkan 500 EXP", "Collect 500 EXP", totalExp >= 500));
        badges.add(new Badge("exp_2000", "ELITE HUNTER", "ELITE HUNTER", "Kumpulkan 2.000 EXP", "Collect 2,000 EXP", totalExp >= 2000));
        badges.add(new Badge("jog_first", "FIRST FOOTSTEP", "FIRST FOOTSTEP", "Selesaikan 1 sesi jogging", "Complete 1 jogging session", sessions >= 1));
        badges.add(new Badge("jog_10k", "TEN-KILOMETER PATH", "TEN-KILOMETER PATH", "Tempuh total 10 KM", "Reach 10 KM total distance", totalKm >= 10.0));
        badges.add(new Badge("jog_50k", "SHADOW MARATHONER", "SHADOW MARATHONER", "Tempuh total 50 KM", "Reach 50 KM total distance", totalKm >= 50.0));

        int unlockedCount = 0;
        StringBuilder unlockedIds = new StringBuilder();
        for (Badge badge : badges) {
            if (badge.unlocked) {
                unlockedCount++;
                if (unlockedIds.length() > 0) unlockedIds.append(',');
                unlockedIds.append(badge.id);
            }
        }
        // Persist the earned badge snapshot; unlocks are derived from existing Hunter progress.
        save.edit().putString("achievement_unlocked_ids", unlockedIds.toString()).putInt("achievement_unlocked_count", unlockedCount).apply();

        HoloFrameLayout summary = panel(tr("ARSIP PRESTASI HUNTER", "HUNTER ACHIEVEMENT ARCHIVE"));
        addPanelText(summary, String.format(Locale.US, tr("TERBUKA : %d / %d\nSESI JOGGING : %d\nTOTAL JARAK : %.2f KM", "UNLOCKED: %d / %d\nJOGGING SESSIONS: %d\nTOTAL DISTANCE: %.2f KM"), unlockedCount, badges.size(), sessions, totalKm), 15, Color.WHITE);
        ProgressBar badgeProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        badgeProgress.setMax(badges.size()); badgeProgress.setProgress(unlockedCount);
        badgeProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(BLUE));
        summary.addView(badgeProgress, new LinearLayout.LayoutParams(-1, dp(12)));

        for (Badge badge : badges) {
            HoloFrameLayout card = panel((badge.unlocked ? "◆  " : "◇  ") + (language.equals("id") ? badge.titleId : badge.titleEn));
            addPanelText(card, (badge.unlocked ? "[ UNLOCKED ]" : "[ LOCKED ]") + "\n" + (language.equals("id") ? badge.detailId : badge.detailEn), 13, badge.unlocked ? BLUE : Color.GRAY);
            if (badge.unlocked) {
                card.setBackground(box(Color.rgb(5, 30, 55)));
            }
        }
        addPanelText(summary, tr("Gelar terbuka dihitung dari progres Hunter dan riwayat jogging yang tersimpan.", "Unlocked titles are calculated from Hunter progress and saved jogging history."), 11, Color.LTGRAY);
    }

    void showAboutMenu() {
        addV2PageHero("System Information", "SOLO LEVELING", tr("Real Life Hunter System", "Real Life Hunter System"), "BUILD  V2", "THEME  BLUE", "SYSTEM  ON");
        HoloFrameLayout p = panel("ABOUT THE ARCHITECT");

        // Portrait asset supplied for the project, kept local so the page works offline.
        ImageView architectPortrait = new ImageView(this);
        int portraitId = getResources().getIdentifier("architect_portrait", "drawable", getPackageName());
        if (portraitId != 0) architectPortrait.setImageResource(portraitId);
        architectPortrait.setScaleType(ImageView.ScaleType.CENTER_CROP);
        architectPortrait.setContentDescription(tr("Potret Alfy sang Arsitek", "Portrait of Alfy the Architect"));
        GradientDrawable portraitFrame = new GradientDrawable();
        portraitFrame.setColor(Color.BLACK);
        portraitFrame.setCornerRadius(dp(14));
        portraitFrame.setStroke(dp(2), BLUE);
        architectPortrait.setBackground(portraitFrame);
        architectPortrait.setClipToOutline(true);
        LinearLayout.LayoutParams portraitParams = new LinearLayout.LayoutParams(-1, dp(250));
        portraitParams.setMargins(dp(8), dp(8), dp(8), dp(16));
        p.addView(architectPortrait, portraitParams);

        // Subtle animated glow; no external animation dependency is required.
        android.animation.ValueAnimator glow = android.animation.ValueAnimator.ofFloat(0.72f, 1.0f);
        glow.setDuration(1250L);
        glow.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        glow.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        glow.addUpdateListener(a -> {
            float value = (Float) a.getAnimatedValue();
            architectPortrait.setAlpha(value);
            portraitFrame.setStroke(dp(2), Color.rgb(30, (int)(130 + 90 * value), 255));
        });
        glow.start();
        architectPortrait.setTag(glow);
        architectPortrait.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View view) { if (!glow.isStarted()) glow.start(); }
            @Override public void onViewDetachedFromWindow(View view) { glow.cancel(); }
        });

        addPanelText(p, "ALFY THE ARCHITECT", 18, BLUE);
        String welcomeText = tr(
            "SELAMAT DATANG DI SISTEMKU, HUNTER.\n\nSistem ini akan membantumu menjadi pribadi yang kuat dalam hidup.\n\nTerimalah tekad, takdir, dan pengorbananmu, Hunter.\n\n— ALFY SANG ARSITEK",
            "WELCOME TO MY SYSTEM, HUNTER.\n\nThis system will make you a strong person in your life.\n\nAccept your determination, destiny and sacrifice, Hunter.\n\n— ALFY THE ARCHITECT");
        TextView welcome=text(welcomeText,16,Color.WHITE);
        welcome.setGravity(Gravity.CENTER);
        welcome.setPadding(dp(12), dp(8), dp(12), dp(12));
        p.addView(welcome);
        addPanelText(p,tr("PEMBUAT SISTEM / ALFY SANG ARSITEK","SYSTEM CREATOR / ALFY THE ARCHITECT"),13,BLUE);
    }

    // Lapisan partikel energi bayangan untuk Status Window.
    /** Brief non-interactive hologram scan/glitch overlay used during page changes. */
    class HologramTransitionView extends View {
        private final Paint scanPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glitchPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Handler transitionHandler = new Handler(Looper.getMainLooper());
        private long startedAt;
        private boolean running;
        private final Runnable frame = new Runnable() {
            @Override public void run() {
                if (!running) return;
                long elapsed = android.os.SystemClock.uptimeMillis() - startedAt;
                if (elapsed >= 420) {
                    running = false;
                    setVisibility(View.GONE);
                    return;
                }
                invalidate();
                transitionHandler.postDelayed(this, 16);
            }
        };

        HologramTransitionView(android.content.Context context) {
            super(context);
            setClickable(false);
            setFocusable(false);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        void play() {
            running = true;
            startedAt = android.os.SystemClock.uptimeMillis();
            setVisibility(View.VISIBLE);
            transitionHandler.removeCallbacks(frame);
            frame.run();
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (!running) return;
            float progress = Math.min(1f, (android.os.SystemClock.uptimeMillis() - startedAt) / 420f);
            int alpha = (int) (105 * (1f - progress));
            scanPaint.setColor(Color.argb(alpha, 0, 150, 255));
            scanPaint.setStrokeWidth(dp(1));
            for (int y = 0; y < getHeight(); y += dp(6)) {
                canvas.drawLine(0, y, getWidth(), y, scanPaint);
            }
            float bandY = (progress * 1.35f - 0.15f) * getHeight();
            glitchPaint.setColor(Color.argb((int)(85 * (1f - progress)), 20, 175, 255));
            canvas.drawRect(0, bandY, getWidth(), bandY + dp(18), glitchPaint);
            glitchPaint.setColor(Color.argb((int)(45 * (1f - progress)), 0, 35, 95));
            canvas.drawRect(getWidth() * 0.08f, bandY + dp(22), getWidth() * 0.92f, bandY + dp(27), glitchPaint);
        }

        @Override protected void onDetachedFromWindow() {
            running = false;
            transitionHandler.removeCallbacks(frame);
            super.onDetachedFromWindow();
        }
    }

    class ShadowParticleView extends View {
        private final Paint particlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[] phase = new float[18];
        private final float[] speed = new float[18];
        private boolean running = false;
        ShadowParticleView(android.content.Context context) {
            super(context);
            java.util.Random random = new java.util.Random(7319L);
            for (int i = 0; i < phase.length; i++) {
                phase[i] = random.nextFloat();
                speed[i] = 0.0015f + random.nextFloat() * 0.0035f;
            }
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            long tick = android.os.SystemClock.uptimeMillis();
            for (int i = 0; i < phase.length; i++) {
                float x = ((phase[i] + tick * speed[i] / 1000f) % 1f) * w;
                float y = h * (0.18f + 0.64f * ((i * 37 % 100) / 100f));
                float pulse = 0.45f + 0.55f * (float)Math.abs(Math.sin(tick / 330.0 + i));
                particlePaint.setColor(Color.argb((int)(190 * pulse), 70, 190, 255));
                particlePaint.setShadowLayer(dp(5), 0, 0, Color.rgb(0, 120, 255));
                canvas.drawCircle(x, y, dp(1.2f + (i % 3) * 0.55f), particlePaint);
            }
            particlePaint.clearShadowLayer();
            if (running && activityResumed && isShown()) postInvalidateDelayed(45);
        }
        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow(); running = true; if (activityResumed) postInvalidateOnAnimation();
        }
        @Override protected void onDetachedFromWindow() {
            running = false; super.onDetachedFromWindow();
        }
    }

    TextView createShadowAuraLabel() {
        TextView aura = text(tr("✦ AURA BAYANGAN AKTIF ✦", "✦ SHADOW AURA ACTIVE ✦"), 13, Color.rgb(105, 205, 255));
        aura.setGravity(Gravity.CENTER);
        aura.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        aura.setLetterSpacing(0.12f);
        aura.setShadowLayer(dp(12), 0f, 0f, Color.rgb(25, 125, 255));
        android.animation.ValueAnimator pulse = android.animation.ValueAnimator.ofFloat(0.48f, 1.0f);
        pulse.setDuration(1250);
        pulse.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        pulse.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        pulse.addUpdateListener(a -> {
            float v = (Float) a.getAnimatedValue();
            aura.setAlpha(v);
            aura.setScaleX(0.985f + v * 0.015f);
            aura.setScaleY(0.985f + v * 0.015f);
        });
        pulse.start();
        aura.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { if (!pulse.isStarted()) pulse.start(); }
            @Override public void onViewDetachedFromWindow(View v) { pulse.cancel(); }
        });
        return aura;
    }

    void showStatusMenu() {
        addV2PageHero("Hunter Profile", "STATUS", tr("Identitas, atribut, dan kondisi Hunter", "Hunter identity, attributes and condition"), "LV. " + level, "RANK  " + rank(), "EXP  " + exp);
        HoloFrameLayout p = panel(tr("STATUS HUNTER", "HUNTER STATUS"));
        p.addView(new ShadowParticleView(this), new LinearLayout.LayoutParams(-1, dp(54)));
        p.addView(createShadowAuraLabel());
        addPanelText(p, tr("RANK : ", "RANK: ") + rank() + "          " + tr("GELAR : Pemburu Pemula", "TITLE: Rookie Hunter") + "\n" + tr("LEVEL : ", "LEVEL: ") + level + "\nTOTAL EXP : " + totalExp, 16, Color.WHITE);
        int required = expRequiredForLevel();
        addPanelText(p, "EXP : " + exp + " / " + required, 13, BLUE);
        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(required); bar.setProgress(exp);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(BLUE));
        p.addView(bar, new LinearLayout.LayoutParams(-1, 12));
        addPanelText(p, "✚  HP       100 / 100                 ◉  MP       50 / 50", 13, Color.WHITE);

        HoloFrameLayout stats = panel(tr("PARAMETER KEMAMPUAN", "ABILITY PARAMETERS"));
        addPanelText(stats, "⚔  STR : " + str + "                 ◈  AGI : " + agi +
            "\n♥  VIT : " + vit + "                 ✧  INT : " + intel, 17, Color.WHITE);
        int points = save.getInt("availablePoints", 0);
        addPanelText(stats, tr("POIN STATUS TERSEDIA : ", "AVAILABLE STATUS POINT: ") + points, 12, BLUE);
        Button allocate = holoButton(tr("ALOKASIKAN POIN STATUS", "ALLOCATE STATUS POINT"));
        allocate.setOnClickListener(v -> showStatusPointDialog());
        stats.addView(allocate);
        addProfileCard();
    }

    void showStatusPointDialog() {
        int points = save.getInt("availablePoints", 0);
        if (points <= 0) { showSystemPopup(tr("POIN STATUS HABIS", "NO STATUS POINT"), tr("Naikkan level untuk memperoleh poin status.", "Level up to earn status points.")); return; }
        String[] choices = {"STR +1", "AGI +1", "VIT +1", "INT +1"};
        new AlertDialog.Builder(this).setTitle(tr("ALOKASIKAN POIN STATUS", "ALLOCATE STATUS POINT") + "  •  " + points + tr(" TERSEDIA", " AVAILABLE"))
            .setItems(choices, (d, which) -> {
                if (save.getInt("availablePoints", 0) <= 0) return;
                if (which == 0) str++; else if (which == 1) agi++; else if (which == 2) vit++; else intel++;
                save.edit().putInt("availablePoints", save.getInt("availablePoints", 0) - 1).apply();
                saveData(); buildUI();
            }).show();
    }

    void showQuestMenu() {
        addV2PageHero("Daily Assignment", tr("MISI HARIAN", "DAILY QUEST"), tr("Selesaikan target untuk memperoleh hadiah", "Complete objectives to claim rewards"), "EXP  +100", "POINT  +3", "QUEST  ACTIVE");
        HoloFrameLayout intro = panel(tr("MISI / TANTANGAN AWAL", "QUEST / INITIAL CHALLENGE"));
        addPanelText(intro, tr("MAIN QUEST\nBertahan dan tumbuh lebih kuat di dunia nyata.\n\nTUJUAN TAMBAHAN\nSelesaikan misi harian, latih tubuh, dan jaga disiplin.", "MAIN QUEST\nSurvive and grow stronger in the real world.\n\nSUB OBJECTIVES\nComplete daily objectives, train your body, and maintain discipline."), 14, Color.WHITE);
        addLifeQuestPanel();
        HoloFrameLayout reward = panel(tr("HADIAH MISI", "QUEST REWARDS"));
        addPanelText(reward, tr("EXP +500\nPOIN STATUS +3\nHadiah diberikan sesuai misi yang berhasil diselesaikan.", "EXP +500\nSTATUS POINT +3\nRewards are granted according to completed missions."), 14, Color.WHITE);
    }

    void showTrainingMenu() {
        HoloFrameLayout p = panel(tr("PROGRAM LATIHAN HARIAN", "DAILY TRAINING PROGRAM"));
        String[] exercises; String[] targets; String session;
        switch (day()) {
            case "Senin": case "Jumat": session = "PUSH"; exercises = push; targets = pushTarget; break;
            case "Selasa": case "Sabtu": session = "PULL"; exercises = pull; targets = pullTarget; break;
            case "Rabu": session = "LEGS"; exercises = legs; targets = legsTarget; break;
            case "Minggu": session = "LEGS OPSIONAL / RECOVERY"; exercises = legs; targets = legsTarget; break;
            default: session = "RECOVERY"; exercises = new String[0]; targets = new String[0]; break;
        }
        addV2PageHero("Daily Training Protocol", tr("LATIHAN " + session, "" + session + " TRAINING"), tr("Program latihan mengikuti jadwal mingguan Hunter", "Training program follows the Hunter weekly schedule"), "DAY  " + day().toUpperCase(Locale.ROOT), "PLAN  " + session, "PPL  ACTIVE");
        SimpleDateFormat trainingDate = new SimpleDateFormat("EEEE, d MMMM yyyy", new Locale("id", "ID"));
        trainingDate.setTimeZone(hunterTimeZone());
        addPanelText(p, "TODAY : " + trainingDate.format(new Date()) +
            "\nPROGRAM : " + session + "\nTIMEZONE : WIT", 15, Color.WHITE);
        if (session.equals("RECOVERY")) { recovery(); return; }
        int done = 0;
        for (int i = 0; i < exercises.length; i++) if (save.getBoolean("done_" + date() + "_" + i + "_" + session, false)) done++;
        addPanelText(p, "TRAINING PROGRESS : " + done + " / " + exercises.length, 13, BLUE);
        for (int i = 0; i < exercises.length; i++) exerciseCard(exercises[i], targets[i], i, session);
        if (done == exercises.length) awardSession(session);
        HoloFrameLayout note = panel(tr("PROTOKOL LATIHAN", "TRAINING PROTOCOL"));
        addPanelText(note, tr("Catat beban, set, dan repetisi setiap gerakan. Utamakan teknik yang benar dan pemulihan yang cukup.", "Record the load, sets, and reps for each movement. Prioritize proper technique and adequate recovery."), 13, Color.WHITE);
    }

    void showInventoryMenu() {
        addV2PageHero("Hunter Storage", "INVENTORY", tr("Nutrisi, item, dan perlengkapan Hunter", "Nutrition, items and Hunter equipment"), "FOOD  LOG", "NUTRITION", "DAILY TRACK");
        HoloFrameLayout p = panel(tr("INVENTORI / PENYIMPANAN NUTRISI", "INVENTORY / NUTRITION STORAGE"));
        addPanelText(p, "NUTRITION TRACKER\nCatat asupan harian dan pantau target energi serta makro.", 13, Color.WHITE);
        addNutritionPanel();
    }

    void showSystemMenu() {
        addV2PageHero("Main Control", "WELCOME, HUNTER", tr("Sistem aktif. Tingkatkan kemampuanmu setiap hari.", "System online. Improve your abilities every day."), "LV. " + level, "RANK  " + rank(), "EXP  " + exp);
        HoloFrameLayout p = panel(tr("NOTIFIKASI SISTEM", "SYSTEM NOTIFICATION"));
        addPanelText(p, "WELCOME BACK, HUNTER.\nPlayer identification: Complete.\nYour potential is waiting to be developed.", 15, Color.WHITE);
        Button quest = holoButton(tr("LIHAT MISI TERSEDIA  ›", "VIEW AVAILABLE QUESTS  ›"));
        quest.setOnClickListener(v -> { navigateMenu("QUEST"); });
        p.addView(quest);

        HoloFrameLayout clock = panel(tr("JAM DUNIA / WAKTU NYATA", "WORLD CLOCK / REAL TIME"));
        clockView = text(realTimeLabel(), 15, Color.WHITE);
        clockView.setGravity(Gravity.CENTER);
        clock.addView(clockView);

        addProfileCard();
        HoloFrameLayout history = panel(tr("CATATAN LATIHAN", "TRAINING RECORD"));
        addPanelText(history, save.getString("history", tr("Belum ada riwayat latihan.", "No training history yet.")), 12, Color.WHITE);
        Button resetInfo = holoButton("SYSTEM INFORMATION");
        resetInfo.setOnClickListener(v -> showSystemPopup("SYSTEM INFORMATION", tr("Solo Leveling Real Life System\nData Hunter tersimpan secara lokal di perangkat ini.", "Solo Leveling Real Life System\nHunter data is stored locally on this device.")));
        history.addView(resetInfo);
    }

    // Panel khusus dengan sudut geometris, garis neon, dan denyut cahaya.
    class HoloFrameLayout extends LinearLayout {
        HoloFrameLayout(android.content.Context context) {
            super(context);
            setOrientation(LinearLayout.VERTICAL);
            setWillNotDraw(true);
            setBackgroundColor(Color.TRANSPARENT);
        }
    }

    // Animasi tekan bergaya panel hologram: mengecil, meredup, lalu kembali.
    void applySystemClickAnimations(android.view.View view) {
        if (view.isClickable() || view instanceof Button || view instanceof CheckBox || view instanceof RadioButton) {
            view.setSoundEffectsEnabled(true);
            view.setOnTouchListener((v, event) -> {
                if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                    if (!isReducedMotionEnabled()) v.animate().scaleX(0.985f).scaleY(0.985f).alpha(0.90f)
                        .setDuration(motionDuration(85)).start();
                    if (save.getBoolean("haptic_enabled", true))
                        v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                } else if (event.getAction() == android.view.MotionEvent.ACTION_UP ||
                           event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                    v.animate().scaleX(1f).scaleY(1f).alpha(1f)
                        .setDuration(motionDuration(150)).start();
                }
                return false; // jangan menghalangi listener klik/checkbox
            });
        }
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applySystemClickAnimations(group.getChildAt(i));
            }
        }
    }

    void showWelcomeHunter() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(22, 24, 22, 20);
        GradientDrawable frame = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.rgb(10, 48, 82), Color.rgb(2, 9, 25)});
        frame.setCornerRadius(5);
        frame.setStroke(2, Color.rgb(0, 190, 255));
        panel.setBackground(frame);

        TextView system = text("✦  SYSTEM MESSAGE  ✦", 15, BLUE);
        system.setGravity(Gravity.CENTER);
        system.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        TextView welcome = text("WELCOME, HUNTER", 25, Color.WHITE);
        welcome.setGravity(Gravity.CENTER);
        welcome.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        TextView detail = text(
            "Player authentication complete.\n\n" +
            hunterName + ", your journey begins now.\n" +
            "Every quest you complete will make you stronger. Train with discipline, " +
            "protect your limits, and never forget your purpose.\n\n" +
            "[ DAILY QUESTS ARE READY ]\n\n" +
            "LEVEL  " + level + "     RANK  " + rank(),
            14, Color.rgb(220, 240, 255));
        detail.setGravity(Gravity.CENTER);
        panel.addView(system);
        panel.addView(welcome);
        panel.addView(detail);

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setView(panel)
            .setPositiveButton("ACCEPT  /  ENTER SYSTEM", (d, which) -> {
                Toast.makeText(this, "SYSTEM ONLINE. GOOD LUCK, HUNTER.", Toast.LENGTH_SHORT).show();
            })
            .setCancelable(false)
            .create();
        dialog.setOnShowListener(d -> {
            android.widget.Button accept = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (accept != null) {
                accept.setTextColor(Color.rgb(0, 190, 255));
                accept.setTypeface(null, Typeface.BOLD);
                accept.setOnTouchListener((v, event) -> {
                    if (event.getAction() == android.view.MotionEvent.ACTION_DOWN)
                        v.animate().scaleX(0.96f).scaleY(0.96f).alpha(0.75f).setDuration(80).start();
                    else if (event.getAction() == android.view.MotionEvent.ACTION_UP || event.getAction() == android.view.MotionEvent.ACTION_CANCEL)
                        v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(140).start();
                    return false;
                });
            }
            panel.setAlpha(0f);
            panel.setScaleX(0.92f);
            panel.setScaleY(0.92f);
            panel.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(380).start();
        });
        dialog.show();
    }

    void addSystemNotice() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(16, 14, 16, 14);
        GradientDrawable panel = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.rgb(10, 42, 78), Color.rgb(3, 13, 31)});
        panel.setCornerRadius(8);
        panel.setStroke(2, Color.rgb(0, 190, 255));
        card.setBackground(panel);

        TextView label = text("▰  SYSTEM NOTIFICATION", 14, BLUE);
        label.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        card.addView(label);
        TextView body = text(
            "PLAYER, YOUR SYSTEM IS ACTIVE.\nDaily missions are ready. Complete real-life quests to earn EXP and strengthen your status.",
            14, Color.WHITE);
        card.addView(body);
        Button open = new Button(this);
        open.setText("OPEN QUESTS  ›");
        open.setOnClickListener(v -> {
            ScrollView root = (ScrollView) page.getParent();
            root.smoothScrollTo(0, Math.max(0, page.getHeight() / 2));
            showSystemPopup("QUEST AVAILABLE", "Daily training and life missions are waiting. Complete each mission safely and record your progress.");
        });
        card.addView(open);
        page.addView(card, new LinearLayout.LayoutParams(-1, -2));
    }

    void playNpcMockery() {
        if (npcVoice != null && npcVoiceReady) {
            npcVoice.setLanguage(language.equals("id") ? new Locale("id", "ID") : Locale.US);
            String laugh = language.equals("id") ? "Hahaha... Hunter gagal..." : "Hahaha... You have failed, Hunter...";
            if (android.os.Build.VERSION.SDK_INT >= 21) npcVoice.speak(laugh, TextToSpeech.QUEUE_FLUSH, null, "npc_mockery");
            else npcVoice.speak(laugh, TextToSpeech.QUEUE_FLUSH, null);
        }
    }

    void showSystemPopup(String title, String message) {
        boolean failed = title != null && (title.toUpperCase(Locale.ROOT).contains("FAILED") || title.toUpperCase(Locale.ROOT).contains("GAGAL"));
        if (failed) {
            showNpcEncounter(title, message);
            return;
        }
        TextView content = text(message, 16, Color.WHITE);
        content.setPadding(18, 18, 18, 18);
        content.setBackground(box(Color.rgb(5, 20, 42)));
        new AlertDialog.Builder(this)
            .setTitle("✦ SYSTEM  /  " + title + " ✦")
            .setView(content)
            .setPositiveButton(tr("MENGERTI", "ACCEPT"), null)
            .setNegativeButton(tr("TUTUP", "CLOSE"), null)
            .show();
    }

    private void showNpcEncounter(String title, String message) {
        playNpcMockery();
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(14, 12, 14, 12);
        GradientDrawable frame = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.rgb(12, 20, 42), Color.rgb(2, 4, 14)});
        frame.setCornerRadius(10);
        frame.setStroke(3, Color.rgb(235, 35, 65));
        panel.setBackground(frame);

        NpcEncounterView face = new NpcEncounterView(this);
        panel.addView(face, new LinearLayout.LayoutParams(-1, dp(188)));
        TextView glitch = text("// " + tr("ENTITAS TERDETEKSI", "ENTITY DETECTED") + " //", 13, Color.rgb(255, 55, 75));
        glitch.setGravity(Gravity.CENTER);
        glitch.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        panel.addView(glitch);
        TextView laugh = text("H A H A H A H !", 25, Color.rgb(255, 35, 65));
        laugh.setGravity(Gravity.CENTER);
        laugh.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        panel.addView(laugh);
        TextView body = text(message, 15, Color.WHITE);
        body.setPadding(8, 12, 8, 8);
        panel.addView(body);

        new AlertDialog.Builder(this)
            .setTitle("☠ HUNTER SYSTEM  //  " + title)
            .setView(panel)
            .setPositiveButton(tr("AKU MENGERTI", "I UNDERSTAND"), null)
            .setCancelable(true)
            .show();
    }

    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    private class NpcEncounterView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final android.graphics.Movie movie;
        private long movieStartedAt = 0L;
        private int fallbackFrame = 0;

        NpcEncounterView(android.content.Context context) {
            super(context);
            android.graphics.Movie decoded = null;
            try {
                java.io.InputStream input = getResources().openRawResource(R.raw.npc_laugh);
                decoded = android.graphics.Movie.decodeStream(input);
                input.close();
            } catch (Exception ignored) { }
            movie = decoded;
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float width = getWidth(), height = getHeight();
            canvas.drawColor(Color.rgb(1, 4, 13));
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(2));
            p.setColor((fallbackFrame % 4 == 0) ? Color.RED : Color.rgb(0, 170, 255));
            canvas.drawRect(dp(2), dp(2), width - dp(2), height - dp(2), p);
            p.setStyle(Paint.Style.FILL);

            if (movie != null && movie.width() > 0 && movie.height() > 0) {
                if (movieStartedAt == 0L) movieStartedAt = android.os.SystemClock.uptimeMillis();
                int duration = Math.max(1, movie.duration());
                int movieTime = (int)((android.os.SystemClock.uptimeMillis() - movieStartedAt) % duration);
                movie.setTime(movieTime);
                float scale = Math.min(width / movie.width(), height / movie.height());
                float drawWidth = movie.width() * scale;
                float drawHeight = movie.height() * scale;
                float left = (width - drawWidth) / 2f;
                float top = (height - drawHeight) / 2f;
                canvas.save();
                canvas.clipRect(dp(3), dp(3), width - dp(3), height - dp(3));
                movie.draw(canvas, left, top);
                canvas.restore();
            } else {
                // Fallback graphic keeps the failure dialog usable if GIF decoding is unavailable.
                p.setShader(new android.graphics.RadialGradient(width / 2f, height / 2f, height * .62f,
                    new int[]{Color.rgb(0, 115, 180), Color.rgb(3, 12, 28), Color.BLACK}, null,
                    android.graphics.Shader.TileMode.CLAMP));
                canvas.drawCircle(width / 2f, height * .49f, height * .43f, p);
                p.setShader(null);
                p.setColor(Color.rgb(5, 9, 20));
                canvas.drawOval(new RectF(width*.25f, height*.13f, width*.75f, height*.89f), p);
                p.setColor((fallbackFrame % 3 == 0) ? Color.rgb(255,25,55) : Color.rgb(0,210,255));
                canvas.drawOval(new RectF(width*.34f,height*.38f,width*.46f,height*.47f),p);
                canvas.drawOval(new RectF(width*.54f,height*.38f,width*.66f,height*.47f),p);
            }
            fallbackFrame++;
            if (isAttachedToWindow()) postInvalidateDelayed(70);
        }
    }

    void addLifeQuestPanel() {
        heading("✦ LIFE QUEST  /  DAILY OBJECTIVES");
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(12, 10, 12, 10);
        card.setBackground(box(Color.rgb(5, 18, 38)));
        String[][] quests = {
            {"life_water", "Minum air secara teratur", "5 EXP"},
            {"life_read", "Membaca atau belajar selama 20 menit", "10 EXP"},
            {"life_tidy", "Rapikan ruang pribadi", "5 EXP"},
            {"life_plan", "Rencanakan prioritas untuk besok", "5 EXP"}
        };
        int completed = 0;
        for (String[] quest : quests) {
            String key = quest[0] + "_" + date();
            CheckBox check = new CheckBox(this);
            check.setText(tr(quest[1], new String[]{"Drink water regularly", "Read or learn for 20 minutes", "Tidy your personal space", "Plan tomorrow's priorities"}[java.util.Arrays.asList(quests).indexOf(quest)]) + "  •  " + quest[2]);
            check.setTextColor(Color.WHITE);
            check.setButtonTintList(android.content.res.ColorStateList.valueOf(BLUE));
            boolean done = save.getBoolean(key, false);
            check.setChecked(done);
            if (done) completed++;
            check.setOnCheckedChangeListener((button, checked) -> {
                if (checked && !save.getBoolean(key, false)) {
                    int reward = Integer.parseInt(quest[2].replace(" EXP", ""));
                    if (claimQuestRewardOnce(key, reward, "LIFE QUEST: " + quest[0])) {
                        Toast.makeText(this, tr("MISI SELESAI  +", "QUEST COMPLETE  +") + reward + " EXP", Toast.LENGTH_SHORT).show();
                        buildUI();
                    } else {
                        check.setChecked(false);
                    }
                } else if (!checked && save.getBoolean(key, false)) {
                    button.setChecked(true); // quest yang sudah diklaim tidak dapat dibatalkan
                }
            });
            card.addView(check);
        }
        TextView progress = text(tr("SELESAI: ", "COMPLETED: ") + completed + " / " + quests.length,
            13, BLUE);
        card.addView(progress);
        page.addView(card);
    }

    void addProfileCard() {
        HoloFrameLayout card = new HoloFrameLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(14, 14, 14, 14);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        ImageView avatar = new ImageView(this);
        avatar.setImageBitmap(getHunterAvatar());
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams imageParams = new LinearLayout.LayoutParams(104, 104);
        imageParams.setMargins(0, 0, 14, 0);
        top.addView(avatar, imageParams);

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        details.addView(text(hunterName, 20, Color.WHITE));
        details.addView(text("HUNTER ID : " + hunterId(), 12, BLUE));
        TextView rankView = text("RANK " + rank() + "  •  LEVEL " + level, 14, rankAccentColor());
        rankView.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        details.addView(rankView);
        details.addView(createShadowAuraLabel());
        String selectedTitle = save.getString("hunter_equipped_title", "ROOKIE HUNTER");
        TextView titleView = text("✦  " + tr("GELAR : ", "TITLE: ") + selectedTitle + "  ✦", 13, BLUE);
        titleView.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        titleView.setShadowLayer(8f, 0f, 0f, BLUE);
        android.animation.ValueAnimator titlePulse = android.animation.ValueAnimator.ofFloat(0.65f, 1.0f);
        titlePulse.setDuration(1050);
        titlePulse.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        titlePulse.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        titlePulse.addUpdateListener(a -> titleView.setAlpha((Float) a.getAnimatedValue()));
        titlePulse.start();
        titleView.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { if (!titlePulse.isStarted()) titlePulse.start(); }
            @Override public void onViewDetachedFromWindow(View v) { titlePulse.cancel(); }
        });
        details.addView(titleView);
        details.addView(text("TOTAL EXP : " + totalExp, 13, Color.LTGRAY));
        Button titleButton = new Button(this);
        titleButton.setText(tr("PILIH GELAR HUNTER", "SELECT HUNTER TITLE"));
        titleButton.setOnClickListener(v -> showHunterTitlePicker());
        details.addView(titleButton);
        top.addView(details, new LinearLayout.LayoutParams(0, -2, 1));
        card.addView(top);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        Button edit = new Button(this);
        edit.setText(tr("EDIT PROFIL / FOTO", "EDIT PROFILE / PHOTO"));
        edit.setOnClickListener(v -> showProfileOptions());
        Button share = new Button(this);
        share.setText(tr("BAGIKAN PROFIL", "SHARE PROFILE"));
        share.setOnClickListener(v -> shareHunterProfile());
        buttons.addView(edit, new LinearLayout.LayoutParams(0, -2, 1));
        buttons.addView(share, new LinearLayout.LayoutParams(0, -2, 1));
        card.addView(buttons);

        page.addView(card, new LinearLayout.LayoutParams(-1, -2));
    }

    int rankAccentColor() {
        String hunterRank = rank();
        if ("S".equalsIgnoreCase(hunterRank)) return Color.rgb(255, 75, 95);
        if ("A".equalsIgnoreCase(hunterRank)) return Color.rgb(255, 170, 55);
        if ("B".equalsIgnoreCase(hunterRank)) return Color.rgb(190, 115, 255);
        if ("C".equalsIgnoreCase(hunterRank)) return Color.rgb(70, 190, 255);
        return BLUE;
    }

    void showHunterTitlePicker() {
        // Titles are selectable only after their matching achievement has been earned.
        String unlocked = save.getString("achievement_unlocked_ids", "");
        ArrayList<String> ids = new ArrayList<>();
        ArrayList<String> labels = new ArrayList<>();
        ids.add("ROOKIE HUNTER");
        labels.add("ROOKIE HUNTER");
        String[][] titleData = {
            {"first_level", "AWAKENED"},
            {"exp_500", "ENERGY CORE"},
            {"exp_2000", "ELITE HUNTER"},
            {"jog_first", "FIRST FOOTSTEP"},
            {"jog_10k", "TEN-KILOMETER PATH"},
            {"jog_50k", "SHADOW MARATHONER"}
        };
        for (String[] item : titleData) {
            if (java.util.Arrays.asList(unlocked.split(",")).contains(item[0])) {
                ids.add(item[1]);
                labels.add(item[1]);
            }
        }
        String current = save.getString("hunter_equipped_title", "ROOKIE HUNTER");
        int checked = Math.max(0, ids.indexOf(current));
        new AlertDialog.Builder(this)
            .setTitle(tr("PILIH GELAR HUNTER", "SELECT HUNTER TITLE"))
            .setSingleChoiceItems(labels.toArray(new String[0]), checked, (dialog, which) -> {
                save.edit().putString("hunter_equipped_title", ids.get(which)).commit();
                dialog.dismiss();
                buildUI();
                Toast.makeText(this, tr("Gelar Hunter diperbarui.", "Hunter title equipped."), Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton(tr("BATAL", "CANCEL"), null)
            .show();
    }

    String hunterId() {
        return String.format(Locale.US, "SL-%04d", Math.abs(hunterName.hashCode()) % 10000);
    }

    void showProfileOptions() {
        String[] choices = {tr("Ubah nama Hunter", "Change Hunter name"), tr("Pilih foto dari galeri", "Choose photo from gallery"), tr("Gunakan avatar Hunter bawaan", "Use default Hunter avatar")};
        new AlertDialog.Builder(this)
            .setTitle(tr("EDIT PROFIL HUNTER", "EDIT HUNTER PROFILE"))
            .setItems(choices, (dialog, which) -> {
                if (which == 0) editHunterName();
                else if (which == 1) pickAvatar();
                else {
                    avatarUri = "";
                    saveData();
                    buildUI();
                }
            }).show();
    }

    void editHunterName() {
        EditText nameInput = new EditText(this);
        nameInput.setSingleLine(true);
        nameInput.setText(hunterName.equals("HUNTER") ? "" : hunterName);
        nameInput.setHint(tr("Masukkan nama Hunter", "Enter Hunter name"));
        new AlertDialog.Builder(this)
            .setTitle(tr("NAMA HUNTER", "HUNTER NAME"))
            .setView(nameInput)
            .setNegativeButton(tr("BATAL", "CANCEL"), null)
            .setPositiveButton(tr("SIMPAN", "SAVE"), (d, w) -> {
                String value = nameInput.getText().toString().trim();
                if (!value.isEmpty()) {
                    hunterName = value;
                    saveData();
                    buildUI();
                }
            }).show();
    }

    void pickAvatar() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        startActivityForResult(intent, PICK_AVATAR);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null && data.getData() != null) {
            if (requestCode == EXPORT_HUNTER_DATA) {
                try {
                    OutputStream out = getContentResolver().openOutputStream(data.getData());
                    out.write(createHunterBackup().toString(2).getBytes("UTF-8"));
                    out.close();
                    Toast.makeText(this, tr("Cadangan berhasil disimpan. Pilih Google Drive untuk menyimpannya di cloud.", "Backup saved. Choose Google Drive to store it in the cloud."), Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    Toast.makeText(this, tr("Gagal membuat cadangan data.", "Could not create backup."), Toast.LENGTH_LONG).show();
                }
                return;
            }
            if (requestCode == IMPORT_HUNTER_DATA) {
                restoreHunterBackup(data.getData());
                return;
            }
        }
        if (requestCode == PICK_FOOD && resultCode == RESULT_OK && data != null && data.getData() != null) {
            scanNutritionLabel(data.getData());
            return;
        }
        if (requestCode == PICK_AVATAR && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                final int flags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                getContentResolver().takePersistableUriPermission(uri, flags);
            } catch (Exception ignored) { }
            avatarUri = uri.toString();
            saveData();
            buildUI();
        }
    }

    Bitmap getHunterAvatar() {
        if (!avatarUri.isEmpty()) {
            try {
                Bitmap selected = MediaStore.Images.Media.getBitmap(getContentResolver(), Uri.parse(avatarUri));
                if (selected != null) return Bitmap.createScaledBitmap(selected, 400, 400, true);
            } catch (Exception ignored) { }
        }
        Bitmap bitmap = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.rgb(5, 12, 35));
        canvas.drawRect(0, 0, 400, 400, paint);
        paint.setColor(Color.rgb(0, 170, 255));
        canvas.drawCircle(200, 145, 82, paint);
        paint.setColor(Color.rgb(10, 20, 45));
        canvas.drawOval(new RectF(95, 220, 305, 430), paint);
        paint.setColor(Color.WHITE);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        paint.setTextSize(46);
        canvas.drawText("HUNTER", 200, 365, paint);
        return bitmap;
    }

    void shareHunterProfile() {
        try {
            int width = 900, height = 1200;
            Bitmap card = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(card);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(Color.rgb(3, 8, 25));
            canvas.drawRect(0, 0, width, height, paint);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(5);
            paint.setColor(BLUE);
            canvas.drawRoundRect(new RectF(28, 28, width - 28, height - 28), 30, 30, paint);
            paint.setStyle(Paint.Style.FILL);

            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            paint.setColor(BLUE);
            paint.setTextSize(62);
            canvas.drawText("SOLO LEVELING", width / 2f, 115, paint);
            paint.setColor(Color.LTGRAY);
            paint.setTextSize(30);
            canvas.drawText("REAL LIFE HUNTER PROFILE", width / 2f, 165, paint);

            Bitmap avatar = getHunterAvatar();
            Bitmap scaled = Bitmap.createScaledBitmap(avatar, 340, 340, true);
            canvas.drawBitmap(scaled, (width - 340) / 2f, 205, null);

            paint.setColor(Color.WHITE);
            paint.setTextSize(54);
            canvas.drawText(hunterName, width / 2f, 620, paint);
            paint.setColor(BLUE);
            paint.setTextSize(34);
            canvas.drawText("HUNTER ID : " + hunterId(), width / 2f, 675, paint);

            paint.setTextAlign(Paint.Align.LEFT);
            paint.setColor(Color.WHITE);
            paint.setTextSize(42);
            int y = 765;
            String[] lines = {
                "RANK : " + rank(),
                "LEVEL : " + level,
                "TOTAL EXP : " + totalExp,
                "STR : " + str + "       AGI : " + agi,
                "VIT : " + vit + "       INT : " + intel
            };
            for (String line : lines) {
                canvas.drawText(line, 105, y, paint);
                y += 75;
            }
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setColor(BLUE);
            paint.setTextSize(27);
            canvas.drawText("TRAIN YOUR BODY. LEVEL UP YOUR LIFE.", width / 2f, 1120, paint);
            paint.setColor(Color.LTGRAY);
            paint.setTextSize(22);
            canvas.drawText("DEVELOPER: alfy luthfillah", width / 2f, 1160, paint);

            String path = MediaStore.Images.Media.insertImage(getContentResolver(), card, "Hunter_Profile_" + hunterName, "Solo Leveling Hunter Profile");
            if (path == null) throw new Exception("Gagal menyimpan gambar kartu.");
            Uri imageUri = Uri.parse(path);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("image/png");
            share.putExtra(Intent.EXTRA_STREAM, imageUri);
            share.putExtra(Intent.EXTRA_SUBJECT, "Hunter Profile - " + hunterName);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, "Bagikan Hunter Profile"));
        } catch (Exception e) {
            Toast.makeText(this, "Gagal membuat kartu: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    String todayKey() { return date(); }

    int readInt(String key, int fallback) { return save.getInt(key, fallback); }
    float readFloat(String key, float fallback) { return save.getFloat(key, fallback); }

    void addNutritionPanel() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(12, 12, 12, 12);
        card.setBackground(box(Color.rgb(10, 25, 50)));

        TextView intro = text("Atur target energi dan makro harian. Pilih CUTTING untuk defisit ringan atau BULKING untuk surplus ringan.", 13, Color.LTGRAY);
        card.addView(intro);

        RadioGroup goal = new RadioGroup(this);
        goal.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton cutting = new RadioButton(this);
        cutting.setText("CUTTING"); cutting.setTextColor(Color.WHITE); cutting.setId(1);
        RadioButton bulking = new RadioButton(this);
        bulking.setText("BULKING"); bulking.setTextColor(Color.WHITE); bulking.setId(2);
        goal.addView(cutting); goal.addView(bulking);
        String savedGoal = save.getString("nutritionGoal", "CUTTING");
        goal.check(savedGoal.equals("BULKING") ? 2 : 1);
        card.addView(goal);

        EditText weight = nutritionInput("Berat badan (kg)", "nutritionWeight", "70");
        EditText height = nutritionInput("Tinggi badan (cm)", "nutritionHeight", "170");
        EditText age = nutritionInput("Usia (tahun)", "nutritionAge", "25");
        EditText gender = nutritionInput("Jenis kelamin: M atau F", "nutritionGender", "M");
        card.addView(weight); card.addView(height); card.addView(age); card.addView(gender);

        Button calculate = new Button(this);
        calculate.setText("HITUNG TARGET HARIAN");
        calculate.setOnClickListener(v -> {
            try {
                float w = Float.parseFloat(weight.getText().toString().trim());
                float h = Float.parseFloat(height.getText().toString().trim());
                int a = Integer.parseInt(age.getText().toString().trim());
                String sex = gender.getText().toString().trim().toUpperCase(Locale.US);
                if (w < 25 || w > 300 || h < 100 || h > 250 || a < 15 || a > 100 || !(sex.equals("M") || sex.equals("F"))) throw new Exception("Periksa berat, tinggi, usia, dan jenis kelamin.");
                float bmr = 10f*w + 6.25f*h - 5f*a + (sex.equals("M") ? 5f : -161f);
                float maintenance = bmr * 1.45f;
                boolean bulk = goal.getCheckedRadioButtonId() == 2;
                int target = Math.round(maintenance + (bulk ? 250 : -300));
                save.edit().putString("nutritionGoal", bulk ? "BULKING" : "CUTTING")
                    .putFloat("nutritionWeight", w).putFloat("nutritionHeight", h)
                    .putInt("nutritionAge", a).putString("nutritionGender", sex)
                    .putInt("nutritionTarget", target).apply();
                buildUI();
            } catch (Exception e) {
                Toast.makeText(this, e.getMessage() == null ? "Data belum valid." : e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
        card.addView(calculate);

        int target = save.getInt("nutritionTarget", 0);
        int calories = save.getInt("mealCalories_" + todayKey(), 0);
        int protein = save.getInt("mealProtein_" + todayKey(), 0);
        int carbs = save.getInt("mealCarbs_" + todayKey(), 0);
        int fat = save.getInt("mealFat_" + todayKey(), 0);
        card.addView(text("MODE: " + save.getString("nutritionGoal", "BELUM DIATUR") +
            "\nTARGET: " + (target == 0 ? "Belum dihitung" : target + " kkal/hari") +
            "\nKONSUMSI HARI INI: " + calories + " kkal" +
            "\nPROTEIN: " + protein + " g  |  KARBO: " + carbs + " g  |  LEMAK: " + fat + " g" +
            (target > 0 ? "\nSISA: " + Math.max(0, target - calories) + " kkal" : "") +
            (save.contains("nutritionWeight") ? "\nPanduan protein: " + Math.round(save.getFloat("nutritionWeight", 70f) * 2f) + " g/hari (perkiraan)" : ""), 14, Color.WHITE));

        Button scan = new Button(this);
        scan.setText("PILIH FOTO / PINDAI LABEL + CATAT NUTRISI");
        scan.setOnClickListener(v -> {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            pick.addCategory(Intent.CATEGORY_OPENABLE); pick.setType("image/*");
            startActivityForResult(pick, PICK_FOOD);
        });
        card.addView(scan);

        Button manual = new Button(this);
        manual.setText("TAMBAH ASUPAN MANUAL");
        manual.setOnClickListener(v -> showMealEntry(""));
        card.addView(manual);

        String history = save.getString("mealHistory_" + todayKey(), "Belum ada makanan dicatat hari ini.");
        TextView log = text("CATATAN MAKAN HARI INI\n" + history, 13, Color.LTGRAY);
        log.setBackground(box(Color.rgb(8, 18, 38)));
        card.addView(log);
        page.addView(card);
    }

    EditText nutritionInput(String hint, String key, String fallback) {
        EditText e = new EditText(this);
        e.setSingleLine(true); e.setTextColor(Color.WHITE); e.setHintTextColor(Color.GRAY);
        e.setHint(hint); e.setText(save.contains(key) ? String.valueOf(save.getAll().get(key)) : fallback);
        e.setPadding(12, 5, 12, 5); e.setTextSize(14);
        e.setBackground(box(Color.rgb(12, 25, 45)));
        return e;
    }

    // Pindai teks pada label nutrisi dengan ML Kit OCR (berjalan di perangkat).
    // OCR membaca tulisan pada label; bukan mengenali kalori dari foto hidangan.
    void scanNutritionLabel(Uri imageUri) {
        Toast.makeText(this, "Memindai tulisan pada label nutrisi...", Toast.LENGTH_SHORT).show();
        try {
            InputImage image = InputImage.fromFilePath(this, imageUri);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            recognizer.process(image)
                .addOnSuccessListener(result -> {
                    String raw = result.getText();
                    recognizer.close();
                    NutritionValues values = parseNutritionText(raw);
                    showMealEntryWithValues(imageUri.toString(), values, raw);
                })
                .addOnFailureListener(error -> {
                    recognizer.close();
                    Toast.makeText(this, "Teks label tidak terbaca. Silakan isi manual.", Toast.LENGTH_LONG).show();
                    showMealEntryWithValues(imageUri.toString(), new NutritionValues(), "");
                });
        } catch (Exception e) {
            Toast.makeText(this, "Gagal membuka gambar. Isi nutrisi secara manual.", Toast.LENGTH_LONG).show();
            showMealEntryWithValues(imageUri.toString(), new NutritionValues(), "");
        }
    }

    static class NutritionValues {
        String calories = "";
        String protein = "";
        String carbs = "";
        String fat = "";
    }

    NutritionValues parseNutritionText(String raw) {
        NutritionValues out = new NutritionValues();
        if (raw == null) return out;
        String normalized = raw.replace(',', '.');
        out.calories = findNutritionValue(normalized, "(?i)(?:calories|calorie|energi|energy)\\s*[:：]?\\s*(\\d{1,4})\\s*(?:kcal|kkal)?");
        out.protein = findNutritionValue(normalized, "(?i)(?:protein)\\s*[:：]?\\s*(\\d+(?:\\.\\d+)?)\\s*g?");
        out.carbs = findNutritionValue(normalized, "(?i)(?:total\\s*)?(?:carbohydrate|carbohydrates|karbohidrat|carbs)\\s*[:：]?\\s*(\\d+(?:\\.\\d+)?)\\s*g?");
        out.fat = findNutritionValue(normalized, "(?i)(?:total\\s*)?(?:fat|lemak)\\s*[:：]?\\s*(\\d+(?:\\.\\d+)?)\\s*g?");
        return out;
    }

    String findNutritionValue(String text, String regex) {
        Matcher matcher = Pattern.compile(regex).matcher(text);
        if (matcher.find()) {
            String value = matcher.group(1);
            if (value != null && value.endsWith(".")) value = value.substring(0, value.length()-1);
            return value;
        }
        return "";
    }

    void showMealEntry(String photoUri) {
        showMealEntryWithValues(photoUri, new NutritionValues(), "");
    }

    void showMealEntryWithValues(String photoUri, NutritionValues detected, String rawText) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        EditText name = new EditText(this); name.setHint("Nama makanan");
        EditText kcal = new EditText(this); kcal.setHint("Kalori (kkal)"); kcal.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        EditText protein = new EditText(this); protein.setHint("Protein (gram)"); protein.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText carbs = new EditText(this); carbs.setHint("Karbohidrat (gram)"); carbs.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText fat = new EditText(this); fat.setHint("Lemak (gram)"); fat.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        kcal.setText(detected.calories); protein.setText(detected.protein); carbs.setText(detected.carbs); fat.setText(detected.fat);
        form.addView(name); form.addView(kcal); form.addView(protein); form.addView(carbs); form.addView(fat);
        String message = photoUri.isEmpty()
            ? "Isi nilai nutrisi sesuai porsi yang dimakan."
            : "OCR mencoba membaca label dan mengisi angka secara otomatis. Periksa kembali semua angka sebelum menyimpan; hasil pindai bisa keliru.";
        if (rawText != null && !rawText.trim().isEmpty()) {
            TextView preview = text("HASIL BACA LABEL:\n" + rawText, 11, Color.LTGRAY);
            preview.setMaxHeight(150);
            ScrollView previewScroll = new ScrollView(this);
            previewScroll.addView(preview);
            form.addView(previewScroll);
        }
        new AlertDialog.Builder(this).setTitle(photoUri.isEmpty() ? "CATAT ASUPAN" : "HASIL PINDAI LABEL NUTRISI")
            .setMessage(message)
            .setView(form).setNegativeButton(tr("BATAL", "CANCEL"), null)
            .setPositiveButton(tr("SIMPAN", "SAVE"), (d, w) -> {
                try {
                    String n = name.getText().toString().trim();
                    int c = Integer.parseInt(kcal.getText().toString().trim());
                    float p = Float.parseFloat(protein.getText().toString().trim());
                    float cb = Float.parseFloat(carbs.getText().toString().trim());
                    float f = Float.parseFloat(fat.getText().toString().trim());
                    if (n.isEmpty() || c < 0 || p < 0 || cb < 0 || f < 0) throw new Exception();
                    String key = todayKey();
                    String old = save.getString("mealHistory_" + key, "");
                    String entry = n + " — " + c + " kkal | P " + p + "g | K " + cb + "g | L " + f + "g";
                    save.edit().putInt("mealCalories_" + key, save.getInt("mealCalories_" + key, 0) + c)
                        .putInt("mealProtein_" + key, save.getInt("mealProtein_" + key, 0) + Math.round(p))
                        .putInt("mealCarbs_" + key, save.getInt("mealCarbs_" + key, 0) + Math.round(cb))
                        .putInt("mealFat_" + key, save.getInt("mealFat_" + key, 0) + Math.round(f))
                        .putString("mealHistory_" + key, old.isEmpty() ? entry : old + "\n" + entry).apply();
                    buildUI();
                } catch (Exception ex) {
                    Toast.makeText(this, "Isi nama dan semua angka nutrisi dengan benar.", Toast.LENGTH_LONG).show();
                }
            }).show();
    }

    void exerciseCard(
        String name,
        String target,
        int index,
        String session
    ) {

        String key = date() + "_" +
            index + "_" + session;

        boolean done = save.getBoolean(
            "done_" + key,false
        );

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(12,12,12,12);
        card.setBackground(box(
            Color.rgb(10,20,40)
        ));

        LinearLayout.LayoutParams cp =
            new LinearLayout.LayoutParams(-1,-2);

        cp.setMargins(0,8,0,8);

        TextView title = text(
            name,17,BLUE
        );

        title.setTypeface(null,Typeface.BOLD);
        card.addView(title);

        card.addView(text(
            "TARGET : " + target,
            13,Color.WHITE
        ));

        EditText weight = input(
            "Beban (kg)", "decimal"
        );

        EditText sets = input(
            "Jumlah set", "number"
        );

        EditText reps = input(
            "Repetisi / detik", "number"
        );

        card.addView(weight);
        card.addView(sets);
        card.addView(reps);

        Button saveButton = new Button(this);

        if(done) {
            saveButton.setText("SELESAI ✓");
            saveButton.setEnabled(false);
        } else {
            saveButton.setText("SIMPAN LATIHAN +10 EXP");
        }

        saveButton.setOnClickListener(v -> {

            String w = weight.getText().toString();
            String s = sets.getText().toString();
            String r = reps.getText().toString();

            if(w.isEmpty() || s.isEmpty() || r.isEmpty()) {
                Toast.makeText(this,
                    "Lengkapi semua data latihan!",
                    Toast.LENGTH_SHORT).show();
                return;
            }

            if(Float.parseFloat(w) < 0 ||
                Integer.parseInt(s) <= 0 ||
                Integer.parseInt(r) <= 0) {

                Toast.makeText(this,
                    "Masukkan data latihan yang valid!",
                    Toast.LENGTH_SHORT).show();
                return;
            }

            if (!claimQuestRewardOnce("done_" + key, 10, "TRAINING: " + name)) return;

            if(session.equals("PUSH")) {
                str++;
                vit++;
            } else if(session.equals("PULL")) {
                agi++;
                str++;
            } else {
                vit++;
                str++;
            }

            String old = save.getString(
                "history",""
            );

            String entry =
                "\n" + day() + " - " + name +
                "\nBeban: " + w + " kg" +
                " | Set: " + s +
                " | Repetisi: " + r +
                "\n----------------";

            save.edit()
                .putString("history",
                    entry + "\n" + old)
                .apply();

            saveData();

            Toast.makeText(this,
                "+10 EXP BERHASIL!",
                Toast.LENGTH_SHORT).show();

            buildUI();
        });

        card.addView(saveButton);

        page.addView(card,cp);
    }

    void awardSession(String session) {

        String key = "bonus_" + date() +
            "_" + session;

        if(!save.getBoolean(key,false)) {

            if (!claimQuestRewardOnce(key, 30, "TRAINING SESSION COMPLETE: " + session)) return;

            Toast.makeText(this,
                "SESI SELESAI! BONUS +30 EXP",
                Toast.LENGTH_LONG).show();
        }
    }

    void recovery() {

        TextView info = text(
            "Hari ini adalah waktu pemulihan.\n\n" +
            "• Peregangan ringan\n" +
            "• Mobility\n" +
            "• Istirahat yang cukup\n" +
            "• Pemulihan otot\n\n" +
            "Tidak perlu memaksakan latihan berat.",
            15,Color.WHITE
        );

        info.setBackground(box(
            Color.rgb(10,25,50)
        ));

        page.addView(info);

        Button button = new Button(this);

        String key = "recovery_" + date();

        if(save.getBoolean(key,false)) {
            button.setText("RECOVERY SELESAI ✓");
            button.setEnabled(false);
        } else {
            button.setText("SELESAIKAN RECOVERY +20 EXP");
        }

        button.setOnClickListener(v -> {

            if (!claimQuestRewardOnce(key, 20, "RECOVERY QUEST COMPLETE")) return;
            vit++;
            intel++;

            saveData();

            Toast.makeText(this,
                "RECOVERY SELESAI! +20 EXP",
                Toast.LENGTH_SHORT).show();

            buildUI();
        });

        page.addView(button);
    }
            }
