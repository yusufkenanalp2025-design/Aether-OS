package com.yusuf.aetheros;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;

public class AetherLockHudActivity extends Activity {

    public static final String EXTRA_IS_PREVIEW = "is_preview";

    private static AetherLockHudActivity activeInstance;
    private static volatile long lastDismissedAtMs = 0L;
    private static volatile long lastClosedOnSleepMs = 0L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private AetherHudLayout hudLayout;
    private Runnable autoFinishTask;
    private boolean isPreviewMode = false;
    private float downY = 0f;
    private long lastTapMs = 0L;

    public static boolean isShowing() { return activeInstance != null; }
    public static long getLastDismissedAtMs() { return lastDismissedAtMs; }
    public static long getLastClosedOnSleepMs() { return lastClosedOnSleepMs; }

    public static void dismissOnScreenOff() {
        AetherLockHudActivity inst = activeInstance;
        if (inst != null) {
            lastClosedOnSleepMs = System.currentTimeMillis();
            inst.runOnUiThread(inst::finishGracefully);
        }
    }

    public static void dismissForPocket() {
        AetherLockHudActivity inst = activeInstance;
        if (inst != null) {
            lastClosedOnSleepMs = System.currentTimeMillis();
            inst.runOnUiThread(inst::finishGracefully);
        }
    }

    public static void dismissIfShowing() {
        AetherLockHudActivity inst = activeInstance;
        if (inst != null) {
            inst.runOnUiThread(inst::finishGracefully);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        overridePendingTransition(0, 0);
        activeInstance = this;

        isPreviewMode = getIntent() != null && getIntent().getBooleanExtra(EXTRA_IS_PREVIEW, false);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        hideSystemBars();

        final float d = getResources().getDisplayMetrics().density;
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        hudLayout = new AetherHudLayout(this);
        hudLayout.setPreviewMode(isPreviewMode);
        root.addView(hudLayout, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        root.setOnTouchListener((v, event) -> {
            if (isPreviewMode) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    finishGracefully();
                    return true;
                }
                return false;
            }
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    downY = event.getY();
                    long now = System.currentTimeMillis();
                    if (now - lastTapMs < 360L) {
                        finishGracefully();
                        return true;
                    }
                    lastTapMs = now;
                    return true;
                case MotionEvent.ACTION_UP:
                    if (event.getY() - downY < -80f * d) {
                        finishGracefully();
                    }
                    return true;
            }
            return false;
        });

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemBars();
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        boolean interactive = pm != null && pm.isInteractive();

        if (interactive) {
            AetherStore store = new AetherStore(this);
            isPreviewMode = getIntent() != null && getIntent().getBooleanExtra(EXTRA_IS_PREVIEW, false);
            if (!isPreviewMode && !store.isHudEnabled()) {
                finishGracefully();
                return;
            }

            if (isBatterySafeForAlwaysOn()) {
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            } else {
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }

            if (hudLayout != null) {
                hudLayout.setPreviewMode(isPreviewMode);
                hudLayout.setVisibility(View.VISIBLE);
                hudLayout.startHudSequence(this);
            }

            AetherDataManager.startLiveSync(this, () -> {
                if (hudLayout != null) {
                    hudLayout.onLiveDataSynchronized(AetherLockHudActivity.this);
                }
            });

            if (autoFinishTask != null) handler.removeCallbacks(autoFinishTask);
            int durSec = store.getHudDurationSec();
            if (durSec > 0) {
                autoFinishTask = this::finishGracefully;
                handler.postDelayed(autoFinishTask, durSec * 1000L);
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (autoFinishTask != null) handler.removeCallbacks(autoFinishTask);
        AetherDataManager.stopLiveSync();
        if (hudLayout != null) hudLayout.stopHudSequence();
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        isPreviewMode = intent != null && intent.getBooleanExtra(EXTRA_IS_PREVIEW, false);
    }

    private boolean isBatterySafeForAlwaysOn() {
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

    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        );
    }

    private void finishGracefully() {
        lastDismissedAtMs = System.currentTimeMillis();
        if (!isFinishing()) {
            finish();
            overridePendingTransition(0, 0);
        }
    }

    @Override
    protected void onDestroy() {
        if (autoFinishTask != null) handler.removeCallbacks(autoFinishTask);
        AetherDataManager.stopLiveSync();
        if (hudLayout != null) hudLayout.stopHudSequence();
        if (activeInstance == this) activeInstance = null;
        super.onDestroy();
    }
}
