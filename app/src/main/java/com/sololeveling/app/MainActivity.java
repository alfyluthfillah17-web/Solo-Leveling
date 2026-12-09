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
import android.graphics.Movie;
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
    private static final int PICK_ALARM_AUDIO_REQUEST = 7421;


    SharedPreferences save;
    private Typeface hunterFontRegular, hunterFontBold;

    int level, exp, totalExp;
    int str, agi, vit, intel;

    LinearLayout page;
    String currentMenu = "SYSTEM";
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
    private android.media.MediaPlayer npcMockeryPlayer;
    private ToneGenerator systemTone;
    private android.media.Ringtone previewRingtone;

    private void stopTonePreview() {
        if (previewRingtone != null) {
            try { if (previewRingtone.isPlaying()) previewRingtone.stop(); } catch (Exception ignored) { }
            previewRingtone = null;
        }
    }
    boolean npcVoiceReady = false;
    static final int LOCATION_PERMISSION_REQUEST = 8801;
    static final int PRAYER_LOCATION_PERMISSION_REQUEST = 8802;
    static final int NOTIFICATION_PERMISSION_REQUEST = 8803;
    TextView prayerTimesView;
    static final int PICK_AVATAR = 2101;
    static final int PICK_FOOD = 2102;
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

    // Ikuti zona waktu lokal perangkat agar tanggal, quest, dan riwayat sesuai lokasi pengguna.
    TimeZone hunterTimeZone() { return TimeZone.getDefault(); }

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
        try {
            hunterFontRegular = Typeface.createFromAsset(getAssets(), "ClearSans-Regular.ttf");
            hunterFontBold = Typeface.createFromAsset(getAssets(), "ClearSans-Bold.ttf");
        } catch (Exception fontError) {
            hunterFontRegular = Typeface.create("sans-serif", Typeface.NORMAL);
            hunterFontBold = Typeface.create("sans-serif", Typeface.BOLD);
        }

        loadData();
        applyNotificationDestination(getIntent());
        ReminderScheduler.createChannels(this);
        ReminderScheduler.scheduleDailyQuestReminder(this);
        ReminderScheduler.schedulePrayerReminders(this);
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
        title.setTypeface(hunterTypeface(true));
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
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_ALARM_AUDIO_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri selected = data.getData();
            try {
                int flags = data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION;
                getContentResolver().takePersistableUriPermission(selected, flags);
                save.edit().putString("custom_notification_tone_uri", selected.toString()).apply();
                ReminderScheduler.createChannels(this);
                Toast.makeText(this, tr("Nada dari penyimpanan berhasil dipilih.", "Storage tone selected successfully."), Toast.LENGTH_LONG).show();
                showSettingsMenu();
            } catch (Exception ex) {
                android.util.Log.e("HunterSettings", "Gagal menyimpan akses nada", ex);
                Toast.makeText(this, tr("Tidak dapat menggunakan file ini.", "Unable to use this audio file."), Toast.LENGTH_LONG).show();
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
        bg.setCornerRadius(7);
        bg.setStroke(1, Color.rgb(0,190,255));
        return bg;
    }

    private Typeface hunterTypeface(boolean bold) {
        Typeface selected = bold ? hunterFontBold : hunterFontRegular;
        return selected != null ? selected : Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL);
    }

    TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setTypeface(hunterTypeface(false));
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(10, 12, 10, 12);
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
        // Refresh local-time alarms whenever the app returns to foreground.
        ReminderScheduler.createChannels(this);
        ReminderScheduler.scheduleDailyQuestReminder(this);
        ReminderScheduler.schedulePrayerReminders(this);
        ReminderScheduler.scheduleFailureChecks(this);
        if (clockView != null) {
            clockHandler.removeCallbacks(clockTick);
            clockHandler.post(clockTick);
        }
        if (joggingMap != null) {
            try { joggingMap.onResume(); } catch (Exception ignored) { }
        }
    }

    @Override protected void onPause() {
        stopTonePreview();
        activityResumed = false;
        clockHandler.removeCallbacks(clockTick);
        if (joggingMap != null) {
            try { joggingMap.onPause(); } catch (Exception ignored) { }
        }
        super.onPause();
    }

    @Override protected void onDestroy() {
        stopTonePreview();
        if (systemTone != null) {
            try { systemTone.release(); } catch (Exception ignored) { }
            systemTone = null;
        }
        if (joggingPoints.size() > 0) saveJoggingDraft();
        clockHandler.removeCallbacks(clockTick);
        try { unregisterReceiver(jogReceiver); } catch (IllegalArgumentException ignored) { }
        stopNpcMockeryAudio();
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

    // ===== SOLO LEVELING V5 : HOLOGRAPHIC INTERFACE =====
    private void applyHunterFont(View view) {
        if (view instanceof TextView) {
            TextView label = (TextView) view;
            Typeface old = label.getTypeface();
            boolean bold = old != null && (old.getStyle() & Typeface.BOLD) != 0;
            label.setTypeface(hunterTypeface(bold));
        }
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) applyHunterFont(group.getChildAt(i));
        }
    }

    void buildUI() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.TRANSPARENT);
        scroll.setClipToPadding(false);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(12), dp(12), dp(8));
        root.setBackgroundColor(Color.TRANSPARENT);
        scroll.addView(root);

        // Header mengikuti referensi final: emblem, judul, notifikasi, dan pengaturan.
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        Button bell = holoButton("♧"); bell.setTextSize(20); bell.setMinWidth(dp(42));
        bell.setOnClickListener(v -> showSystemPopup(tr("NOTIFIKASI", "NOTIFICATIONS"),
            tr("Notifikasi Hunter System akan muncul di sini.", "Hunter System notifications will appear here.")));
        header.addView(bell, new LinearLayout.LayoutParams(dp(44), dp(42)));
        LinearLayout brandBox = new LinearLayout(this);
        brandBox.setOrientation(LinearLayout.VERTICAL);
        brandBox.setGravity(Gravity.CENTER);
        TextView brand = text("✦  S O L O   L E V E L I N G  ✦", 19, Color.WHITE);
        brand.setGravity(Gravity.CENTER); brand.setTypeface(hunterTypeface(true));
        brand.setLetterSpacing(0.10f); brand.setShadowLayer(dp(10), 0, 0, BLUE);
        brandBox.addView(brand);
        TextView sub = text("H U N T E R   S Y S T E M", 9, Color.rgb(120, 210, 255));
        sub.setGravity(Gravity.CENTER); brandBox.addView(sub);
        header.addView(brandBox, new LinearLayout.LayoutParams(0, -2, 1f));
        Button settings = holoButton("⚙"); settings.setTextSize(20); settings.setMinWidth(dp(42));
        settings.setOnClickListener(v -> { currentMenu = "SETTINGS"; buildUI(); });
        header.addView(settings, new LinearLayout.LayoutParams(dp(44), dp(42)));
        root.addView(header);
        TextView tagline = text("REAL LIFE SYSTEM  //  HUNTER INTERFACE", 10, Color.rgb(0, 205, 255));
        tagline.setGravity(Gravity.CENTER); tagline.setPadding(0, dp(4), 0, dp(10));
        root.addView(tagline);

        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(0, dp(2), 0, dp(4));
        root.addView(page, new LinearLayout.LayoutParams(-1, -2));

        if ("SYSTEM".equals(currentMenu)) {
            showFinalDashboard();
        } else {
            showMenuContent();
        }
        root.addView(buildBottomNavigation(), new LinearLayout.LayoutParams(-1, dp(58)));

        applyHunterFont(root);
        FrameLayout stage = new FrameLayout(this);
        stage.setBackgroundColor(Color.rgb(1, 5, 16));
        stage.addView(new AuraOverlayView(this), new FrameLayout.LayoutParams(-1, -1));
        stage.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        HologramTransitionView transition = new HologramTransitionView(this);
        stage.addView(transition, new FrameLayout.LayoutParams(-1, -1));
        setContentView(stage);
        applySystemClickAnimations(scroll);
        scroll.setAlpha(0f); scroll.setScaleX(0.985f); scroll.setScaleY(0.985f);
        scroll.setTranslationY(dp(10));
        scroll.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
            .setDuration(motionDuration(360)).start();
        transition.play();
    }

    private LinearLayout buildBottomNavigation() {
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(dp(3), dp(4), dp(3), dp(2));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.argb(235, 3, 18, 39), Color.argb(245, 1, 7, 20)});
        bg.setCornerRadius(dp(13)); bg.setStroke(dp(1), Color.rgb(0, 110, 185));
        bar.setBackground(bg);
        String[] labels = {"⌂\n" + tr("Beranda", "Home"), "⚔\n" + tr("Quest", "Quest"),
            "✦\n" + tr("Sistem", "System"), "◷\n" + tr("Riwayat", "History"),
            "♙\n" + tr("Profil", "Profile")};
        String[] keys = {"SYSTEM", "QUEST", "SYSTEM", "HISTORY", "STATUS"};
        for (int i = 0; i < labels.length; i++) {
            final String key = keys[i];
            TextView item = text(labels[i], 10, currentMenu.equals(key) ? Color.rgb(65, 220, 255) : Color.rgb(190, 220, 245));
            item.setGravity(Gravity.CENTER); item.setLineSpacing(0f, 0.92f);
            if (currentMenu.equals(key)) item.setShadowLayer(dp(9), 0, 0, Color.rgb(0, 150, 255));
            item.setOnClickListener(v -> { currentMenu = key; buildUI(); });
            bar.addView(item, new LinearLayout.LayoutParams(0, -1, 1f));
        }
        return bar;
    }

    private void showFinalDashboard() {
        // MODERN HOLOGRAPHIC HUNTER DASHBOARD
        TextView eyebrow = text("HUNTER NETWORK  /  ONLINE", 10, Color.rgb(76, 205, 255));
        eyebrow.setLetterSpacing(0.18f);
        eyebrow.setGravity(Gravity.CENTER);
        eyebrow.setPadding(0, dp(2), 0, dp(12));
        page.addView(eyebrow);

        // Primary identity panel
        HoloFrameLayout identity = panel(null, false);
        identity.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout identityRow = new LinearLayout(this);
        identityRow.setGravity(Gravity.CENTER_VERTICAL);
        identityRow.setOrientation(LinearLayout.HORIZONTAL);

        FrameLayout avatarWrap = new FrameLayout(this);
        GradientDrawable avatarHalo = new GradientDrawable();
        avatarHalo.setShape(GradientDrawable.OVAL);
        avatarHalo.setColor(Color.rgb(3, 27, 52));
        avatarHalo.setStroke(dp(2), Color.rgb(0, 190, 255));
        avatarWrap.setBackground(avatarHalo);
        avatarWrap.setPadding(dp(4), dp(4), dp(4), dp(4));
        ImageView avatar = new ImageView(this);
        avatar.setImageBitmap(getHunterAvatar());
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        avatar.setBackground(box(Color.rgb(2, 13, 29)));
        avatarWrap.addView(avatar, new FrameLayout.LayoutParams(dp(68), dp(68), Gravity.CENTER));
        identityRow.addView(avatarWrap, new LinearLayout.LayoutParams(dp(78), dp(78)));

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(12), 0, 0, 0);
        info.addView(text("HUNTER IDENTIFICATION", 9, Color.rgb(90, 195, 245)));
        TextView hunterNameLabel = text(hunterName, 19, Color.WHITE);
        hunterNameLabel.setTypeface(hunterTypeface(true));
        hunterNameLabel.setShadowLayer(dp(8), 0, 0, Color.rgb(0, 135, 255));
        info.addView(hunterNameLabel);
        info.addView(text(hunterId() + "   /   " + rank(), 10, Color.rgb(155, 210, 240)));
        info.addView(text("LEVEL  " + String.format(Locale.US, "%02d", level), 12, Color.rgb(75, 220, 255)));
        identityRow.addView(info, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView crest = text("◇", 34, Color.rgb(80, 210, 255));
        crest.setShadowLayer(dp(14), 0, 0, Color.BLUE);
        crest.setGravity(Gravity.CENTER);
        identityRow.addView(crest, new LinearLayout.LayoutParams(dp(40), dp(60)));
        identity.addView(identityRow);
        View separator = new View(this);
        separator.setBackgroundColor(Color.rgb(0, 100, 160));
        LinearLayout.LayoutParams sepLp = new LinearLayout.LayoutParams(-1, dp(1));
        sepLp.setMargins(0, dp(10), 0, dp(8));
        identity.addView(separator, sepLp);

        LinearLayout expHeader = new LinearLayout(this);
        expHeader.setGravity(Gravity.CENTER_VERTICAL);
        expHeader.addView(text("EXPERIENCE POINTS", 9, Color.rgb(95, 205, 255)),
            new LinearLayout.LayoutParams(0, -2, 1f));
        expHeader.addView(text(exp + " / " + expRequiredForLevel(), 10, Color.WHITE));
        identity.addView(expHeader);
        ProgressBar expBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        expBar.setMax(Math.max(1, expRequiredForLevel()));
        expBar.setProgress(Math.min(exp, expRequiredForLevel()));
        expBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.rgb(0, 205, 255)));
        expBar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(15, 42, 68)));
        LinearLayout.LayoutParams expLp = new LinearLayout.LayoutParams(-1, dp(7));
        expLp.setMargins(0, dp(6), 0, dp(2));
        identity.addView(expBar, expLp);
        page.addView(identity, matchParent());

        // Compact system metrics
        TextView statusTitle = text("◈  LIVE HUNTER PARAMETERS", 11, Color.rgb(85, 205, 255));
        statusTitle.setTypeface(hunterTypeface(true));
        statusTitle.setLetterSpacing(0.08f);
        statusTitle.setPadding(dp(3), dp(16), 0, dp(7));
        page.addView(statusTitle);

        HoloFrameLayout metrics = panel(null, false);
        metrics.setPadding(dp(5), dp(10), dp(5), dp(10));
        LinearLayout metricRow1 = new LinearLayout(this);
        metricRow1.setOrientation(LinearLayout.HORIZONTAL);
        addDashboardStat(metricRow1, "♥", "HP", "100/100");
        addDashboardStat(metricRow1, "ϟ", "MP", "50/50");
        addDashboardStat(metricRow1, "⚔", "STR", String.valueOf(str));
        addDashboardStat(metricRow1, "➤", "AGI", String.valueOf(agi));
        LinearLayout metricRow2 = new LinearLayout(this);
        metricRow2.setOrientation(LinearLayout.HORIZONTAL);
        addDashboardStat(metricRow2, "◈", "VIT", String.valueOf(vit));
        addDashboardStat(metricRow2, "⌘", "INT", String.valueOf(intel));
        addDashboardStat(metricRow2, "◎", "PER", String.valueOf(save.getInt("per", 5)));
        addDashboardStat(metricRow2, "✧", "RANK", rank());
        metrics.addView(metricRow1);
        View metricDivider = new View(this);
        metricDivider.setBackgroundColor(Color.rgb(0, 75, 125));
        LinearLayout.LayoutParams md = new LinearLayout.LayoutParams(-1, dp(1));
        md.setMargins(dp(5), dp(8), dp(5), dp(8));
        metrics.addView(metricDivider, md);
        metrics.addView(metricRow2);
        page.addView(metrics, matchParent());

        TextView accessTitle = text("◈  SYSTEM MODULES", 11, Color.rgb(85, 205, 255));
        accessTitle.setTypeface(hunterTypeface(true));
        accessTitle.setLetterSpacing(0.08f);
        accessTitle.setPadding(dp(3), dp(16), 0, dp(7));
        page.addView(accessTitle);

        String[] tileNames = {"Training Quest", "Prayer Quest", "Jogging Tracker", "Inventory",
            "Hunter Analytics", "Quest History", "Hunter Status", "System Settings"};
        String[] tileIcons = {"⌁", "☾", "➤", "▦", "◫", "▤", "◇", "⚙"};
        String[] destinations = {"TRAINING", "PRAYER", "JOGGING", "INVENTORY",
            "ANALYTICS", "HISTORY", "STATUS", "SETTINGS"};
        android.widget.GridLayout grid = new android.widget.GridLayout(this);
        grid.setColumnCount(2);
        grid.setUseDefaultMargins(false);
        for (int i = 0; i < tileNames.length; i++) {
            final String destination = destinations[i];
            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.HORIZONTAL);
            tile.setGravity(Gravity.CENTER_VERTICAL);
            tile.setPadding(dp(12), dp(10), dp(8), dp(10));
            GradientDrawable tileBg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.rgb(5, 31, 58), Color.rgb(2, 13, 29)});
            tileBg.setCornerRadius(dp(8));
            tileBg.setStroke(dp(1), Color.rgb(0, 105, 165));
            tile.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(Color.argb(70, 0, 190, 255)), tileBg, null));

            TextView icon = text(tileIcons[i], 24, Color.rgb(75, 210, 255));
            icon.setGravity(Gravity.CENTER);
            icon.setShadowLayer(dp(8), 0, 0, Color.BLUE);
            tile.addView(icon, new LinearLayout.LayoutParams(dp(36), dp(42)));
            LinearLayout tileText = new LinearLayout(this);
            tileText.setOrientation(LinearLayout.VERTICAL);
            tileText.setPadding(dp(7), 0, 0, 0);
            tileText.addView(text(tileNames[i], 11, Color.WHITE));
            tileText.addView(text("OPEN MODULE  ›", 8, Color.rgb(75, 165, 210)));
            tile.addView(tileText, new LinearLayout.LayoutParams(0, -2, 1f));
            tile.setOnClickListener(v -> { currentMenu = destination; buildUI(); });

            android.widget.GridLayout.LayoutParams glp = new android.widget.GridLayout.LayoutParams();
            glp.width = 0;
            glp.height = dp(68);
            glp.columnSpec = android.widget.GridLayout.spec(i % 2, 1f);
            glp.rowSpec = android.widget.GridLayout.spec(i / 2);
            glp.setMargins(dp(3), dp(3), dp(3), dp(3));
            grid.addView(tile, glp);
        }
        LinearLayout.LayoutParams gridLp = new LinearLayout.LayoutParams(-1, -2);
        gridLp.setMargins(-dp(3), dp(2), -dp(3), dp(8));
        page.addView(grid, gridLp);

        LinearLayout daily = new LinearLayout(this);
        daily.setGravity(Gravity.CENTER_VERTICAL);
        daily.setPadding(dp(12), dp(11), dp(12), dp(11));
        GradientDrawable dailyBg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{Color.rgb(5, 44, 76), Color.rgb(2, 13, 30)});
        dailyBg.setCornerRadius(dp(8));
        dailyBg.setStroke(dp(1), Color.rgb(0, 175, 235));
        daily.setBackground(dailyBg);
        TextView questIcon = text("▣", 25, Color.rgb(75, 220, 255));
        daily.addView(questIcon);
        LinearLayout dailyText = new LinearLayout(this);
        dailyText.setOrientation(LinearLayout.VERTICAL);
        dailyText.setPadding(dp(10), 0, 0, 0);
        dailyText.addView(text("DAILY QUEST PROTOCOL", 11, Color.WHITE));
        dailyText.addView(text(tr("Selesaikan misi hari ini untuk memperoleh EXP.",
            "Complete today's missions to earn EXP."), 9, Color.rgb(165, 205, 230)));
        daily.addView(dailyText, new LinearLayout.LayoutParams(0, -2, 1f));
        daily.addView(text("ACCESS  ›", 9, Color.rgb(80, 220, 255)));
        daily.setOnClickListener(v -> { currentMenu = "QUEST"; buildUI(); });
        LinearLayout.LayoutParams dailyLp = new LinearLayout.LayoutParams(-1, -2);
        dailyLp.setMargins(0, dp(4), 0, dp(10));
        page.addView(daily, dailyLp);
    }

    private LinearLayout.LayoutParams matchParent() { return new LinearLayout.LayoutParams(-1, -2); }

    private void addDashboardStat(LinearLayout row, String icon, String label, String value) {
        LinearLayout item = new LinearLayout(this); item.setOrientation(LinearLayout.VERTICAL); item.setGravity(Gravity.CENTER);
        item.addView(text(icon, 17, Color.rgb(90, 215, 255)));
        item.addView(text(label, 10, Color.rgb(160, 220, 250)));
        item.addView(text(value, 10, Color.WHITE));
        row.addView(item, new LinearLayout.LayoutParams(0, -2, 1f));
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
        b.setAllCaps(false);
        b.setTypeface(hunterTypeface(true));
        GradientDrawable buttonBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.rgb(8, 34, 66), Color.rgb(3, 14, 34)});
        buttonBg.setCornerRadius(dp(10));
        buttonBg.setStroke(dp(1), Color.rgb(0, 145, 215));
        b.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(Color.argb(75, 40, 195, 255)), buttonBg, null));
        b.setPadding(dp(5), dp(2), dp(5), dp(2));
        return b;
    }

    HoloFrameLayout panel(String title) {
        return panel(title, true);
    }

    // Membuat panel yang dapat ditempatkan di dalam panel lain tanpa
    // otomatis menambahkannya ke halaman utama.
    HoloFrameLayout panel(String title, boolean attachToPage) {
        HoloFrameLayout frame = new HoloFrameLayout(this);
        frame.setPadding(14, 14, 14, 14);
        if (title != null && !title.isEmpty()) {
            TextView heading = text("◈  " + title.toUpperCase(Locale.ROOT), 17, BLUE);
            heading.setTypeface(hunterTypeface(true));
            heading.setGravity(Gravity.CENTER);
            frame.addView(heading);
            View line = new View(this);
            line.setBackgroundColor(Color.rgb(0, 115, 190));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 1);
            lp.setMargins(4, 3, 4, 8);
            frame.addView(line, lp);
        }
        if (attachToPage) {
            LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
            fp.setMargins(0, 5, 0, 10);
            page.addView(frame, fp);
        }
        return frame;
    }

    void addPanelText(LinearLayout target, String value, int size, int color) {
        TextView t = text(value, size, color);
        target.addView(t);
    }

    // Panel pengaturan statis: menghindari beberapa HoloFrameLayout animasi
    // bersamaan pada satu layar agar rendering Settings lebih ringan.
    private LinearLayout settingsSection(String title) {
        LinearLayout section = new LinearLayout(this);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setPadding(12, 10, 12, 10);
        section.setBackground(box(Color.rgb(4, 18, 40)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 6, 0, 8);
        section.setLayoutParams(lp);
        if (title != null && !title.isEmpty()) {
            TextView heading = text("◈  " + title.toUpperCase(Locale.ROOT), 14, BLUE);
            heading.setTypeface(hunterTypeface(true));
            heading.setGravity(Gravity.CENTER);
            section.addView(heading);
        }
        return section;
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
            case "HISTORY": showHistoryMenu(); break;
            case "PROFILE": showStatusMenu(); break;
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
        if (page == null) {
            android.util.Log.e("HunterSettings", "Container halaman Settings belum tersedia");
            return;
        }

        // Bersihkan konten lama, lalu render halaman Settings secara langsung.
        // Tidak memakai HoloFrameLayout/panel() agar tidak bergantung pada
        // mekanisme attach otomatis yang sebelumnya membingungkan.
        page.removeAllViews();

        try {
            TextView title = text("◈  " + tr("PENGATURAN SISTEM", "SYSTEM SETTINGS"), 19, BLUE);
            title.setGravity(Gravity.CENTER);
            title.setTypeface(hunterTypeface(true));
            page.addView(title, new LinearLayout.LayoutParams(-1, -2));

            addPanelText(page,
                tr("Semua pilihan disimpan otomatis pada perangkat ini.",
                   "All preferences are saved automatically on this device."),
                12, Color.LTGRAY);

            // Bahasa
            LinearLayout languageSection = settingsSection(tr("BAHASA", "LANGUAGE"));
            Button idButton = holoButton("🇮🇩  BAHASA INDONESIA");
            Button enButton = holoButton("🇬🇧  ENGLISH");
            idButton.setOnClickListener(v -> setLanguage("id"));
            enButton.setOnClickListener(v -> setLanguage("en"));
            languageSection.addView(idButton);
            languageSection.addView(enButton);
            addPanelText(languageSection,
                tr("Bahasa aktif: ", "Active language: ") +
                (language.equals("id") ? "Bahasa Indonesia" : "English"),
                12, BLUE);
            page.addView(languageSection);

            // Efek sistem
            LinearLayout feedback = settingsSection(tr("EFEK SISTEM", "SYSTEM FEEDBACK"));
            addSettingsCheck(feedback,
                tr("Suara efek sistem", "System sound effects"),
                "system_sound_enabled", true);
            addSettingsCheck(feedback,
                tr("Getaran / haptic feedback", "Vibration / haptic feedback"),
                "haptic_enabled", true);
            page.addView(feedback);

            // Performa
            LinearLayout performance = settingsSection(tr("PERFORMA & ANIMASI", "PERFORMANCE & ANIMATION"));
            addSettingsCheck(performance,
                tr("Kurangi animasi", "Reduce motion"),
                "reduce_motion", false);
            addSettingsCheck(performance,
                tr("Mode hemat baterai Hunter", "Hunter battery saver"),
                "hunter_battery_saver", false);
            page.addView(performance);

            // Nada
            LinearLayout toneSection = settingsSection(tr("NADA ALARM & NOTIFIKASI", "ALARM & NOTIFICATION TONE"));
            addPanelText(toneSection,
                tr("Pilih nada untuk notifikasi berikutnya.", "Choose the tone for future notifications."),
                12, Color.WHITE);
            final String[] toneLabels = language.equals("id")
                ? new String[]{"Alarm bawaan", "Notifikasi bawaan", "Nada dering bawaan", "Senyap"}
                : new String[]{"Default alarm", "Default notification", "Default ringtone", "Silent"};
            final String[] toneValues = {"alarm", "notification", "ringtone", "silent"};
            Spinner toneSpinner = new Spinner(this);
            ArrayAdapter<String> toneAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, toneLabels);
            toneAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            toneSpinner.setAdapter(toneAdapter);
            String storedTone = save.getString("notification_tone", "alarm");
            int toneIndex = 0;
            for (int i = 0; i < toneValues.length; i++) {
                if (toneValues[i].equals(storedTone)) toneIndex = i;
            }
            toneSpinner.setSelection(toneIndex);
            toneSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                boolean firstSelection = true;
                @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    if (firstSelection) { firstSelection = false; return; }
                    if (position >= 0 && position < toneValues.length) {
                        save.edit().putString("notification_tone", toneValues[position]).apply();
                        Toast.makeText(MainActivity.this,
                            tr("Pilihan nada disimpan.", "Tone preference saved."),
                            Toast.LENGTH_SHORT).show();
                    }
                }
                @Override public void onNothingSelected(AdapterView<?> parent) { }
            });
            toneSection.addView(toneSpinner);

            Button chooseStoredTone = holoButton(tr("♪  PILIH NADA DARI PENYIMPANAN", "♪  CHOOSE TONE FROM STORAGE"));
            chooseStoredTone.setOnClickListener(v -> {
                Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                pick.addCategory(Intent.CATEGORY_OPENABLE);
                pick.setType("audio/*");
                pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                try { startActivityForResult(pick, PICK_ALARM_AUDIO_REQUEST); }
                catch (Exception ex) {
                    Toast.makeText(this, tr("Pemilih file tidak tersedia.", "File picker unavailable."), Toast.LENGTH_SHORT).show();
                }
            });
            toneSection.addView(chooseStoredTone);
            String savedCustomTone = save.getString("custom_notification_tone_uri", "");
            if (savedCustomTone != null && !savedCustomTone.isEmpty()) {
                addPanelText(toneSection, tr("Nada khusus tersimpan.", "Custom tone saved."), 12, BLUE);
                Button clearCustomTone = holoButton(tr("GUNAKAN PILIHAN NADA BAWAAN", "USE BUILT-IN TONE OPTIONS"));
                clearCustomTone.setOnClickListener(v -> {
                    save.edit().remove("custom_notification_tone_uri").apply();
                    ReminderScheduler.createChannels(this);
                    Toast.makeText(this, tr("Nada khusus dihapus.", "Custom tone cleared."), Toast.LENGTH_SHORT).show();
                    showSettingsMenu();
                });
                toneSection.addView(clearCustomTone);
            }

            Button testTone = holoButton(tr("▶  UJI NADA", "▶  TEST TONE"));
            Button stopTone = holoButton(tr("■  BERHENTI", "■  STOP"));
            stopTone.setEnabled(false);
            stopTone.setAlpha(0.55f);
            stopTone.setOnClickListener(v -> {
                stopTonePreview();
                stopTone.setEnabled(false);
                stopTone.setAlpha(0.55f);
                testTone.setEnabled(true);
                Toast.makeText(this, tr("Uji nada dihentikan.", "Tone preview stopped."),
                    Toast.LENGTH_SHORT).show();
            });
            testTone.setOnClickListener(v -> {
                stopTonePreview();
                stopTone.setEnabled(false);
                stopTone.setAlpha(0.55f);
                int pos = toneSpinner.getSelectedItemPosition();
                if (pos < 0 || pos >= toneValues.length) pos = 0;
                String selected = toneValues[pos];
                if ("silent".equals(selected)) {
                    Toast.makeText(this, tr("Mode senyap dipilih.", "Silent mode selected."),
                        Toast.LENGTH_SHORT).show();
                    return;
                }
                int type = "ringtone".equals(selected)
                    ? android.media.RingtoneManager.TYPE_RINGTONE
                    : ("notification".equals(selected)
                        ? android.media.RingtoneManager.TYPE_NOTIFICATION
                        : android.media.RingtoneManager.TYPE_ALARM);
                try {
                    String customUri = save.getString("custom_notification_tone_uri", "");
                    Uri uri = (customUri != null && !customUri.isEmpty())
                        ? Uri.parse(customUri) : android.media.RingtoneManager.getDefaultUri(type);
                    if (uri == null) {
                        Toast.makeText(this, tr("Nada tidak tersedia.", "Tone unavailable."),
                            Toast.LENGTH_SHORT).show();
                        return;
                    }
                    previewRingtone = android.media.RingtoneManager.getRingtone(this, uri);
                    if (previewRingtone != null) {
                        previewRingtone.play();
                        stopTone.setEnabled(true);
                        stopTone.setAlpha(1.0f);
                    } else {
                        Toast.makeText(this, tr("Nada tidak tersedia.", "Tone unavailable."),
                            Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception ex) {
                    previewRingtone = null;
                    android.util.Log.e("HunterSettings", "Gagal memutar nada", ex);
                    Toast.makeText(this, tr("Tidak dapat memutar nada.", "Unable to play tone."),
                        Toast.LENGTH_SHORT).show();
                }
            });
            toneSection.addView(testTone);
            toneSection.addView(stopTone);
            page.addView(toneSection);

            // Pengingat
            LinearLayout reminders = settingsSection(tr("PENGINGAT QUEST", "QUEST REMINDERS"));
            addSettingsCheck(reminders,
                tr("Pengingat salat", "Prayer reminders"),
                "prayer_reminders_enabled", true);
            addSettingsCheck(reminders,
                tr("Pengingat Main Quest & Daily Side Quest", "Main Quest & Daily Side Quest reminders"),
                "quest_reminders_enabled", true);

            Button reminderTime = holoButton(tr("⏰  ATUR JAM PENGINGAT QUEST", "⏰  SET QUEST REMINDER TIME"));
            reminderTime.setOnClickListener(v -> {
                int hour = save.getInt("quest_reminder_hour", 18);
                int minute = save.getInt("quest_reminder_minute", 0);
                new TimePickerDialog(this, (picker, h, m) -> {
                    save.edit().putInt("quest_reminder_hour", h)
                        .putInt("quest_reminder_minute", m).apply();
                    try {
                        ReminderScheduler.scheduleDailyQuestReminder(this);
                    } catch (RuntimeException ex) {
                        android.util.Log.e("HunterSettings", "Gagal menjadwalkan quest", ex);
                    }
                    Toast.makeText(this,
                        String.format(Locale.getDefault(), "%02d:%02d", h, m),
                        Toast.LENGTH_SHORT).show();
                }, hour, minute, true).show();
            });
            reminders.addView(reminderTime);

            Button notificationPermission = holoButton(
                tr("AKTIFKAN IZIN NOTIFIKASI", "ENABLE NOTIFICATION PERMISSION"));
            notificationPermission.setOnClickListener(v -> {
                if (android.os.Build.VERSION.SDK_INT >= 33 &&
                    checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                        NOTIFICATION_PERMISSION_REQUEST);
                } else {
                    Toast.makeText(this,
                        tr("Izin notifikasi sudah aktif.", "Notification permission is already enabled."),
                        Toast.LENGTH_SHORT).show();
                }
            });
            reminders.addView(notificationPermission);

            Button exactAlarmPermission = holoButton(
                tr("IZINKAN ALARM TEPAT WAKTU", "ALLOW PRECISE ALARMS"));
            exactAlarmPermission.setOnClickListener(v -> {
                if (android.os.Build.VERSION.SDK_INT >= 31) {
                    android.app.AlarmManager alarmManager = (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
                    if (alarmManager != null && !alarmManager.canScheduleExactAlarms()) {
                        try {
                            Intent intent = new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:" + getPackageName()));
                            startActivity(intent);
                        } catch (Exception ex) {
                            Toast.makeText(this, tr("Buka Pengaturan > Aplikasi > Akses khusus > Alarm & pengingat.",
                                "Open Settings > Apps > Special app access > Alarms & reminders."), Toast.LENGTH_LONG).show();
                        }
                    } else {
                        ReminderScheduler.scheduleDailyQuestReminder(this);
                        ReminderScheduler.schedulePrayerReminders(this);
                        ReminderScheduler.scheduleFailureChecks(this);
                        Toast.makeText(this, tr("Alarm tepat waktu sudah diizinkan.", "Precise alarms are already allowed."), Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this, tr("Perangkat ini tidak memerlukan izin alarm khusus.", "This Android version does not require special alarm access."), Toast.LENGTH_SHORT).show();
                }
            });
            reminders.addView(exactAlarmPermission);
            page.addView(reminders);

            TextView footer = text(
                tr("PENGATURAN TERSIMPAN OTOMATIS", "SETTINGS ARE SAVED AUTOMATICALLY"),
                11, BLUE);
            footer.setGravity(Gravity.CENTER);
            page.addView(footer);

        } catch (Exception error) {
            android.util.Log.e("HunterSettings", "Gagal merender Settings", error);
            page.removeAllViews();
            TextView errorTitle = text(
                tr("PENGATURAN GAGAL DIMUAT", "SETTINGS FAILED TO LOAD"), 17, Color.WHITE);
            errorTitle.setGravity(Gravity.CENTER);
            page.addView(errorTitle);
            TextView errorMessage = text(
                error.getClass().getSimpleName() + ": " + String.valueOf(error.getMessage()),
                12, Color.LTGRAY);
            page.addView(errorMessage);
            Button retry = holoButton(tr("COBA LAGI", "TRY AGAIN"));
            retry.setOnClickListener(v -> showSettingsMenu());
            page.addView(retry);
        }
    }

    private void addSettingsCheck(LinearLayout target, String label,
                                  String preferenceKey, boolean defaultValue) {
        CheckBox check = new CheckBox(this);
        check.setText(label);
        check.setTextColor(Color.WHITE);
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            check.setButtonTintList(android.content.res.ColorStateList.valueOf(BLUE));
        }
        check.setChecked(save.getBoolean(preferenceKey, defaultValue));
        check.setOnCheckedChangeListener((button, checked) -> {
            save.edit().putBoolean(preferenceKey, checked).apply();
            try {
                if ("prayer_reminders_enabled".equals(preferenceKey)) {
                    if (checked) ReminderScheduler.schedulePrayerReminders(this);
                    else ReminderScheduler.cancelPrayerReminders(this);
                    ReminderScheduler.scheduleFailureChecks(this);
                } else if ("quest_reminders_enabled".equals(preferenceKey)) {
                    if (checked) ReminderScheduler.scheduleDailyQuestReminder(this);
                    else ReminderScheduler.cancelDailyQuestReminder(this);
                    ReminderScheduler.scheduleFailureChecks(this);
                }
            } catch (RuntimeException ex) {
                android.util.Log.e("HunterSettings", "Gagal memperbarui jadwal pengingat", ex);
            }
            Toast.makeText(this,
                tr("Pengaturan disimpan.", "Setting saved."),
                Toast.LENGTH_SHORT).show();
        });
        target.addView(check);
    }

    void setLanguage(String value) {
        language = value;
        save.edit().putString("language", value).apply();
        buildUI();
        Toast.makeText(this, value.equals("id") ? "Bahasa Indonesia aktif" : "English enabled", Toast.LENGTH_SHORT).show();
    }

    void showPrayerMenu() {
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
                if (checked && claimQuestRewardOnce(key, 20, "PRAYER QUEST: " + prayerName)) {
                    showQuestCompletedDialog(tr("Prayer Quest Selesai", "Prayer Quest Completed"), 20,
                        tr(prayerName + " berhasil ditandai selesai.", prayerName + " has been marked complete."));
                    buildUI();
                }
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
                Location loc = getDeviceLastKnownLocation();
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
                // Peta selalu dibuka di posisi perangkat saat ini, bukan di kota/rute lama.
                Location current = getDeviceLastKnownLocation();
                if (current != null) view.evaluateJavascript("centerOnDevice(" + current.getLatitude() + "," + current.getLongitude() + ")", null);
                // Minta satu fix terbaru agar peta tidak bergantung pada cache lokasi lama.
                requestFreshMapLocation(view);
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

    Location getDeviceLastKnownLocation() {
        try {
            if (locationManager == null) locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
            Location best = null;
            if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                best = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            }
            if (best == null && (checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED || checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)) {
                best = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }
            return best;
        } catch (Exception ignored) { return null; }
    }

    void requestFreshMapLocation(WebView targetMap) {
        if (!hasLocationPermission()) return;
        try {
            if (locationManager == null) locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
            LocationListener oneShot = new LocationListener() {
                @Override public void onLocationChanged(Location location) {
                    if (location != null && joggingMap == targetMap) {
                        targetMap.evaluateJavascript("centerOnDevice(" + location.getLatitude() + "," + location.getLongitude() + ")", null);
                    }
                    try { locationManager.removeUpdates(this); } catch (Exception ignored) { }
                }
                @Override public void onProviderEnabled(String provider) { }
                @Override public void onProviderDisabled(String provider) { }
            };
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestSingleUpdate(LocationManager.NETWORK_PROVIDER, oneShot, android.os.Looper.getMainLooper());
            } else if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestSingleUpdate(LocationManager.GPS_PROVIDER, oneShot, android.os.Looper.getMainLooper());
            }
        } catch (Exception ignored) { }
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
            + "function centerOnDevice(lat,lon){var p=[lat,lon];map.setView(p,16);setMarker(p);}"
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
        showQuestCompletedDialog(tr("Jogging Quest Selesai", "Jogging Quest Completed"), reward,
            String.format(Locale.US, "%.2f km  •  %02d:%02d", joggingMeters / 1000d, sec / 60, sec % 60));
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
    // Low-opacity animated smoke aura. The GIF loops behind the UI and pauses in battery/reduced-motion mode.
    private class AuraOverlayView extends View {
        private final Paint auraPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[] phase = new float[]{0.10f, 0.32f, 0.57f, 0.79f, 0.91f};
        private final float[] speed = new float[]{0.000018f, 0.000024f, 0.000015f, 0.000021f, 0.000013f};
        private Movie auraMovie;
        private long movieStartedAt;
        AuraOverlayView(android.content.Context context) {
            super(context); setClickable(false); setFocusable(false);
            setLayerType(View.LAYER_TYPE_HARDWARE, null);
            try (java.io.InputStream in = context.getAssets().open("dark_aura.gif")) {
                auraMovie = Movie.decodeStream(in);
            } catch (Exception ignored) { auraMovie = null; }
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (isReducedMotionEnabled() || !activityResumed) { postInvalidateDelayed(500); return; }
            float w = getWidth(), h = getHeight(); if (w <= 0 || h <= 0) return;
            long now = android.os.SystemClock.uptimeMillis();
            // Real animated shadow-aura GIF, kept subtle so text and controls remain readable.
            if (auraMovie != null && auraMovie.width() > 0 && auraMovie.height() > 0) {
                if (movieStartedAt == 0L) movieStartedAt = now;
                int duration = Math.max(1, auraMovie.duration());
                auraMovie.setTime((int)((now - movieStartedAt) % duration));
                float scale = Math.max(w / auraMovie.width(), h / auraMovie.height());
                float dw = auraMovie.width() * scale, dh = auraMovie.height() * scale;
                canvas.save();
                canvas.translate((w - dw) / 2f, (h - dh) / 2f);
                canvas.scale(scale, scale);
                auraPaint.setAlpha(48);
                auraMovie.draw(canvas, 0, 0, auraPaint);
                canvas.restore();
            }
            // Radial blue energy clouds add depth around the animated GIF.
            for (int i = 0; i < phase.length; i++) {
                float x = (float)((phase[i] + now * speed[i]) % 1.0) * w;
                float y = h * (0.16f + ((i * 17) % 68) / 100f);
                float radius = Math.max(dp(70), w * (0.22f + (i % 2) * 0.08f));
                int alpha = 18 + (int)(13 * Math.abs(Math.sin(now / 1700.0 + i)));
                auraPaint.setAlpha(255);
                auraPaint.setShader(new android.graphics.RadialGradient(x, y, radius,
                    new int[]{Color.argb(alpha, 0, 105, 220), Color.argb(alpha / 2, 0, 40, 105), Color.TRANSPARENT},
                    new float[]{0f, 0.55f, 1f}, android.graphics.Shader.TileMode.CLAMP));
                canvas.drawCircle(x, y, radius, auraPaint);
            }
            auraPaint.setShader(null); auraPaint.setAlpha(255);
            postInvalidateDelayed(65);
        }
        @Override protected void onDetachedFromWindow() { auraPaint.setShader(null); super.onDetachedFromWindow(); }
    }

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

    void showStatusMenu() {
        HoloFrameLayout p = panel(tr("STATUS HUNTER", "HUNTER STATUS"));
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
        HoloFrameLayout p = panel(tr("INVENTORI / PENYIMPANAN NUTRISI", "INVENTORY / NUTRITION STORAGE"));
        addPanelText(p, "NUTRITION TRACKER\nCatat asupan harian dan pantau target energi serta makro.", 13, Color.WHITE);
        addNutritionPanel();
    }

    private void showQuestCompletedDialog(String questName, int reward, String detail) {
        new Handler(Looper.getMainLooper()).postDelayed(
            () -> showQuestCompletedDialogNow(questName, reward, detail), 120);
    }

    private void showQuestCompletedDialogNow(String questName, int reward, String detail) {
        if (isFinishing() || isDestroyed()) return;
        FrameLayout stage = new FrameLayout(this);
        stage.setPadding(dp(12), dp(18), dp(12), dp(18));
        stage.setBackgroundColor(Color.rgb(0, 3, 12));
        stage.addView(new AngularHoloFrameView(this, false), new FrameLayout.LayoutParams(-1, -1));
        stage.addView(new AuraOverlayView(this), new FrameLayout.LayoutParams(-1, -1));

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER_HORIZONTAL);
        panel.setPadding(dp(20), dp(26), dp(20), dp(22));
        panel.setBackgroundColor(Color.TRANSPARENT);
        TextView crest = text("✦", 42, Color.rgb(100, 220, 255));
        crest.setGravity(Gravity.CENTER); crest.setShadowLayer(dp(18), 0, 0, Color.rgb(0, 145, 255));
        panel.addView(crest);
        TextView brand = text("S O L O   L E V E L I N G", 12, Color.WHITE);
        brand.setGravity(Gravity.CENTER); brand.setLetterSpacing(0.24f); panel.addView(brand);
        TextView system = text("H U N T E R   S Y S T E M", 10, Color.rgb(90, 205, 255));
        system.setGravity(Gravity.CENTER); system.setLetterSpacing(0.22f); panel.addView(system);
        spaceOn(panel, dp(22));

        TextView title = text("QUEST COMPLETED!", 25, Color.WHITE);
        title.setGravity(Gravity.CENTER); title.setTypeface(hunterTypeface(true));
        title.setShadowLayer(dp(16), 0, 0, Color.rgb(0, 175, 255));
        GradientDrawable titleFrame = new GradientDrawable();
        titleFrame.setColor(Color.argb(58, 0, 125, 220)); titleFrame.setCornerRadius(dp(2));
        titleFrame.setStroke(dp(2), Color.rgb(40, 205, 255));
        title.setPadding(dp(8), dp(12), dp(8), dp(12)); title.setBackground(titleFrame);
        panel.addView(title, new LinearLayout.LayoutParams(-1, -2));
        spaceOn(panel, dp(18));

        TextView icon = text("❧     ⚒     ❧", 31, Color.rgb(95, 220, 255));
        icon.setGravity(Gravity.CENTER); icon.setShadowLayer(dp(12), 0, 0, BLUE); panel.addView(icon);
        TextView quest = text(questName, 18, Color.WHITE); quest.setGravity(Gravity.CENTER);
        quest.setTypeface(hunterTypeface(true)); quest.setPadding(0, dp(4), 0, dp(16)); panel.addView(quest);

        LinearLayout detailBox = new LinearLayout(this); detailBox.setOrientation(LinearLayout.VERTICAL);
        detailBox.setPadding(dp(15), dp(14), dp(15), dp(14));
        GradientDrawable detailBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.argb(155, 3, 30, 60), Color.argb(180, 1, 9, 25)});
        detailBg.setCornerRadius(dp(8)); detailBg.setStroke(dp(1), Color.rgb(0, 125, 205));
        detailBox.setBackground(detailBg);
        String[] lines = (detail == null ? tr("Target berhasil diselesaikan.", "Objective successfully completed.") : detail).split("\n");
        for (String line : lines) {
            TextView row = text("☑     " + line, 14, Color.WHITE);
            row.setPadding(dp(3), dp(5), dp(3), dp(5)); detailBox.addView(row);
        }
        panel.addView(detailBox, new LinearLayout.LayoutParams(-1, -2));
        spaceOn(panel, dp(18));
        TextView rewardLabel = text("◈     " + tr("REWARD", "REWARD") + "     ◈", 13, Color.rgb(100, 220, 255));
        rewardLabel.setGravity(Gravity.CENTER); rewardLabel.setLetterSpacing(0.25f); panel.addView(rewardLabel);
        LinearLayout rewardBox = new LinearLayout(this); rewardBox.setGravity(Gravity.CENTER);
        rewardBox.setPadding(dp(12), dp(14), dp(12), dp(14));
        GradientDrawable rewardBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.argb(175, 4, 38, 75), Color.argb(190, 1, 12, 30)});
        rewardBg.setCornerRadius(dp(3)); rewardBg.setStroke(dp(2), Color.rgb(0, 190, 255));
        rewardBox.setBackground(rewardBg);
        TextView earned = text("EXP     Earned:  " + reward + " XP", 20, Color.rgb(120, 225, 255));
        earned.setTypeface(hunterTypeface(true)); earned.setShadowLayer(dp(10), 0, 0, BLUE); rewardBox.addView(earned);
        panel.addView(rewardBox, new LinearLayout.LayoutParams(-1, -2));
        spaceOn(panel, dp(22));

        Button proceed = holoButton("CONTINUE     ❯❯");
        proceed.setTextSize(17); proceed.setPadding(dp(12), dp(8), dp(12), dp(8));
        GradientDrawable proceedBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.rgb(8, 75, 130), Color.rgb(2, 20, 48)});
        proceedBg.setCornerRadius(dp(28)); proceedBg.setStroke(dp(2), Color.rgb(0, 205, 255));
        proceed.setBackground(proceedBg);
        panel.addView(proceed, new LinearLayout.LayoutParams(-1, dp(58)));
        stage.addView(panel, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));

        AlertDialog dialog = new AlertDialog.Builder(this).setView(stage).setCancelable(false).create();
        proceed.setOnClickListener(v -> { dialog.dismiss(); buildUI(); });
        proceed.setOnTouchListener((v, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.96f).scaleY(0.96f).alpha(0.78f).setDuration(75).start();
            } else if (event.getAction() == android.view.MotionEvent.ACTION_UP || event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(150).start();
            }
            return false;
        });
        dialog.setOnShowListener(d -> {
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
                dialog.getWindow().setLayout(getResources().getDisplayMetrics().widthPixels - dp(18), -2);
            }
            panel.setAlpha(0f); panel.setScaleX(0.90f); panel.setScaleY(0.90f);
            panel.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(motionDuration(420)).start();
            if (!isReducedMotionEnabled()) {
                android.view.animation.AlphaAnimation flash = new android.view.animation.AlphaAnimation(0.45f, 1f);
                flash.setDuration(360); title.startAnimation(flash);
                android.animation.ObjectAnimator glow = android.animation.ObjectAnimator.ofFloat(rewardLabel, "alpha", 0.72f, 1f);
                glow.setDuration(900); glow.setRepeatMode(android.animation.ValueAnimator.REVERSE);
                glow.setRepeatCount(android.animation.ValueAnimator.INFINITE); glow.start();
                rewardLabel.setTag(glow);
            }
        });
        dialog.setOnDismissListener(d -> {
            Object tag = rewardLabel.getTag();
            if (tag instanceof android.animation.Animator) ((android.animation.Animator) tag).cancel();
            rewardLabel.setTag(null);
        });
        dialog.show();
    }

    private void showHistoryMenu() {
        HoloFrameLayout history = panel(tr("RIWAYAT AKTIVITAS", "ACTIVITY HISTORY"));
        String recent = save.getString("history", "").trim();
        if (recent.isEmpty()) recent = tr("Belum ada aktivitas tercatat.", "No activity recorded yet.");
        addPanelText(history, recent, 13, Color.WHITE);
    }

    void showSystemMenu() {
        addHunterIdentityDashboardCard();

        HoloFrameLayout quick = panel(tr("QUICK ACCESS", "QUICK ACCESS"));
        String[] labels = {tr("LATIHAN HARI INI", "TODAY'S TRAINING"), tr("PRAYER QUEST", "PRAYER QUEST"),
            tr("MULAI JOGGING", "START JOGGING"), tr("STATUS HUNTER", "HUNTER STATUS")};
        String[] destinations = {"TRAINING", "PRAYER", "JOGGING", "STATUS"};
        for (int i = 0; i < labels.length; i++) {
            final String destination = destinations[i];
            Button action = holoButton(labels[i] + "  ›");
            action.setOnClickListener(v -> { currentMenu = destination; buildUI(); });
            quick.addView(action, new LinearLayout.LayoutParams(-1, dp(44)));
        }

        HoloFrameLayout clock = panel(tr("WAKTU LOKAL PERANGKAT", "DEVICE LOCAL TIME"));
        clockView = text(realTimeLabel(), 14, Color.WHITE);
        clockView.setGravity(Gravity.CENTER);
        clock.addView(clockView);

        HoloFrameLayout history = panel(tr("AKTIVITAS TERAKHIR", "RECENT ACTIVITY"));
        String recent = save.getString("history", "").trim();
        if (recent.isEmpty()) recent = tr("Belum ada aktivitas. Quest pertamamu menunggu.", "No activity yet. Your first quest is waiting.");
        if (recent.length() > 420) recent = recent.substring(0, 420) + "…";
        addPanelText(history, recent, 12, Color.WHITE);
    }

    private void addHunterIdentityDashboardCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.argb(238, 5, 27, 57), Color.argb(232, 2, 10, 27)});
        background.setCornerRadius(dp(15));
        background.setStroke(dp(1), Color.rgb(0, 170, 235));
        card.setBackground(background);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
        cardLp.setMargins(0, dp(8), 0, dp(12));
        page.addView(card, cardLp);

        TextView label = text("H U N T E R   I D E N T I T Y", 12, Color.rgb(90, 205, 255));
        label.setGravity(Gravity.CENTER);
        label.setTypeface(hunterTypeface(true));
        card.addView(label);

        LinearLayout identity = new LinearLayout(this);
        identity.setOrientation(LinearLayout.HORIZONTAL);
        identity.setGravity(Gravity.CENTER_VERTICAL);
        identity.setPadding(0, dp(12), 0, dp(10));
        card.addView(identity);

        ImageView avatar = new ImageView(this);
        avatar.setImageBitmap(getHunterAvatar());
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable avatarBg = new GradientDrawable();
        avatarBg.setColor(Color.rgb(4, 20, 43));
        avatarBg.setCornerRadius(dp(10));
        avatarBg.setStroke(dp(2), Color.rgb(0, 185, 255));
        avatar.setBackground(avatarBg);
        avatar.setClipToOutline(true);
        LinearLayout.LayoutParams avatarLp = new LinearLayout.LayoutParams(dp(82), dp(108));
        avatarLp.setMargins(0, 0, dp(14), 0);
        identity.addView(avatar, avatarLp);

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        identity.addView(details, new LinearLayout.LayoutParams(0, -2, 1f));
        details.addView(text("HUNTER ID", 10, Color.LTGRAY));
        TextView id = text(hunterId(), 27, Color.WHITE);
        id.setTypeface(hunterTypeface(true));
        id.setLetterSpacing(0.05f);
        id.setShadowLayer(dp(10), 0, 0, Color.rgb(0, 130, 255));
        details.addView(id);
        TextView name = text(hunterName, 15, Color.rgb(185, 225, 255));
        name.setTypeface(hunterTypeface(true));
        details.addView(name);
        TextView rankLevel = text("RANK " + rank() + "     LEVEL " + String.format(Locale.US, "%02d", level), 13, Color.rgb(65, 205, 255));
        rankLevel.setTypeface(hunterTypeface(true));
        rankLevel.setPadding(0, dp(5), 0, 0);
        details.addView(rankLevel);
        Button copy = holoButton(tr("SALIN HUNTER ID", "COPY HUNTER ID"));
        copy.setTextSize(10);
        copy.setOnClickListener(v -> {
            android.content.ClipboardManager clipboard = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Hunter ID", hunterId()));
                Toast.makeText(this, tr("Hunter ID disalin.", "Hunter ID copied."), Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(-1, dp(36));
        copyLp.setMargins(0, dp(7), 0, 0);
        details.addView(copy, copyLp);

        TextView expLabel = text("EXP  " + exp + " / " + expRequiredForLevel() + "     •     TOTAL " + totalExp, 12, Color.WHITE);
        expLabel.setPadding(0, dp(4), 0, dp(5));
        card.addView(expLabel);
        ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(Math.max(1, expRequiredForLevel()));
        progress.setProgress(Math.min(exp, expRequiredForLevel()));
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.rgb(0, 190, 255)));
        progress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(20, 50, 78)));
        card.addView(progress, new LinearLayout.LayoutParams(-1, dp(7)));

        LinearLayout vitals = new LinearLayout(this);
        vitals.setOrientation(LinearLayout.HORIZONTAL);
        vitals.setPadding(0, dp(12), 0, 0);
        card.addView(vitals);
        addVital(vitals, "HP", "100 / 100");
        addVital(vitals, "MP", "50 / 50");
        addVital(vitals, "STR", String.valueOf(str));
        addVital(vitals, "AGI", String.valueOf(agi));
    }

    private void addVital(LinearLayout row, String title, String value) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.addView(text(title, 10, Color.rgb(95, 190, 235)));
        item.addView(text(value, 11, Color.WHITE));
        row.addView(item, new LinearLayout.LayoutParams(0, -2, 1f));
    }

    /** Angular neon frame with moving energy sweep, corner ornaments and subtle scan lines. */
    private class AngularHoloFrameView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean red;
        AngularHoloFrameView(android.content.Context c, boolean red) { super(c); this.red = red; setLayerType(View.LAYER_TYPE_HARDWARE, null); }
        @Override protected void onDraw(Canvas c) {
            float w=getWidth(), h=getHeight(); if(w<=0||h<=0)return;
            long t=android.os.SystemClock.uptimeMillis(); float pulse=isReducedMotionEnabled()?0.8f:0.68f+0.32f*(float)Math.sin(t/420.0);
            int r=red?255:0, g=red?35:175, b=red?65:255;
            p.setStyle(Paint.Style.FILL); p.setShader(new android.graphics.LinearGradient(0,0,w,h,Color.argb(225,3,14,32),Color.argb(238,0,4,15),android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h,p); p.setShader(null);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(2)); p.setColor(Color.argb((int)(210*pulse),r,g,b));
            android.graphics.Path path=new android.graphics.Path(); float cut=dp(24);
            path.moveTo(cut,dp(3)); path.lineTo(w/2-dp(20),dp(3)); path.lineTo(w/2,dp(15)); path.lineTo(w/2+dp(20),dp(3)); path.lineTo(w-cut,dp(3));
            path.lineTo(w-dp(3),cut); path.lineTo(w-dp(3),h-cut); path.lineTo(w-cut,h-dp(3)); path.lineTo(w/2+dp(20),h-dp(3)); path.lineTo(w/2,h-dp(15)); path.lineTo(w/2-dp(20),h-dp(3)); path.lineTo(cut,h-dp(3)); path.lineTo(dp(3),h-cut); path.lineTo(dp(3),cut); path.close(); c.drawPath(path,p);
            p.setStrokeWidth(dp(1)); p.setColor(Color.argb(100,r,g,b)); c.drawRect(dp(9),dp(10),w-dp(9),h-dp(10),p);
            p.setStyle(Paint.Style.FILL); p.setColor(Color.argb(230,r,g,b));
            for(int i=0;i<4;i++){
                float x=(i%2==0)?dp(13):w-dp(13), y=(i<2)?dp(13):h-dp(13);
                c.drawCircle(x,y,dp(2.8f),p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1));
                c.drawCircle(x,y,dp(6.5f),p); p.setStyle(Paint.Style.FILL);
            }
            // Corner filigree and double luminous rails echo the reference quest frame.
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1.4f));
            p.setColor(Color.argb((int)(150*pulse),r,g,b));
            for(int side=0;side<4;side++){
                c.save();
                if(side==1){c.rotate(90,w/2f,h/2f);} else if(side==2){c.rotate(180,w/2f,h/2f);} else if(side==3){c.rotate(270,w/2f,h/2f);}
                android.graphics.Path ornament=new android.graphics.Path();
                ornament.moveTo(dp(10),dp(38)); ornament.cubicTo(dp(10),dp(20),dp(22),dp(10),dp(40),dp(10));
                ornament.cubicTo(dp(28),dp(17),dp(24),dp(25),dp(20),dp(34));
                c.drawPath(ornament,p); c.restore();
            }
            p.setStrokeWidth(dp(1)); p.setColor(Color.argb(80,r,g,b));
            c.drawLine(dp(18),dp(18),w-dp(18),dp(18),p);
            c.drawLine(dp(18),h-dp(18),w-dp(18),h-dp(18),p);
            float sweep=isReducedMotionEnabled()?0.5f:(float)((t%1900L)/1900.0);
            float sx=dp(10)+sweep*(w-dp(20));
            p.setStyle(Paint.Style.FILL); p.setShader(new android.graphics.LinearGradient(sx-dp(26),0,sx+dp(26),0,
                new int[]{Color.TRANSPARENT,Color.argb((int)(125*pulse),r,g,b),Color.TRANSPARENT},null,android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(sx-dp(26),dp(4),sx+dp(26),h-dp(4),p); p.setShader(null);
            if(!isReducedMotionEnabled()&&isAttachedToWindow())postInvalidateDelayed(35);
        }
    }

    // Panel khusus dengan sudut geometris, garis neon, dan denyut cahaya.
    class HoloFrameLayout extends LinearLayout {
        private final Paint framePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        HoloFrameLayout(android.content.Context context) {
            super(context);
            setOrientation(LinearLayout.VERTICAL);
            setWillNotDraw(false);
            setLayerType(View.LAYER_TYPE_HARDWARE, null);
            setBackgroundColor(Color.TRANSPARENT);
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float pulse = isReducedMotionEnabled() ? 0.84f : 0.78f + 0.16f *
                (float)Math.sin(android.os.SystemClock.uptimeMillis() / 680.0);
            float radius = dp(12);
            framePaint.setStyle(Paint.Style.FILL);
            framePaint.setShader(new android.graphics.LinearGradient(0, 0, w, h,
                Color.rgb(7, 26, 52), Color.rgb(2, 9, 24), android.graphics.Shader.TileMode.CLAMP));
            canvas.drawRoundRect(0, 0, w, h, radius, radius, framePaint);
            framePaint.setShader(null);
            framePaint.setStyle(Paint.Style.STROKE);
            framePaint.setStrokeWidth(dp(1.1f));
            framePaint.setColor(Color.argb((int)(185 * pulse), 0, 165, 225));
            canvas.drawRoundRect(dp(1), dp(1), w-dp(1), h-dp(1), radius, radius, framePaint);
            framePaint.setStrokeWidth(dp(0.7f));
            framePaint.setColor(Color.argb((int)(72 * pulse), 95, 205, 255));
            canvas.drawRoundRect(dp(6), dp(6), w-dp(6), h-dp(6), dp(8), dp(8), framePaint);
            framePaint.setStyle(Paint.Style.FILL);
            framePaint.setColor(Color.argb((int)(185 * pulse), 35, 190, 255));
            float center = w / 2f;
            canvas.drawRoundRect(center-dp(20), dp(2), center+dp(20), dp(4), dp(2), dp(2), framePaint);
            if (!isReducedMotionEnabled() && isAttachedToWindow()) postInvalidateDelayed(110);
        }
    }

    // Animasi tekan bergaya panel hologram: mengecil, meredup, lalu kembali.
    void applySystemClickAnimations(android.view.View view) {
        if (view.isClickable() || view instanceof Button || view instanceof CheckBox || view instanceof RadioButton) {
            view.setSoundEffectsEnabled(true);
            view.setOnTouchListener((v, event) -> {
                if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                    if (!isReducedMotionEnabled()) {
                        v.animate().cancel();
                        v.animate().scaleX(0.975f).scaleY(0.975f).alpha(0.82f)
                            .setDuration(motionDuration(75)).start();
                        android.animation.ObjectAnimator glitch = android.animation.ObjectAnimator.ofFloat(
                            v, View.TRANSLATION_X, 0f, -dp(2), dp(2), -dp(1), 0f);
                        glitch.setDuration(motionDuration(180));
                        glitch.start();
                    }
                    if (save.getBoolean("haptic_enabled", true))
                        v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                } else if (event.getAction() == android.view.MotionEvent.ACTION_UP ||
                           event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                    v.animate().scaleX(1f).scaleY(1f).alpha(1f).translationX(0f)
                        .setDuration(motionDuration(170)).start();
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
        system.setTypeface(hunterTypeface(true));
        TextView welcome = text("WELCOME, HUNTER", 25, Color.WHITE);
        welcome.setGravity(Gravity.CENTER);
        welcome.setTypeface(hunterTypeface(true));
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

        FrameLayout welcomeStage = new FrameLayout(this);
        welcomeStage.setPadding(dp(8), dp(8), dp(8), dp(8));
        welcomeStage.setBackgroundColor(Color.rgb(1, 4, 14));
        welcomeStage.addView(new AngularHoloFrameView(this, false), new FrameLayout.LayoutParams(-1, -1));
        welcomeStage.addView(new AuraOverlayView(this), new FrameLayout.LayoutParams(-1, -1));
        welcomeStage.addView(panel, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
        AlertDialog dialog = new AlertDialog.Builder(this)
            .setView(welcomeStage)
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
        label.setTypeface(hunterTypeface(true));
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
        stopNpcMockeryAudio();
        // Urutan audio dibuat jelas: tawa referensi selesai dahulu, baru dialog ejekan.
        final Runnable speakTaunt = () -> {
            if (isFinishing() || isDestroyed() || npcVoice == null || !npcVoiceReady) return;
            try {
                npcVoice.setLanguage(language.equals("id") ? new Locale("id", "ID") : Locale.US);
                String line = language.equals("id")
                    ? "Hunter... kegagalanmu... sangat menghibur."
                    : "Hunter... your failure... is amusing.";
                if (android.os.Build.VERSION.SDK_INT >= 21)
                    npcVoice.speak(line, TextToSpeech.QUEUE_FLUSH, null, "npc_mockery_line");
                else npcVoice.speak(line, TextToSpeech.QUEUE_FLUSH, null);
            } catch (Exception ignored) { }
        };
        try {
            npcMockeryPlayer = android.media.MediaPlayer.create(this, R.raw.npc_laugh_audio);
            if (npcMockeryPlayer != null) {
                npcMockeryPlayer.setVolume(0.92f, 0.92f);
                npcMockeryPlayer.setOnCompletionListener(mp -> {
                    try { mp.release(); } catch (Exception ignored) { }
                    if (npcMockeryPlayer == mp) npcMockeryPlayer = null;
                    clockHandler.post(speakTaunt);
                });
                npcMockeryPlayer.setOnErrorListener((mp, what, extra) -> {
                    try { mp.release(); } catch (Exception ignored) { }
                    if (npcMockeryPlayer == mp) npcMockeryPlayer = null;
                    clockHandler.post(speakTaunt);
                    return true;
                });
                npcMockeryPlayer.start();
                return;
            }
        } catch (Exception ignored) { stopNpcMockeryAudio(); }
        // Jika aset audio gagal dibuka, dialog TTS tetap menjadi fallback.
        clockHandler.postDelayed(speakTaunt, 250);
    }

    private void stopNpcMockeryAudio() {
        if (npcMockeryPlayer != null) {
            try { if (npcMockeryPlayer.isPlaying()) npcMockeryPlayer.stop(); } catch (Exception ignored) { }
            try { npcMockeryPlayer.release(); } catch (Exception ignored) { }
            npcMockeryPlayer = null;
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
        panel.setGravity(Gravity.CENTER_HORIZONTAL);
        panel.setPadding(dp(14), dp(14), dp(14), dp(14));
        GradientDrawable frame = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.rgb(25, 5, 18), Color.rgb(3, 3, 12)});
        frame.setCornerRadius(dp(10));
        frame.setStroke(dp(2), Color.rgb(235, 28, 58));
        panel.setBackground(frame);
        panel.setClipToPadding(false);
        panel.setForeground(null);

        TextView alert = text("◆  SYSTEM ALERT  ◆", 12, Color.rgb(255, 70, 90));
        alert.setGravity(Gravity.CENTER);
        alert.setTypeface(hunterTypeface(true));
        panel.addView(alert);
        TextView failed = text("QUEST FAILED", 27, Color.WHITE);
        failed.setGravity(Gravity.CENTER);
        failed.setTypeface(hunterTypeface(true));
        failed.setShadowLayer(dp(12), 0, 0, Color.rgb(255, 20, 55));
        failed.setPadding(0, dp(5), 0, dp(4));
        panel.addView(failed);

        NpcEncounterView face = new NpcEncounterView(this);
        panel.addView(face, new LinearLayout.LayoutParams(-1, dp(178)));
        TextView entity = text("N P C   M O C K E R Y", 13, Color.rgb(255, 65, 85));
        entity.setGravity(Gravity.CENTER);
        entity.setTypeface(hunterTypeface(true));
        panel.addView(entity);

        AudioWaveformView waveform = new AudioWaveformView(this);
        LinearLayout.LayoutParams waveLp = new LinearLayout.LayoutParams(-1, dp(38));
        waveLp.setMargins(0, dp(5), 0, dp(5));
        panel.addView(waveform, waveLp);

        TextView body = text(message, 15, Color.WHITE);
        body.setGravity(Gravity.CENTER);
        body.setPadding(dp(10), dp(12), dp(10), dp(12));
        GradientDrawable dialogue = new GradientDrawable();
        dialogue.setColor(Color.rgb(18, 5, 17));
        dialogue.setCornerRadius(dp(7));
        dialogue.setStroke(dp(1), Color.rgb(145, 25, 48));
        body.setBackground(dialogue);
        panel.addView(body, new LinearLayout.LayoutParams(-1, -2));

        FrameLayout npcStage = new FrameLayout(this);
        npcStage.setPadding(dp(8), dp(8), dp(8), dp(8));
        npcStage.setBackgroundColor(Color.rgb(4, 1, 8));
        npcStage.addView(new AngularHoloFrameView(this, true), new FrameLayout.LayoutParams(-1, -1));
        npcStage.addView(panel, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
        AlertDialog dialog = new AlertDialog.Builder(this).setView(npcStage)
            .setPositiveButton(tr("TUTUP", "CLOSE"), null).setCancelable(true).create();
        final android.animation.ValueAnimator pulse = android.animation.ValueAnimator.ofFloat(0.72f, 1f);
        pulse.setDuration(430);
        pulse.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        pulse.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        pulse.addUpdateListener(a -> {
            float v = (Float) a.getAnimatedValue();
            alert.setAlpha(v); failed.setAlpha(v); entity.setAlpha(v);
            face.setAlpha(0.88f + (v * 0.12f));
        });
        dialog.setOnShowListener(d -> {
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
                dialog.getWindow().setLayout(getResources().getDisplayMetrics().widthPixels - dp(18), -2);
            }
            pulse.start();
            android.widget.Button close = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (close != null) { close.setTextColor(Color.rgb(255, 65, 85)); close.setTypeface(hunterTypeface(true)); }
            panel.setAlpha(0f); panel.setScaleX(0.94f); panel.setScaleY(0.94f);
            panel.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(motionDuration(260)).start();
            if (!isReducedMotionEnabled()) {
                android.view.animation.TranslateAnimation shake = new android.view.animation.TranslateAnimation(-dp(4), dp(4), 0, 0);
                shake.setDuration(55); shake.setRepeatMode(android.view.animation.Animation.REVERSE);
                shake.setRepeatCount(5); panel.startAnimation(shake);
            }
        });
        dialog.setOnDismissListener(d -> {
            pulse.cancel(); panel.clearAnimation(); stopNpcMockeryAudio();
            if (npcVoice != null) npcVoice.stop();
        });
        dialog.show();
    }

    private class AudioWaveformView extends View {
        private final Paint wavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final long born = android.os.SystemClock.uptimeMillis();
        AudioWaveformView(android.content.Context context) { super(context); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            wavePaint.setColor(Color.rgb(255, 45, 75));
            wavePaint.setStrokeWidth(dp(2));
            wavePaint.setStrokeCap(Paint.Cap.ROUND);
            float t = (android.os.SystemClock.uptimeMillis() - born) / 95f;
            int count = 32;
            float gap = w / (count + 1f);
            for (int i = 0; i < count; i++) {
                float envelope = 0.22f + 0.78f * (float)Math.abs(Math.sin(t * 0.22f + i * 0.73f) * Math.cos(t * 0.07f + i * 0.19f));
                float bar = Math.max(dp(3), h * envelope * 0.82f);
                float x = gap * (i + 1);
                canvas.drawLine(x, (h - bar) / 2f, x, (h + bar) / 2f, wavePaint);
            }
            if (isShown() && activityResumed && !isReducedMotionEnabled()) postInvalidateDelayed(65);
        }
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

    private String dateOffset(int days) {
        Calendar calendar = hunterCalendar();
        calendar.add(Calendar.DAY_OF_YEAR, days);
        SimpleDateFormat format = new SimpleDateFormat("yyyyMMdd", Locale.US);
        format.setTimeZone(hunterTimeZone());
        return format.format(calendar.getTime());
    }

    private int getLifeQuestStreak() {
        int streak = 0;
        // If today's objectives are not complete yet, count the streak through yesterday.
        int offset = save.getBoolean("life_completed_" + date(), false) ? 0 : -1;
        for (int i = offset; i >= -365; i--) {
            if (!save.getBoolean("life_completed_" + dateOffset(i), false)) break;
            streak++;
        }
        return streak;
    }

    private boolean awardLifeQuestDailyBonus() {
        String today = date();
        String[] ids = {"life_water", "life_read", "life_tidy", "life_plan"};
        for (String id : ids) if (!save.getBoolean(id + "_" + today, false)) return false;
        String completionKey = "life_completed_" + today;
        if (save.getBoolean(completionKey, false)) return false;
        boolean awarded = claimQuestRewardOnce("life_bonus_" + today, 25,
            "LIFE QUEST DAILY CLEAR BONUS");
        if (awarded || save.getBoolean("life_bonus_" + today, false)) {
            save.edit().putBoolean(completionKey, true).commit();
            return awarded;
        }
        return false;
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
                        boolean dailyBonus = awardLifeQuestDailyBonus();
                        showQuestCompletedDialog(tr("Daily Quest Selesai", "Daily Quest Completed"), reward, quest[1]);
                        if (dailyBonus) {
                            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                                if (!isFinishing() && !isDestroyed())
                                    showQuestCompletedDialog(tr("DAILY CLEAR BONUS", "DAILY CLEAR BONUS"), 25,
                                        tr("Semua Life Quest hari ini selesai!", "All Life Quests completed today!"));
                            }, 650);
                        }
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
        TextView streak = text(tr("STREAK HARIAN: ", "DAILY STREAK: ") + getLifeQuestStreak() +
            tr(" HARI\nBONUS CLEAR SEMUA MISI: +25 EXP", " DAYS\nFULL CLEAR BONUS: +25 EXP"), 12,
            Color.rgb(100, 215, 255));
        card.addView(streak);
        page.addView(card);
    }

    void addProfileCard() {
        HoloFrameLayout card = new HoloFrameLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(16), dp(14), dp(16));

        TextView sectionTitle = text("◈  " + tr("PROFIL HUNTER", "HUNTER PROFILE") + "  ◈", 18, BLUE);
        sectionTitle.setTypeface(hunterTypeface(true));
        sectionTitle.setGravity(Gravity.CENTER);
        card.addView(sectionTitle);

        View divider = new View(this);
        divider.setBackgroundColor(Color.rgb(0, 125, 205));
        LinearLayout.LayoutParams dividerLp = new LinearLayout.LayoutParams(-1, dp(1));
        dividerLp.setMargins(dp(8), dp(7), dp(8), dp(14));
        card.addView(divider, dividerLp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.TOP);

        FrameLayout portraitFrame = new FrameLayout(this);
        GradientDrawable portraitBorder = new GradientDrawable();
        portraitBorder.setColor(Color.rgb(3, 15, 38));
        portraitBorder.setCornerRadius(dp(13));
        portraitBorder.setStroke(dp(2), Color.rgb(35, 190, 255));
        portraitFrame.setBackground(portraitBorder);
        portraitFrame.setClipToOutline(true);
        portraitFrame.setElevation(dp(5));

        ImageView avatar = new ImageView(this);
        avatar.setImageBitmap(getHunterAvatar());
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        avatar.setContentDescription(tr("Foto profil Hunter rasio 3 banding 4", "Hunter profile portrait, 3 by 4 ratio"));
        FrameLayout.LayoutParams avatarInner = new FrameLayout.LayoutParams(-1, -1);
        avatarInner.setMargins(dp(3), dp(3), dp(3), dp(3));
        portraitFrame.addView(avatar, avatarInner);

        LinearLayout.LayoutParams portraitParams = new LinearLayout.LayoutParams(dp(102), dp(136));
        portraitParams.setMargins(0, 0, dp(14), 0);
        top.addView(portraitFrame, portraitParams);

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        TextView name = text(hunterName, 20, Color.WHITE);
        name.setTypeface(hunterTypeface(true));
        name.setPadding(0, 0, 0, dp(3));
        details.addView(name);

        TextView id = text("▣  " + tr("HUNTER ID : ", "HUNTER ID: ") + hunterId(), 12, BLUE);
        id.setPadding(0, dp(2), 0, dp(5));
        details.addView(id);

        TextView rankView = text("RANK " + rank() + "   •   LEVEL " + level, 14, rankAccentColor());
        rankView.setTypeface(hunterTypeface(true));
        rankView.setPadding(0, dp(3), 0, dp(4));
        details.addView(rankView);

        String selectedTitle = save.getString("hunter_equipped_title", "ROOKIE HUNTER");
        TextView titleView = text("✦  " + tr("GELAR : ", "TITLE: ") + selectedTitle, 12, BLUE);
        titleView.setTypeface(hunterTypeface(true));
        titleView.setPadding(0, dp(3), 0, dp(2));
        details.addView(titleView);

        TextView total = text("TOTAL EXP : " + totalExp, 12, Color.LTGRAY);
        total.setPadding(0, dp(2), 0, dp(5));
        details.addView(total);
        top.addView(details, new LinearLayout.LayoutParams(0, -2, 1f));
        card.addView(top);

        Button titleButton = holoButton("♛  " + tr("PILIH GELAR HUNTER", "SELECT HUNTER TITLE") + "  ›");
        titleButton.setOnClickListener(v -> showHunterTitlePicker());
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(-1, dp(48));
        titleLp.setMargins(0, dp(14), 0, dp(10));
        card.addView(titleButton, titleLp);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        Button edit = holoButton(tr("EDIT PROFIL / FOTO", "EDIT PROFILE / PHOTO"));
        edit.setTextSize(12);
        edit.setOnClickListener(v -> showProfileOptions());
        Button share = holoButton(tr("BAGIKAN PROFIL", "SHARE PROFILE"));
        share.setTextSize(12);
        share.setOnClickListener(v -> shareHunterProfile());
        LinearLayout.LayoutParams actionLp = new LinearLayout.LayoutParams(0, dp(46), 1f);
        actionLp.setMargins(0, 0, dp(5), 0);
        buttons.addView(edit, actionLp);
        LinearLayout.LayoutParams shareLp = new LinearLayout.LayoutParams(0, dp(46), 1f);
        shareLp.setMargins(dp(5), 0, 0, 0);
        buttons.addView(share, shareLp);
        card.addView(buttons);

        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
        cardLp.setMargins(0, dp(5), 0, dp(8));
        page.addView(card, cardLp);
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

    Bitmap getHunterAvatar() {
        if (!avatarUri.isEmpty()) {
            try {
                Bitmap selected = MediaStore.Images.Media.getBitmap(getContentResolver(), Uri.parse(avatarUri));
                if (selected != null) {
                    int sourceW = selected.getWidth(), sourceH = selected.getHeight();
                    int cropW = sourceW, cropH = sourceH;
                    if ((long) sourceW * 4 > (long) sourceH * 3) cropW = Math.max(1, sourceH * 3 / 4);
                    else cropH = Math.max(1, sourceW * 4 / 3);
                    int left = Math.max(0, (sourceW - cropW) / 2);
                    int top = Math.max(0, (sourceH - cropH) / 2);
                    Bitmap cropped = Bitmap.createBitmap(selected, left, top, cropW, cropH);
                    return Bitmap.createScaledBitmap(cropped, 300, 400, true);
                }
            } catch (Exception ignored) { }
        }
        Bitmap bitmap = Bitmap.createBitmap(300, 400, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new android.graphics.LinearGradient(0, 0, 300, 400,
            Color.rgb(3, 23, 58), Color.rgb(0, 5, 20), android.graphics.Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, 300, 400, paint);
        paint.setShader(null);
        paint.setColor(Color.rgb(0, 170, 255));
        canvas.drawCircle(150, 125, 78, paint);
        paint.setColor(Color.rgb(7, 16, 38));
        canvas.drawOval(new RectF(48, 205, 252, 430), paint);
        paint.setColor(Color.rgb(85, 205, 255));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(4);
        canvas.drawRoundRect(new RectF(7, 7, 293, 393), 18, 18, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.WHITE);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(hunterTypeface(true));
        paint.setTextSize(28);
        canvas.drawText("HUNTER", 150, 365, paint);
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
            paint.setTypeface(hunterTypeface(true));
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
            showQuestCompletedDialog(tr("Training Quest Selesai", "Training Quest Completed"), 30,
                tr("Semua gerakan pada sesi " + session + " telah diselesaikan.", "All exercises in the " + session + " session are complete."));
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
            showQuestCompletedDialog(tr("Recovery Quest Selesai", "Recovery Quest Completed"), 20,
                tr("Protokol pemulihan hari ini selesai.", "Today's recovery protocol is complete."));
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
