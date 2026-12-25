package com.yusuf.aetheros;

import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.telephony.TelephonyManager;

public class AetherCoreService extends Service {

    private static final String CHANNEL_ID = "aether_core_active";
    private static final int NOTIF_ID = 3001;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private SensorManager sensorManager;
    private Sensor proximitySensor;
    private volatile boolean isNearPocket = false;
    private volatile boolean receiverRegistered = false;
    private volatile boolean armedForLockCycle = false;
    private volatile long lastScreenOffMs = 0L;

    public static void start(Context context) {
        try {
            Intent i = new Intent(context.getApplicationContext(), AetherCoreService.class);
            context.getApplicationContext().startForegroundService(i);
        } catch (Exception ignored) {}
    }

    private final SensorEventListener proxListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            if (event.values != null && event.values.length > 0 && proximitySensor != null) {
                boolean near = event.values[0] < Math.min(3.0f, proximitySensor.getMaximumRange());
                isNearPocket = near;
                if (near && AetherLockHudActivity.isShowing()) {
                    AetherLockHudActivity.dismissForPocket();
                }
            }
        }
        @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };

    private final Runnable autoLaunchOnLockRunnable = () -> {
        AetherStore store = new AetherStore(this);
        if (!store.isHudEnabled() || !store.isHudAutoOnLock()) return;
        if (isNearPocket || isInCall() || AetherInCallActivity.isShowing() || !isBatterySafe()) return;
        launchHud(true);
    };

    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) return;
            String action = intent.getAction();

            if (Intent.ACTION_SCREEN_OFF.equals(action)) {
                long now = System.currentTimeMillis();
                lastScreenOffMs = now;
                handler.removeCallbacks(autoLaunchOnLockRunnable);

                boolean wasShowingHud = AetherLockHudActivity.isShowing()
                    || (now - AetherLockHudActivity.getLastClosedOnSleepMs() < 1500L);
                AetherLockHudActivity.dismissOnScreenOff();

                AetherStore store = new AetherStore(AetherCoreService.this);
                AetherDataManager.refreshIfStale(AetherCoreService.this, null);

                if (store.isHudEnabled() && store.isHudAutoOnLock() && !wasShowingHud
                    && !isNearPocket && !isInCall() && !AetherInCallActivity.isShowing() && isBatterySafe()) {
                    armedForLockCycle = false;
                    handler.postDelayed(autoLaunchOnLockRunnable, 550L);
                } else {
                    armedForLockCycle = true;
                }
            } else if (Intent.ACTION_SCREEN_ON.equals(action)) {
                handler.removeCallbacks(autoLaunchOnLockRunnable);

                AetherStore store = new AetherStore(AetherCoreService.this);
                if (!store.isHudEnabled() || !store.isHudOnWake()) return;
                if (!armedForLockCycle) return;

                long now = System.currentTimeMillis();
                if (now - lastScreenOffMs < 400L) return;
                if (now - AetherLockHudActivity.getLastDismissedAtMs() < 1200L) return;
                if (AetherLockHudActivity.isShowing() || AetherInCallActivity.isShowing() || isInCall()) return;

                KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
                if (km != null && km.isKeyguardLocked()) {
                    armedForLockCycle = false;
                    launchHud(false);
                }
            } else if (Intent.ACTION_USER_PRESENT.equals(action)) {
                armedForLockCycle = false;
                handler.removeCallbacks(autoLaunchOnLockRunnable);
                AetherLockHudActivity.dismissIfShowing();
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        promoteToForeground();
        try {
            sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
            if (sensorManager != null) {
                proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY);
                if (proximitySensor != null) {
                    sensorManager.registerListener(proxListener, proximitySensor, SensorManager.SENSOR_DELAY_NORMAL);
                }
            }
        } catch (Exception ignored) {}

        if (!receiverRegistered) {
            IntentFilter filter = new IntentFilter();
            filter.addAction(Intent.ACTION_SCREEN_OFF);
            filter.addAction(Intent.ACTION_SCREEN_ON);
            filter.addAction(Intent.ACTION_USER_PRESENT);
            registerReceiver(screenReceiver, filter);
            receiverRegistered = true;
        }
        AetherDataManager.refreshIfStale(this, null);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        promoteToForeground();
        return START_STICKY;
    }

    private void promoteToForeground() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "Aether OS Çekirdek Servisi", NotificationManager.IMPORTANCE_MIN);
                ch.setShowBadge(false);
                ch.setSound(null, null);
                ch.enableVibration(false);
                ch.enableLights(false);
                nm.createNotificationChannel(ch);
            }

            Intent openIntent = new Intent(this, AetherHomeActivity.class);
            PendingIntent pi = PendingIntent.getActivity(
                this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

            Notification notif = new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_aether_logo)
                .setContentTitle("Aether OS 1.0 • AI & Kilit HUD Aktif")
                .setContentText("Canlı kilit ekranı senkronu ve AI çekirdeği çalışıyor")
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(pi)
                .build();

            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIF_ID, notif);
            }
        } catch (Exception ignored) {}
    }

    @SuppressWarnings("deprecation")
    private void launchHud(boolean wakeScreen) {
        try {
            if (wakeScreen) {
                PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
                if (pm != null) {
                    PowerManager.WakeLock wl = pm.newWakeLock(
                        PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
                        "AetherOS:HudAutoWake");
                    wl.acquire(2500L);
                }
            }
            Intent i = new Intent(getApplicationContext(), AetherLockHudActivity.class);
            i.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP
                    | Intent.FLAG_ACTIVITY_NO_ANIMATION
            );
            startActivity(i);
        } catch (Exception ignored) {}
    }

    private boolean isBatterySafe() {
        try {
            Intent bi = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (bi != null) {
                int lvl = bi.getIntExtra(BatteryManager.EXTRA_LEVEL, 50);
                int scale = bi.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                int status = bi.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                    || status == BatteryManager.BATTERY_STATUS_FULL;
                int pct = Math.round((lvl * 100f) / Math.max(1, scale));
                return charging || pct >= 10;
            }
        } catch (Exception ignored) {}
        return true;
    }

    private boolean isInCall() {
        try {
            TelephonyManager tm = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
            if (tm != null) return tm.getCallState() != TelephonyManager.CALL_STATE_IDLE;
        } catch (Exception ignored) {}
        return false;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(autoLaunchOnLockRunnable);
        if (sensorManager != null) {
            try { sensorManager.unregisterListener(proxListener); } catch (Exception ignored) {}
        }
        if (receiverRegistered) {
            try { unregisterReceiver(screenReceiver); } catch (Exception ignored) {}
            receiverRegistered = false;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
