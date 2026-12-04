package com.sololeveling.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;
import java.util.*;
import java.text.SimpleDateFormat;

public class MainActivity extends Activity {

    SharedPreferences save;

    int level, exp, totalExp;
    int str, agi, vit, intel;

    LinearLayout page;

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
        buildUI();
    }

    void loadData() {
        level = save.getInt("level", 1);
        exp = save.getInt("exp", 0);
        totalExp = save.getInt("totalExp", 0);

        str = save.getInt("str", 5);
        agi = save.getInt("agi", 5);
        vit = save.getInt("vit", 5);
        intel = save.getInt("intel", 5);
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
        bg.setCornerRadius(18);
        bg.setStroke(2, BLUE);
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

    void addEXP(int amount) {
        exp += amount;
        totalExp += amount;

        while (exp >= 100) {
            exp -= 100;
            level++;
        }

        saveData();
    }

    void buildUI() {

        ScrollView scroll = new ScrollView(this);

        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(18,18,18,25);
        page.setBackgroundColor(BG);

        scroll.addView(page);

        TextView title = text(
            "S O L O   L E V E L I N G",
            24, BLUE
        );

        title.setGravity(Gravity.CENTER);
        title.setTypeface(null,Typeface.BOLD);
        page.addView(title);

        TextView sub = text(
            "REAL LIFE TRAINING SYSTEM",
            12, Color.LTGRAY
        );

        sub.setGravity(Gravity.CENTER);
        page.addView(sub);

        space(20);

        heading("◈ STATUS PEMAIN");

        TextView status = text(
            "LEVEL : " + level +
            "\nRANK : " + rank() +
            "\nTOTAL EXP : " + totalExp,
            17, Color.WHITE
        );

        status.setBackground(box(
            Color.rgb(10,25,50)
        ));

        page.addView(status);

        TextView expText = text(
            "PENGALAMAN : " + exp + " / 100",
            15, BLUE
        );

        page.addView(expText);

        ProgressBar progress = new ProgressBar(
            this,null,
            android.R.attr.progressBarStyleHorizontal
        );

        progress.setMax(100);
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

        heading("★ MISI HARI INI");

        TextView today = text(
            day().toUpperCase() +
            " • " + date(),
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
            "SISTEM PEMBURU V3",
            11, Color.GRAY
        );

        footer.setGravity(Gravity.CENTER);
        page.addView(footer);

        setContentView(scroll);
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
