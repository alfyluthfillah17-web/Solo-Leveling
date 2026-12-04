package com.sololeveling.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public class MainActivity extends Activity {

    int exp;
    int level;
    int completed;
    int totalExp;
    SharedPreferences save;

    LinearLayout root;
    TextView levelText, expText, questText;

    final String[] quests = {
        "Push Up",
        "Sit Up",
        "Squat",
        "Plank",
        "Running"
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        getWindow().setStatusBarColor(Color.rgb(5, 12, 28));
        getWindow().setNavigationBarColor(Color.rgb(5, 12, 28));

        save = getSharedPreferences("HunterData", MODE_PRIVATE);

        exp = save.getInt("exp", 0);
        level = save.getInt("level", 1);
        completed = save.getInt("completed", 0);
        totalExp = save.getInt("totalExp", 0);

        buildUI();
    }

    GradientDrawable background(int color, int stroke) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(20);
        bg.setStroke(2, stroke);
        return bg;
    }

    TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setPadding(8, 12, 8, 12);
        return t;
    }

    void buildUI() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(20, 20, 20, 20);
        root.setBackgroundColor(Color.rgb(5, 10, 25));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);

        TextView title = text(
            "S O L O   L E V E L I N G",
            23, Color.rgb(65, 190, 255)
        );
        title.setTypeface(null, Typeface.BOLD);
        page.addView(title);

        TextView subtitle = text(
            "SYSTEM ONLINE  •  HUNTER INTERFACE",
            11, Color.rgb(100, 180, 230)
        );
        page.addView(subtitle);

        TextView player = text(
            "PLAYER STATUS",
            17, Color.WHITE
        );
        player.setTypeface(null, Typeface.BOLD);
        player.setBackground(background(
            Color.rgb(12, 28, 55),
            Color.rgb(0, 145, 255)
        ));

        LinearLayout.LayoutParams cardParams =
            new LinearLayout.LayoutParams(
                -1, -2
            );
        cardParams.setMargins(0, 24, 0, 12);

        page.addView(player, cardParams);

        levelText = text("", 27, Color.WHITE);
        levelText.setTypeface(null, Typeface.BOLD);
        page.addView(levelText);

        expText = text("", 15, Color.rgb(60, 200, 255));
        page.addView(expText);

        ProgressBar progress = new ProgressBar(
            this, null, android.R.attr.progressBarStyleHorizontal
        );
        progress.setMax(100);
        progress.setProgressTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(0, 170, 255)
            )
        );

        page.addView(progress, new LinearLayout.LayoutParams(
            -1, 16
        ));

        TextView questTitle = text(
            "DAILY QUEST",
            21, Color.rgb(65, 190, 255)
        );
        questTitle.setTypeface(null, Typeface.BOLD);
        questTitle.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);

        LinearLayout.LayoutParams questParams =
            new LinearLayout.LayoutParams(-1, -2);
        questParams.setMargins(0, 28, 0, 8);

        page.addView(questTitle, questParams);

        questText = text("", 13, Color.WHITE);
        page.addView(questText);

        String[] descriptions = {
            "Lakukan Push Up sesuai jadwal latihanmu.",
            "Lakukan Sit Up sesuai jadwal latihanmu.",
            "Lakukan Squat sesuai jadwal latihanmu.",
            "Tahan posisi Plank sesuai targetmu.",
            "Selesaikan sesi lari sesuai jadwalmu."
        };

        for (int i = 0; i < quests.length; i++) {
            final String name = quests[i];

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(12, 8, 12, 8);
            card.setBackground(background(
                Color.rgb(12, 22, 42),
                Color.rgb(25, 105, 170)
            ));

            LinearLayout.LayoutParams cp =
                new LinearLayout.LayoutParams(-1, -2);
            cp.setMargins(0, 8, 0, 8);

            TextView nameText = text(
                name, 17, Color.WHITE
            );
            nameText.setTypeface(null, Typeface.BOLD);
            nameText.setGravity(
                Gravity.LEFT | Gravity.CENTER_VERTICAL
            );

            card.addView(nameText);

            TextView desc = text(
                descriptions[i], 12,
                Color.rgb(160, 190, 220)
            );
            desc.setGravity(
                Gravity.LEFT | Gravity.CENTER_VERTICAL
            );
            card.addView(desc);

            Button completeButton = new Button(this);
            completeButton.setText("SELESAIKAN MISI  +20 EXP");
            completeButton.setTextSize(12);

            completeButton.setOnClickListener(v -> {
                exp += 20;
                totalExp += 20;
                completed++;

                while (exp >= 100) {
                    exp -= 100;
                    level++;
                }

                save.edit()
                    .putInt("exp", exp)
                    .putInt("level", level)
                    .putInt("completed", completed)
                    .putInt("totalExp", totalExp)
                    .apply();

                buildUI();
            });

            card.addView(completeButton);
            page.addView(card, cp);
        }

        Button reset = new Button(this);
        reset.setText("RESET PROGRES");

        reset.setOnClickListener(v -> {
            new android.app.AlertDialog.Builder(this)
                .setTitle("Reset Progres")
                .setMessage("Yakin ingin menghapus semua progres?")
                .setNegativeButton("BATAL", null)
                .setPositiveButton("RESET", (d, w) -> {
                    exp = 0;
                    level = 1;
                    completed = 0;
                    totalExp = 0;

                    save.edit().clear().apply();
                    buildUI();
                })
                .show();
        });

        page.addView(reset);

        TextView footer = text(
            "SYSTEM DEVELOPED FOR YOUR TRAINING",
            10, Color.GRAY
        );
        page.addView(footer);

        scroll.addView(page);
        root.addView(scroll);

        setContentView(root);

        levelText.setText("LEVEL " + level);
        expText.setText(
            "EXP: " + exp + " / 100"
            + "\nTOTAL QUEST COMPLETED: " + completed
            + "\nTOTAL EXP EARNED: " + totalExp
        );

        progress.setProgress(exp);
    }
}
