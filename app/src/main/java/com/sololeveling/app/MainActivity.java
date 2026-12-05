package com.sololeveling.app;

import android.app.Activity;
import android.app.AlertDialog;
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
import java.io.OutputStream;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;
import java.text.SimpleDateFormat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
    String hunterName = "HUNTER";
    String avatarUri = "";
    static final int PICK_AVATAR = 2101;
    static final int PICK_FOOD = 2102;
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

    String date() {
        return new SimpleDateFormat(
            "yyyyMMdd", Locale.getDefault()
        ).format(new Date());
    }

    String day() {
        Calendar c = Calendar.getInstance();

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
        // Opening SYSTEM tampil terlebih dahulu; halaman STATUS baru dibuka setelah ACCEPT.
        new Handler(Looper.getMainLooper()).postDelayed(this::showOpeningChallenge, 350);
    }

    void loadData() {
        level = save.getInt("level", 1);
        exp = save.getInt("exp", 0);
        totalExp = save.getInt("totalExp", 0);

        str = save.getInt("str", 5);
        agi = save.getInt("agi", 5);
        vit = save.getInt("vit", 5);
        intel = save.getInt("intel", 5);
        hunterName = save.getString("hunterName", "HUNTER");
        avatarUri = save.getString("avatarUri", "");
    }

    void saveData() {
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
            .apply();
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

    TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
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

    // Kebutuhan EXP meningkat setiap level: 100, 200, 300, 400, ...
    int expRequiredForLevel() {
        return Math.max(100, level * 100);
    }

    void addEXP(int amount) {
        if (amount <= 0) return;
        exp += amount;
        totalExp += amount;
        int oldLevel = level;

        while (exp >= expRequiredForLevel()) {
            exp -= expRequiredForLevel();
            level++;
            // Satu poin atribut tersedia setiap naik level.
            save.edit().putInt("availablePoints",
                save.getInt("availablePoints", 0) + 1).apply();
        }

        saveData();
        if (level > oldLevel) showLevelUpDialog(oldLevel);
    }

    void showLevelUpDialog(int oldLevel) {
        TextView message = text(
            "LEVEL UP\n\nLEVEL " + oldLevel + "  →  LEVEL " + level +
            "\n\nKamu memperoleh " + (level - oldLevel) +
            " STATUS POINT.", 18, Color.WHITE);
        message.setGravity(Gravity.CENTER);
        message.setBackground(box(Color.rgb(5, 24, 48)));
        new AlertDialog.Builder(this)
            .setTitle("✦ SYSTEM NOTIFICATION ✦")
            .setView(message)
            .setPositiveButton("CONTINUE", (d, w) -> buildUI())
            .setCancelable(false)
            .show();
    }

    @Override protected void onDestroy() {
        clockHandler.removeCallbacks(clockTick);
        super.onDestroy();
    }

    String realTimeLabel() {
        Locale id = new Locale("id", "ID");
        SimpleDateFormat fmt = new SimpleDateFormat("EEEE, d MMMM yyyy", id);
        SimpleDateFormat time = new SimpleDateFormat("HH:mm:ss", id);
        TimeZone zone = TimeZone.getDefault();
        return "● " + time.format(new Date()) + "\n" +
            fmt.format(new Date()) + "\nZona waktu: " + zone.getID();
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

    void buildUI() {

        ScrollView scroll = new ScrollView(this);

        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(18,18,18,25);
        page.setBackgroundColor(BG);

        scroll.addView(page);

        TextView title = text(
            "S Y S T E M",
            25, Color.rgb(180, 225, 255)
        );

        title.setGravity(Gravity.CENTER);
        title.setTypeface(null,Typeface.BOLD);
        page.addView(title);

        TextView sub = text(
            "HUNTER MANAGEMENT INTERFACE  •  ONLINE",
            12, Color.LTGRAY
        );

        sub.setGravity(Gravity.CENTER);
        page.addView(sub);

        space(12);
        addSystemNotice();
        space(16);

        heading("▣ HUNTER PROFILE");
        addProfileCard();

        space(20);

        heading("◈ WAKTU DUNIA / REAL TIME");
        addClockCard();

        space(14);
        addHunterStatusPanel();

        final int requiredExp = expRequiredForLevel();
        TextView expText = text(
            "EXPERIENCE : " + exp + " / " + requiredExp,
            15, BLUE
        );

        page.addView(expText);

        ProgressBar progress = new ProgressBar(
            this,null,
            android.R.attr.progressBarStyleHorizontal
        );

        progress.setMax(requiredExp);
        progress.setProgress(exp);

        progress.setProgressTintList(
            android.content.res.ColorStateList.valueOf(BLUE)
        );

        page.addView(progress,
            new LinearLayout.LayoutParams(-1,15));

        space(15);

        heading("⚔ ATRIBUT PEMBURU");

        TextView attributes = text(
            "STR : " + str +
            "\nAGI : " + agi +
            "\nVIT : " + vit +
            "\nINT : " + intel,
            17, Color.WHITE
        );

        attributes.setBackground(box(
            Color.rgb(10,25,50)
        ));

        page.addView(attributes);

        space(20);
        addLifeQuestPanel();

        space(20);

        heading("▣ JADWAL LATIHAN");

        TextView schedule = text(
            "SENIN  : PUSH\n" +
            "SELASA : PULL\n" +
            "RABU   : LEGS\n" +
            "KAMIS  : RECOVERY\n" +
            "JUMAT  : PUSH\n" +
            "SABTU  : PULL\n" +
            "MINGGU : LEGS / RECOVERY",
            14, Color.WHITE
        );

        schedule.setBackground(box(
            Color.rgb(10,25,50)
        ));

        page.addView(schedule);

        space(20);
        heading("◈ NUTRISI HARIAN | CUTTING & BULKING");
        addNutritionPanel();

        space(20);

        heading("★ MISI HARI INI");

        TextView today = text(
            new SimpleDateFormat("EEEE, d MMMM yyyy", new Locale("id", "ID")).format(new Date()),
            17, BLUE
        );

        page.addView(today);

        String[] exercises;
        String[] targets;
        String session;

        switch(day()) {

            case "Senin":
            case "Jumat":
                session = "PUSH";
                exercises = push;
                targets = pushTarget;
                break;

            case "Selasa":
            case "Sabtu":
                session = "PULL";
                exercises = pull;
                targets = pullTarget;
                break;

            case "Rabu":
                session = "LEGS";
                exercises = legs;
                targets = legsTarget;
                break;

            case "Minggu":
                session = "LEGS OPSIONAL / RECOVERY";
                exercises = legs;
                targets = legsTarget;
                break;

            default:
                session = "RECOVERY";
                exercises = new String[0];
                targets = new String[0];
                break;
        }

        TextView sessionTitle = text(
            "PROGRAM : " + session,
            20, Color.WHITE
        );

        sessionTitle.setTypeface(null,Typeface.BOLD);
        sessionTitle.setBackground(box(
            Color.rgb(10,25,50)
        ));

        page.addView(sessionTitle);

        if (session.equals("RECOVERY")) {
            recovery();
        } else {
            int done = 0;

            for(int i=0;i<exercises.length;i++) {
                if(save.getBoolean(
                    "done_" + date() + "_" + i +
                    "_" + session,false
                )) done++;
            }

            TextView count = text(
                "PROGRES : " + done +
                " / " + exercises.length +
                " GERAKAN",
                15, BLUE
            );

            page.addView(count);

            for(int i=0;i<exercises.length;i++) {
                exerciseCard(
                    exercises[i],
                    targets[i],
                    i,
                    session
                );
            }

            if(done == exercises.length) {
                awardSession(session);
            }
        }

        space(20);

        heading("▣ RIWAYAT LATIHAN");

        TextView history = text(
            save.getString("history",
                "Belum ada riwayat latihan."),
            13, Color.WHITE
        );

        history.setBackground(box(
            Color.rgb(10,25,50)
        ));

        page.addView(history);

        space(20);

        TextView footer = text(
            "SOLO LEVELING REAL LIFE SYSTEM\nDikembangkan oleh alfy luthfillah",
            11, Color.GRAY
        );

        footer.setGravity(Gravity.CENTER);
        page.addView(footer);

        setContentView(scroll);
        applySystemClickAnimations(scroll);
        scroll.setAlpha(0f);
        scroll.setTranslationY(22f);
        scroll.animate().alpha(1f).translationY(0f).setDuration(520).start();
        clockHandler.removeCallbacks(clockTick);
        clockHandler.post(clockTick);
    }

    void addHunterStatusPanel() {
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(12, 12, 12, 12);
        GradientDrawable frame = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.rgb(5, 25, 67), Color.rgb(1, 7, 25)});
        frame.setCornerRadius(3);
        frame.setStroke(2, Color.rgb(74, 153, 255));
        outer.setBackground(frame);

        TextView title = text("STATUS", 25, Color.rgb(185, 226, 255));
        title.setGravity(Gravity.CENTER);
        title.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        GradientDrawable titleFrame = new GradientDrawable();
        titleFrame.setColor(Color.rgb(4, 17, 45));
        titleFrame.setStroke(1, Color.rgb(110, 174, 255));
        titleFrame.setCornerRadius(2);
        title.setBackground(titleFrame);
        outer.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView identity = text(
            hunterName + "                         LEVEL: " + level +
            "\nRANK: " + rank() + "                         TITLE: AWAKENED HUNTER",
            14, Color.rgb(211, 236, 255));
        identity.setGravity(Gravity.CENTER);
        outer.addView(identity);

        LinearLayout hpmp = new LinearLayout(this);
        hpmp.setOrientation(LinearLayout.HORIZONTAL);
        hpmp.setBackground(box(Color.rgb(3, 13, 37)));
        TextView hp = text("✚  HP\n100 / 100", 16, Color.WHITE);
        hp.setGravity(Gravity.CENTER);
        TextView mp = text("✧  MP\n100 / 100", 16, Color.WHITE);
        mp.setGravity(Gravity.CENTER);
        hpmp.addView(hp, new LinearLayout.LayoutParams(0, -2, 1));
        hpmp.addView(mp, new LinearLayout.LayoutParams(0, -2, 1));
        outer.addView(hpmp);

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.setPadding(8, 6, 8, 6);
        stats.setBackground(box(Color.rgb(3, 13, 37)));
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        left.addView(text("⚒  STR :  " + str, 16, Color.rgb(220, 241, 255)));
        left.addView(text("➤  AGI :  " + agi, 16, Color.rgb(220, 241, 255)));
        left.addView(text("◉  PER :  " + intel, 16, Color.rgb(220, 241, 255)));
        right.addView(text("♥  VIT :  " + vit, 16, Color.rgb(220, 241, 255)));
        right.addView(text("✥  INT :  " + intel, 16, Color.rgb(220, 241, 255)));
        right.addView(text("◇  AP  :  " + save.getInt("availablePoints", 0), 16, Color.rgb(220, 241, 255)));
        stats.addView(left, new LinearLayout.LayoutParams(0, -2, 1));
        stats.addView(right, new LinearLayout.LayoutParams(0, -2, 1));
        outer.addView(stats);
        page.addView(outer, new LinearLayout.LayoutParams(-1, -2));
    }

    // Animasi tekan bergaya panel hologram: mengecil, meredup, lalu kembali.
    void applySystemClickAnimations(android.view.View view) {
        if (view.isClickable() || view instanceof Button || view instanceof CheckBox || view instanceof RadioButton) {
            view.setSoundEffectsEnabled(true);
            view.setOnTouchListener((v, event) -> {
                if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                    v.animate().scaleX(0.965f).scaleY(0.965f).alpha(0.78f)
                        .setDuration(85).start();
                    v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                } else if (event.getAction() == android.view.MotionEvent.ACTION_UP ||
                           event.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                    v.animate().scaleX(1f).scaleY(1f).alpha(1f)
                        .setDuration(150).start();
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

    void showOpeningChallenge() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(22, 24, 22, 22);
        GradientDrawable frame = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Color.rgb(13, 66, 133), Color.rgb(3, 17, 55), Color.rgb(1, 7, 27)});
        frame.setCornerRadius(4);
        frame.setStroke(2, Color.rgb(92, 174, 255));
        panel.setBackground(frame);

        TextView alarm = text("ⓘ  SYSTEM ALARM", 18, Color.rgb(218, 239, 255));
        alarm.setGravity(Gravity.CENTER);
        alarm.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        panel.addView(alarm);
        View divider = new View(this);
        divider.setBackgroundColor(Color.rgb(90, 173, 255));
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(-1, 1);
        dividerParams.setMargins(8, 10, 8, 12);
        panel.addView(divider, dividerParams);

        TextView welcome = text("WELCOME, HUNTER", 27, Color.WHITE);
        welcome.setGravity(Gravity.CENTER);
        welcome.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        panel.addView(welcome);

        TextView message = text(
            "[ THE SYSTEM HAS SELECTED YOU. ]\n\n" +
            hunterName + ", your awakening begins now.\n" +
            "Accept the challenge and start building your strength in the real world.\n\n" +
            "[ DAILY QUESTS ARE WAITING. ]",
            15, Color.rgb(225, 240, 255));
        message.setGravity(Gravity.CENTER);
        panel.addView(message);

        TextView warning = text("A NEW CHALLENGE HAS ARRIVED.", 13, Color.rgb(130, 205, 255));
        warning.setGravity(Gravity.CENTER);
        warning.setTypeface(null, Typeface.BOLD);
        panel.addView(warning);

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button accept = new Button(this);
        accept.setText("ACCEPT");
        accept.setTextColor(Color.WHITE);
        accept.setTypeface(null, Typeface.BOLD);
        accept.setBackground(box(Color.rgb(5, 83, 153)));
        Button decline = new Button(this);
        decline.setText("DECLINE");
        decline.setTextColor(Color.rgb(190, 220, 255));
        decline.setBackground(box(Color.rgb(15, 28, 57)));
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(0, -2, 1);
        actionParams.setMargins(5, 14, 5, 0);
        actions.addView(accept, actionParams);
        actions.addView(decline, actionParams);
        panel.addView(actions);

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setView(panel)
            .setCancelable(false)
            .create();
        accept.setOnClickListener(v -> {
            accept.animate().scaleX(0.94f).scaleY(0.94f).alpha(0.65f)
                .setDuration(90).withEndAction(() -> {
                    dialog.dismiss();
                    Toast.makeText(this, "CHALLENGE ACCEPTED. AWAKENING...", Toast.LENGTH_SHORT).show();
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        buildUI();
                        showSystemPopup("AWAKENING COMPLETE", "CHALLENGE ACCEPTED.\nWELCOME TO THE SYSTEM, HUNTER.");
                    }, 500);
                }).start();
        });
        decline.setOnClickListener(v -> {
            decline.animate().alpha(0.5f).setDuration(100).withEndAction(() -> {
                dialog.dismiss();
                finish();
            }).start();
        });
        dialog.setOnShowListener(d -> {
            panel.setAlpha(0f);
            panel.setScaleX(0.90f);
            panel.setScaleY(0.90f);
            panel.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(520).start();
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

    void showSystemPopup(String title, String message) {
        TextView content = text(message, 16, Color.WHITE);
        content.setBackground(box(Color.rgb(5, 20, 42)));
        new AlertDialog.Builder(this)
            .setTitle("✦ SYSTEM  /  " + title + " ✦")
            .setView(content)
            .setPositiveButton("ACCEPT", null)
            .setNegativeButton("CLOSE", null)
            .show();
    }

    void addLifeQuestPanel() {
        heading("✦ LIFE QUEST  /  DAILY OBJECTIVES");
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(12, 10, 12, 10);
        card.setBackground(box(Color.rgb(5, 18, 38)));
        String[][] quests = {
            {"life_water", "Drink water regularly", "5 EXP"},
            {"life_read", "Read or learn for 20 minutes", "10 EXP"},
            {"life_tidy", "Tidy your personal space", "5 EXP"},
            {"life_plan", "Plan tomorrow's priorities", "5 EXP"}
        };
        int completed = 0;
        for (String[] quest : quests) {
            String key = quest[0] + "_" + date();
            CheckBox check = new CheckBox(this);
            check.setText(quest[1] + "  •  " + quest[2]);
            check.setTextColor(Color.WHITE);
            check.setButtonTintList(android.content.res.ColorStateList.valueOf(BLUE));
            boolean done = save.getBoolean(key, false);
            check.setChecked(done);
            if (done) completed++;
            check.setOnCheckedChangeListener((button, checked) -> {
                if (checked && !save.getBoolean(key, false)) {
                    int reward = Integer.parseInt(quest[2].replace(" EXP", ""));
                    save.edit().putBoolean(key, true).apply();
                    addEXP(reward);
                    Toast.makeText(this, "QUEST COMPLETE  +" + reward + " EXP", Toast.LENGTH_SHORT).show();
                    buildUI();
                } else if (!checked && save.getBoolean(key, false)) {
                    button.setChecked(true); // quest yang sudah diklaim tidak dapat dibatalkan
                }
            });
            card.addView(check);
        }
        TextView progress = text("COMPLETED: " + completed + " / " + quests.length,
            13, BLUE);
        card.addView(progress);
        page.addView(card);
    }

    void addProfileCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(14, 14, 14, 14);
        card.setBackground(box(Color.rgb(10, 25, 50)));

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
        details.addView(text("RANK " + rank() + "  •  LEVEL " + level, 14, Color.WHITE));
        details.addView(text("TOTAL EXP : " + totalExp, 13, Color.LTGRAY));
        top.addView(details, new LinearLayout.LayoutParams(0, -2, 1));
        card.addView(top);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        Button edit = new Button(this);
        edit.setText("EDIT PROFIL / FOTO");
        edit.setOnClickListener(v -> showProfileOptions());
        Button share = new Button(this);
        share.setText("SHARE PROFILE");
        share.setOnClickListener(v -> shareHunterProfile());
        buttons.addView(edit, new LinearLayout.LayoutParams(0, -2, 1));
        buttons.addView(share, new LinearLayout.LayoutParams(0, -2, 1));
        card.addView(buttons);

        page.addView(card, new LinearLayout.LayoutParams(-1, -2));
    }

    String hunterId() {
        return String.format(Locale.US, "SL-%04d", Math.abs(hunterName.hashCode()) % 10000);
    }

    void showProfileOptions() {
        String[] choices = {"Ubah nama Hunter", "Pilih foto dari galeri", "Gunakan avatar Hunter bawaan"};
        new AlertDialog.Builder(this)
            .setTitle("EDIT HUNTER PROFILE")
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
        nameInput.setHint("Masukkan nama Hunter");
        new AlertDialog.Builder(this)
            .setTitle("NAMA HUNTER")
            .setView(nameInput)
            .setNegativeButton("BATAL", null)
            .setPositiveButton("SIMPAN", (d, w) -> {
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
            .setView(form).setNegativeButton("BATAL", null)
            .setPositiveButton("SIMPAN", (d, w) -> {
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

            save.edit()
                .putBoolean("done_" + key,true)
                .apply();

            addEXP(10);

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

            save.edit()
                .putBoolean(key,true)
                .apply();

            addEXP(30);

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

            save.edit()
                .putBoolean(key,true)
                .apply();

            addEXP(20);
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
