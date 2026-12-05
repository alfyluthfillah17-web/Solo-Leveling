package com.sololeveling.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.IBinder;
import android.os.Looper;

/** Foreground GPS recorder so a running session can continue while the screen is off. */
public class JoggingLocationService extends Service {
    public static final String ACTION_START = "com.sololeveling.app.JOG_START";
    public static final String ACTION_PAUSE = "com.sololeveling.app.JOG_PAUSE";
    public static final String ACTION_STOP = "com.sololeveling.app.JOG_STOP";
    private static final String CHANNEL = "hunter_jogging_tracking";
    private LocationManager manager;
    private SharedPreferences prefs;
    private Location last;
    private boolean tracking;
    private long lastFixTime = 0L;
    private static final float MAX_JOG_SPEED_MPS = 7.0f;
    private static final long MAX_SEGMENT_GAP_MS = 30000L;

    @Override public void onCreate() {
        super.onCreate();
        manager = (LocationManager) getSystemService(LOCATION_SERVICE);
        prefs = getSharedPreferences("JoggingService", MODE_PRIVATE);
        createChannel();
        // Restore the last accepted GPS point so the first fix after a service
        // restart does not create an artificial jump in the recorded distance.
        if (prefs.contains("last_lat") && prefs.contains("last_lon")) {
            last = new Location("restored");
            last.setLatitude(prefs.getFloat("last_lat", 0f));
            last.setLongitude(prefs.getFloat("last_lon", 0f));
            lastFixTime = prefs.getLong("last_fix_time", 0L);
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (ACTION_START.equals(action)) startTracking();
        else if (ACTION_PAUSE.equals(action)) { pauseTracking(); stopSelf(); }
        else if (ACTION_STOP.equals(action)) { pauseTracking(); stopForeground(true); stopSelf(); }
        else if (intent == null && prefs.getBoolean("tracking_active", false)) {
            // Android may recreate a sticky service after reclaiming its process.
            startTracking();
        }
        return START_STICKY;
    }

    private void startTracking() {
        if (tracking) return;
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            stopSelf(); return;
        }
        try {
            startForeground(7401, buildNotification());
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 2f, listener, Looper.getMainLooper());
            tracking = true;
            prefs.edit().putBoolean("tracking_active", true).commit();
        } catch (SecurityException | IllegalArgumentException | IllegalStateException e) {
            prefs.edit().putBoolean("tracking_active", false).commit();
            stopForeground(true); stopSelf();
        }
    }

    private void pauseTracking() {
        if (manager != null) manager.removeUpdates(listener);
        tracking = false;
        if (prefs != null) prefs.edit().putBoolean("tracking_active", false).commit();
        last = null;
        lastFixTime = 0L;
        prefs.edit().remove("last_lat").remove("last_lon").remove("last_fix_time").apply();
        stopForeground(true);
    }

    private final LocationListener listener = new LocationListener() {
        @Override public void onLocationChanged(Location loc) {
            if (!tracking || loc == null || (loc.hasAccuracy() && loc.getAccuracy() > 25f)) return;
            // Reject stale/out-of-order fixes and implausible jumps. A long GPS gap
            // starts a new segment rather than drawing/charging the missing distance.
            long fixTime = loc.getTime();
            if (fixTime <= 0L) fixTime = System.currentTimeMillis();
            if (lastFixTime > 0L && fixTime <= lastFixTime) return;
            double meters = prefs.getFloat("meters", 0f);
            if (last != null && lastFixTime > 0L) {
                long gap = fixTime - lastFixTime;
                float[] d = new float[1];
                Location.distanceBetween(last.getLatitude(), last.getLongitude(), loc.getLatitude(), loc.getLongitude(), d);
                float accuracyAllowance = (last.hasAccuracy() ? last.getAccuracy() : 0f) + (loc.hasAccuracy() ? loc.getAccuracy() : 0f);
                float plausibleDistance = Math.max(0f, d[0] - Math.min(accuracyAllowance, 20f));
                if (gap > 0L && gap <= MAX_SEGMENT_GAP_MS && plausibleDistance >= 1.5f &&
                    plausibleDistance / (gap / 1000f) <= MAX_JOG_SPEED_MPS) {
                    meters += plausibleDistance;
                }
            }
            last = new Location(loc);
            lastFixTime = fixTime;
            prefs.edit().putFloat("meters", (float) meters).putFloat("last_lat", (float) loc.getLatitude())
                .putFloat("last_lon", (float) loc.getLongitude()).putLong("last_fix_time", fixTime).apply();
            Intent update = new Intent(MainActivity.JOG_ACTION);
            update.setPackage(getPackageName());
            update.putExtra("lat", loc.getLatitude()); update.putExtra("lon", loc.getLongitude()); update.putExtra("meters", meters);
            update.putExtra("accuracy", loc.hasAccuracy() ? loc.getAccuracy() : -1f);
            sendBroadcast(update);
        }
        @Override public void onProviderDisabled(String provider) { pauseTracking(); stopSelf(); }
        @Override public void onProviderEnabled(String provider) { }
        @Override public void onStatusChanged(String provider, int status, android.os.Bundle extras) { }
    };

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "Hunter Jogging GPS", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Menjaga rekaman rute jogging tetap berjalan saat layar mati.");
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(channel);
        }
    }

    private Notification buildNotification() {
        Intent open = new Intent(this, MainActivity.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pending = PendingIntent.getActivity(this, 7401, open, flags);
        if (Build.VERSION.SDK_INT >= 26) {
            return new Notification.Builder(this, CHANNEL).setContentTitle("HUNTER SYSTEM — JOGGING")
                .setContentText("GPS sedang merekam rute jogging.").setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentIntent(pending).setOngoing(true).build();
        }
        return new Notification.Builder(this).setContentTitle("HUNTER SYSTEM — JOGGING")
            .setContentText("GPS sedang merekam rute jogging.").setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentIntent(pending).setOngoing(true).build();
    }

    @Override public void onDestroy() {
        // Do not clear tracking_active here: if Android kills the process,
        // START_STICKY can recreate the service and resume GPS recording.
        // Explicit PAUSE/STOP actions already clear the persisted flag.
        if (manager != null) manager.removeUpdates(listener);
        tracking = false;
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
