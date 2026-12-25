package com.yusuf.aetheros;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.telecom.Call;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

public class AetherInCallActivity extends Activity implements AetherCallManager.Listener {

    private static volatile boolean showing = false;
    public static boolean isShowing() { return showing; }

    private float d;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView statusBadgeTv, avatarTv, callerNameTv, callerNumberTv, timerTv;
    private LinearLayout incomingButtonsRow, activeControlsBox, dtmfPad;
    private TextView muteBtn, speakerBtn, keypadBtn;
    private ObjectAnimator ringPulse;
    private long activeStartMs = 0L;

    private final Runnable timerTask = new Runnable() {
        @Override
        public void run() {
            if (activeStartMs > 0) {
                long sec = (System.currentTimeMillis() - activeStartMs) / 1000L;
                timerTv.setText(String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60));
                handler.postDelayed(this, 1000L);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.d = getResources().getDisplayMetrics().density;
        showing = true;

        setShowWhenLocked(true);
        setTurnScreenOn(true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(24), dp(64), dp(24), dp(42));
        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{ 0xFF061224, 0xFF040711, 0xFF000000 }
        );
        root.setBackground(bg);

        // Top Aether AI Call Badge
        statusBadgeTv = new TextView(this);
        statusBadgeTv.setText("●  AETHER OS  •  GELEN ARAMA");
        statusBadgeTv.setTextColor(0xFF38BDF8);
        statusBadgeTv.setTextSize(11.5f);
        statusBadgeTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        statusBadgeTv.setPadding(dp(14), dp(6), dp(14), dp(6));
        statusBadgeTv.setBackground(pillBg(0x2638BDF8, 0x6638BDF8));
        root.addView(statusBadgeTv);

        // Pulsing Neural Caller Avatar
        FrameLayout avatarWrap = new FrameLayout(this);
        LinearLayout.LayoutParams awLp = new LinearLayout.LayoutParams(dp(124), dp(124));
        awLp.topMargin = dp(38);
        awLp.bottomMargin = dp(20);

        View outerGlow = new View(this);
        outerGlow.setBackground(circleBg(0x3338BDF8, 0x8838BDF8));
        avatarWrap.addView(outerGlow, new FrameLayout.LayoutParams(dp(124), dp(124), Gravity.CENTER));

        avatarTv = new TextView(this);
        avatarTv.setText("A");
        avatarTv.setTextColor(Color.WHITE);
        avatarTv.setTextSize(38f);
        avatarTv.setTypeface(Typeface.DEFAULT_BOLD);
        avatarTv.setGravity(Gravity.CENTER);
        avatarTv.setBackground(circleBg(0xFF0F1B33, 0xAA38BDF8));
        avatarWrap.addView(avatarTv, new FrameLayout.LayoutParams(dp(96), dp(96), Gravity.CENTER));
        root.addView(avatarWrap, awLp);

        ringPulse = ObjectAnimator.ofFloat(outerGlow, "alpha", 0.35f, 1f);
        ringPulse.setDuration(1100L);
        ringPulse.setRepeatMode(ValueAnimator.REVERSE);
        ringPulse.setRepeatCount(ValueAnimator.INFINITE);
        ringPulse.start();

        callerNameTv = new TextView(this);
        callerNameTv.setText("Arayan Kişi");
        callerNameTv.setTextColor(Color.WHITE);
        callerNameTv.setTextSize(28f);
        callerNameTv.setTypeface(Typeface.create("sans-serif-light", Typeface.BOLD));
        callerNameTv.setGravity(Gravity.CENTER);
        root.addView(callerNameTv);

        callerNumberTv = new TextView(this);
        callerNumberTv.setText("");
        callerNumberTv.setTextColor(0xFF94A3B8);
        callerNumberTv.setTextSize(15f);
        callerNumberTv.setTypeface(Typeface.MONOSPACE);
        callerNumberTv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams numLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        numLp.topMargin = dp(6);
        root.addView(callerNumberTv, numLp);

        timerTv = new TextView(this);
        timerTv.setText("Çalıyor...");
        timerTv.setTextColor(0xFF00E676);
        timerTv.setTextSize(14f);
        timerTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        timerTv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tmLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tmLp.topMargin = dp(10);
        root.addView(timerTv, tmLp);

        // Spacer
        root.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1f));

        // Optional DTMF Keypad (toggled during active call)
        dtmfPad = buildDtmfPad();
        dtmfPad.setVisibility(View.GONE);
        root.addView(dtmfPad);

        // Incoming Call Accept / Reject Row
        incomingButtonsRow = new LinearLayout(this);
        incomingButtonsRow.setOrientation(LinearLayout.HORIZONTAL);
        incomingButtonsRow.setGravity(Gravity.CENTER);

        TextView rejectBtn = makeRoundActionBtn("✕\nReddet", 0xFFFF3B5C, () -> AetherCallManager.rejectOrHangup());
        TextView acceptBtn = makeRoundActionBtn("✓\nCevapla", 0xFF00C853, () -> AetherCallManager.answer());
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(dp(92), dp(92));
        b1.rightMargin = dp(56);
        incomingButtonsRow.addView(rejectBtn, b1);
        incomingButtonsRow.addView(acceptBtn, new LinearLayout.LayoutParams(dp(92), dp(92)));
        root.addView(incomingButtonsRow);

        // Active Call Controls
        activeControlsBox = new LinearLayout(this);
        activeControlsBox.setOrientation(LinearLayout.VERTICAL);
        activeControlsBox.setGravity(Gravity.CENTER_HORIZONTAL);
        activeControlsBox.setVisibility(View.GONE);

        LinearLayout toolsRow = new LinearLayout(this);
        toolsRow.setOrientation(LinearLayout.HORIZONTAL);
        toolsRow.setGravity(Gravity.CENTER);

        muteBtn = makeToolCircle("Sessiz", () -> {
            boolean m = AetherCallManager.toggleMute();
            muteBtn.setBackground(circleBg(m ? 0xFF38BDF8 : 0x22FFFFFF, m ? 0xFF38BDF8 : 0x44FFFFFF));
            muteBtn.setTextColor(m ? 0xFF040711 : Color.WHITE);
        });
        speakerBtn = makeToolCircle("Hoparlör", () -> {
            boolean s = AetherCallManager.toggleSpeaker();
            speakerBtn.setBackground(circleBg(s ? 0xFF38BDF8 : 0x22FFFFFF, s ? 0xFF38BDF8 : 0x44FFFFFF));
            speakerBtn.setTextColor(s ? 0xFF040711 : Color.WHITE);
        });
        keypadBtn = makeToolCircle("Tuşlar", () -> {
            boolean show = dtmfPad.getVisibility() != View.VISIBLE;
            dtmfPad.setVisibility(show ? View.VISIBLE : View.GONE);
        });

        LinearLayout.LayoutParams tLp1 = new LinearLayout.LayoutParams(dp(76), dp(76));
        tLp1.rightMargin = dp(20);
        LinearLayout.LayoutParams tLp2 = new LinearLayout.LayoutParams(dp(76), dp(76));
        tLp2.rightMargin = dp(20);
        toolsRow.addView(muteBtn, tLp1);
        toolsRow.addView(speakerBtn, tLp2);
        toolsRow.addView(keypadBtn, new LinearLayout.LayoutParams(dp(76), dp(76)));
        activeControlsBox.addView(toolsRow);

        TextView endBtn = makeRoundActionBtn("Kapat", 0xFFFF3B5C, () -> AetherCallManager.rejectOrHangup());
        LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(dp(84), dp(84));
        eLp.topMargin = dp(26);
        activeControlsBox.addView(endBtn, eLp);
        root.addView(activeControlsBox);

        setContentView(root);
        AetherCallManager.setListener(this);
        bindCall(AetherCallManager.getCurrentCall());
    }

    private void bindCall(Call call) {
        if (call == null) {
            if (getIntent() != null && getIntent().getBooleanExtra("preview", false)) {
                callerNameTv.setText("Örnek Arama (Aether)");
                callerNumberTv.setText("+90 532 000 00 00");
                avatarTv.setText("Ö");
                timerTv.setText("Gelen Arama Önizleme");
                incomingButtonsRow.setVisibility(View.VISIBLE);
                activeControlsBox.setVisibility(View.GONE);
                return;
            }
            finish();
            return;
        }
        String num = AetherCallManager.getPhoneNumber(call);
        String name = AetherCallManager.lookupContactName(this, num);
        if (name != null && !name.isEmpty()) {
            callerNameTv.setText(name);
            callerNumberTv.setText(num);
            avatarTv.setText(name.substring(0, 1).toUpperCase(new Locale("tr", "TR")));
        } else {
            callerNameTv.setText(num);
            callerNumberTv.setText("Aether Arama");
            avatarTv.setText("#");
        }
        updateForState(call.getState());
    }

    @Override
    public void onCallStateChanged(Call call, int state) {
        runOnUiThread(() -> {
            if (state == Call.STATE_DISCONNECTED) {
                statusBadgeTv.setText("●  ARAMA SONLANDI");
                timerTv.setText("Sonlandı");
                activeStartMs = 0L;
                handler.removeCallbacks(timerTask);
                handler.postDelayed(this::finish, 700L);
            } else {
                bindCall(call);
            }
        });
    }

    private void updateForState(int state) {
        if (state == Call.STATE_RINGING) {
            statusBadgeTv.setText("●  AETHER OS  •  GELEN ARAMA");
            timerTv.setText("Çalıyor...");
            incomingButtonsRow.setVisibility(View.VISIBLE);
            activeControlsBox.setVisibility(View.GONE);
        } else if (state == Call.STATE_DIALING || state == Call.STATE_CONNECTING) {
            statusBadgeTv.setText("●  AETHER OS  •  ARANIYOR");
            timerTv.setText("Bağlanıyor...");
            incomingButtonsRow.setVisibility(View.GONE);
            activeControlsBox.setVisibility(View.VISIBLE);
        } else if (state == Call.STATE_ACTIVE) {
            statusBadgeTv.setText("●  AETHER OS  •  ARAMA AKTİF");
            incomingButtonsRow.setVisibility(View.GONE);
            activeControlsBox.setVisibility(View.VISIBLE);
            if (activeStartMs == 0L) {
                activeStartMs = System.currentTimeMillis();
                handler.post(timerTask);
            }
        }
    }

    private LinearLayout buildDtmfPad() {
        LinearLayout pad = new LinearLayout(this);
        pad.setOrientation(LinearLayout.VERTICAL);
        pad.setGravity(Gravity.CENTER_HORIZONTAL);
        pad.setPadding(0, 0, 0, dp(16));
        String[][] rows = {
            {"1","2","3"}, {"4","5","6"}, {"7","8","9"}, {"*","0","#"}
        };
        for (String[] r : rows) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER);
            for (String k : r) {
                TextView btn = new TextView(this);
                btn.setText(k);
                btn.setTextColor(Color.WHITE);
                btn.setTextSize(18f);
                btn.setTypeface(Typeface.DEFAULT_BOLD);
                btn.setGravity(Gravity.CENTER);
                btn.setBackground(circleBg(0x22FFFFFF, 0x33FFFFFF));
                btn.setOnClickListener(v -> AetherCallManager.sendDtmf(k.charAt(0)));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(56), dp(56));
                lp.setMargins(dp(8), dp(4), dp(8), dp(4));
                row.addView(btn, lp);
            }
            pad.addView(row);
        }
        return pad;
    }

    private TextView makeRoundActionBtn(String label, int color, Runnable onClick) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(13f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(circleBg(color, 0x55FFFFFF));
        tv.setOnClickListener(v -> onClick.run());
        return tv;
    }

    private TextView makeToolCircle(String label, Runnable onClick) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(11.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(circleBg(0x22FFFFFF, 0x44FFFFFF));
        tv.setOnClickListener(v -> onClick.run());
        return tv;
    }

    private GradientDrawable circleBg(int fill, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(fill);
        g.setStroke(dp(1), stroke);
        return g;
    }

    private GradientDrawable pillBg(int fill, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(20));
        g.setStroke(dp(1), stroke);
        return g;
    }

    @Override
    protected void onDestroy() {
        showing = false;
        handler.removeCallbacks(timerTask);
        if (ringPulse != null) ringPulse.cancel();
        AetherCallManager.setListener(null);
        super.onDestroy();
    }

    private int dp(int v) { return Math.round(v * d); }
}
