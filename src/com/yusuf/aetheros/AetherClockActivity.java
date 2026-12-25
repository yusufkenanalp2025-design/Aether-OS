package com.yusuf.aetheros;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.AlarmClock;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class AetherClockActivity extends Activity {

    private float d;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView heroClockTv, heroDateTv, swDisplayTv, swToggleBtn;
    private TextView tzLonTv, tzNyTv, tzTokTv;

    private boolean swRunning = false;
    private long swElapsedMs = 0L;
    private long swLastStartMs = 0L;

    private final SimpleDateFormat mainFmt = new SimpleDateFormat("HH:mm:ss", new Locale("tr", "TR"));
    private final SimpleDateFormat dateFmt = new SimpleDateFormat("d MMMM yyyy, EEEE", new Locale("tr", "TR"));
    private final SimpleDateFormat hmFmt = new SimpleDateFormat("HH:mm", new Locale("tr", "TR"));

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            Date now = new Date();
            heroClockTv.setText(mainFmt.format(now));
            heroDateTv.setText(dateFmt.format(now));

            hmFmt.setTimeZone(TimeZone.getTimeZone("Europe/London"));
            tzLonTv.setText(hmFmt.format(now));
            hmFmt.setTimeZone(TimeZone.getTimeZone("America/New_York"));
            tzNyTv.setText(hmFmt.format(now));
            hmFmt.setTimeZone(TimeZone.getTimeZone("Asia/Tokyo"));
            tzTokTv.setText(hmFmt.format(now));

            if (swRunning) {
                long total = swElapsedMs + (System.currentTimeMillis() - swLastStartMs);
                swDisplayTv.setText(formatSw(total));
            }
            handler.postDelayed(this, swRunning ? 50L : 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.d = getResources().getDisplayMetrics().density;

        ScrollView sv = new ScrollView(this);
        sv.setBackground(new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{ 0xFF071326, 0xFF060A15, 0xFF0D0A1F, 0xFF050811 }
        ));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(48), dp(20), dp(28));

        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("Aether Saat");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        hdr.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView alarmBtn = new TextView(this);
        alarmBtn.setText("+ Alarm");
        alarmBtn.setTextColor(0xFF040711);
        alarmBtn.setTextSize(13f);
        alarmBtn.setTypeface(Typeface.DEFAULT_BOLD);
        alarmBtn.setPadding(dp(14), dp(8), dp(14), dp(8));
        alarmBtn.setBackground(glassBg(0xFFA78BFA, 0xFFA78BFA, 18));
        alarmBtn.setOnClickListener(v -> {
            try { startActivity(new Intent(AlarmClock.ACTION_SET_ALARM)); }
            catch (Exception ignored) {}
        });
        hdr.addView(alarmBtn);
        root.addView(hdr);

        // Hero Clock Glass Card
        LinearLayout heroCard = new LinearLayout(this);
        heroCard.setOrientation(LinearLayout.VERTICAL);
        heroCard.setGravity(Gravity.CENTER_HORIZONTAL);
        heroCard.setPadding(dp(18), dp(26), dp(18), dp(26));
        heroCard.setBackground(glassBg(0xCC0D1526, 0x44A78BFA, 24));
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hLp.topMargin = dp(18);
        hLp.bottomMargin = dp(16);

        heroClockTv = new TextView(this);
        heroClockTv.setText("00:00:00");
        heroClockTv.setTextColor(Color.WHITE);
        heroClockTv.setTextSize(50f);
        heroClockTv.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
        heroClockTv.setShadowLayer(18f, 0f, 0f, 0x66A78BFA);
        heroCard.addView(heroClockTv);

        heroDateTv = new TextView(this);
        heroDateTv.setText("");
        heroDateTv.setTextColor(0xFF94A3B8);
        heroDateTv.setTextSize(13.5f);
        heroDateTv.setTypeface(Typeface.MONOSPACE);
        heroCard.addView(heroDateTv);
        root.addView(heroCard, hLp);

        // World Clocks Card
        LinearLayout tzCard = new LinearLayout(this);
        tzCard.setOrientation(LinearLayout.VERTICAL);
        tzCard.setPadding(dp(16), dp(14), dp(16), dp(14));
        tzCard.setBackground(glassBg(0xB80C1322, 0x26FFFFFF, 22));
        LinearLayout.LayoutParams tzLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tzLp.bottomMargin = dp(16);

        TextView tzHdr = new TextView(this);
        tzHdr.setText("DÜNYA SAATLERİ");
        tzHdr.setTextColor(0xFF38BDF8);
        tzHdr.setTextSize(11f);
        tzHdr.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tzCard.addView(tzHdr);

        tzLonTv = addTzRow(tzCard, "Londra (GMT)");
        tzNyTv = addTzRow(tzCard, "New York (EST)");
        tzTokTv = addTzRow(tzCard, "Tokyo (JST)");
        root.addView(tzCard, tzLp);

        // Stopwatch Card
        LinearLayout swCard = new LinearLayout(this);
        swCard.setOrientation(LinearLayout.VERTICAL);
        swCard.setGravity(Gravity.CENTER_HORIZONTAL);
        swCard.setPadding(dp(16), dp(18), dp(16), dp(18));
        swCard.setBackground(glassBg(0xB80C1322, 0x3338BDF8, 22));

        TextView swTag = new TextView(this);
        swTag.setText("KRONOMETRE");
        swTag.setTextColor(0xFF00E676);
        swTag.setTextSize(11f);
        swTag.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        swCard.addView(swTag);

        swDisplayTv = new TextView(this);
        swDisplayTv.setText("00:00.00");
        swDisplayTv.setTextColor(Color.WHITE);
        swDisplayTv.setTextSize(38f);
        swDisplayTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        swDisplayTv.setPadding(0, dp(10), 0, dp(16));
        swCard.addView(swDisplayTv);

        LinearLayout swBtns = new LinearLayout(this);
        swBtns.setOrientation(LinearLayout.HORIZONTAL);
        swToggleBtn = new TextView(this);
        swToggleBtn.setText("Başlat");
        swToggleBtn.setTextColor(0xFF040711);
        swToggleBtn.setTextSize(14f);
        swToggleBtn.setTypeface(Typeface.DEFAULT_BOLD);
        swToggleBtn.setGravity(Gravity.CENTER);
        swToggleBtn.setPadding(dp(24), dp(11), dp(24), dp(11));
        swToggleBtn.setBackground(glassBg(0xFF00E676, 0xFF00E676, 18));
        swToggleBtn.setOnClickListener(v -> {
            if (swRunning) {
                swElapsedMs += System.currentTimeMillis() - swLastStartMs;
                swRunning = false;
                swToggleBtn.setText("Devam Et");
                swToggleBtn.setBackground(glassBg(0xFF00E676, 0xFF00E676, 18));
            } else {
                swLastStartMs = System.currentTimeMillis();
                swRunning = true;
                swToggleBtn.setText("Duraklat");
                swToggleBtn.setBackground(glassBg(0xFFFBBF24, 0xFFFBBF24, 18));
                handler.removeCallbacks(ticker);
                handler.post(ticker);
            }
        });

        TextView resetBtn = new TextView(this);
        resetBtn.setText("Sıfırla");
        resetBtn.setTextColor(Color.WHITE);
        resetBtn.setTextSize(14f);
        resetBtn.setGravity(Gravity.CENTER);
        resetBtn.setPadding(dp(22), dp(11), dp(22), dp(11));
        resetBtn.setBackground(glassBg(0x22FFFFFF, 0x44FFFFFF, 18));
        resetBtn.setOnClickListener(v -> {
            swRunning = false;
            swElapsedMs = 0L;
            swDisplayTv.setText("00:00.00");
            swToggleBtn.setText("Başlat");
            swToggleBtn.setBackground(glassBg(0xFF00E676, 0xFF00E676, 18));
        });

        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        b1.rightMargin = dp(10);
        swBtns.addView(swToggleBtn, b1);
        swBtns.addView(resetBtn, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        swCard.addView(swBtns, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(swCard);

        sv.addView(root);
        setContentView(sv);
    }

    private TextView addTzRow(LinearLayout parent, String city) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(4));

        TextView cTv = new TextView(this);
        cTv.setText(city);
        cTv.setTextColor(0xFFE2E8F0);
        cTv.setTextSize(14.5f);
        row.addView(cTv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tTv = new TextView(this);
        tTv.setText("--:--");
        tTv.setTextColor(Color.WHITE);
        tTv.setTextSize(18f);
        tTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        row.addView(tTv);
        parent.addView(row);
        return tTv;
    }

    private String formatSw(long ms) {
        long min = (ms / 60000L);
        long sec = (ms / 1000L) % 60L;
        long cs = (ms / 10L) % 100L;
        return String.format(Locale.US, "%02d:%02d.%02d", min, sec, cs);
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
    }

    private GradientDrawable glassBg(int fill, int stroke, int radDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radDp));
        g.setStroke(dp(1), stroke);
        return g;
    }

    private int dp(int v) { return Math.round(v * d); }
}
