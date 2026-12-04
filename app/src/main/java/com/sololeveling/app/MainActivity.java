package com.sololeveling.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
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
import android.widget.*;
import java.util.*;
import java.text.SimpleDateFormat;

public class MainActivity extends Activity {

    SharedPreferences save;

    int level, exp, totalExp;
    int str, agi, vit, intel;

    LinearLayout page;
    String hunterName = "HUNTER";
    String avatarUri = "";
    static final int PICK_AVATAR = 2101;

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

        space(16);

        heading("▣ HUNTER PROFILE");
        addProfileCard();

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
