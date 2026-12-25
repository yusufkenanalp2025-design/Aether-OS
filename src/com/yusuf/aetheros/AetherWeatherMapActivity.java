package com.yusuf.aetheros;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

public class AetherWeatherMapActivity extends Activity {

    private float d;
    private TextView locTv, weatherTv, fxHeaderTv, usdTv, eurTv, gbpTv;
    private AetherMiniMapView mapView;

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
        root.setPadding(dp(18), dp(48), dp(18), dp(28));

        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("Aether Harita & Hava");
        title.setTextColor(Color.WHITE);
        title.setTextSize(21f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        hdr.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView syncBtn = new TextView(this);
        syncBtn.setText("↻ Güncelle");
        syncBtn.setTextColor(0xFF040711);
        syncBtn.setTextSize(12.5f);
        syncBtn.setTypeface(Typeface.DEFAULT_BOLD);
        syncBtn.setPadding(dp(12), dp(7), dp(12), dp(7));
        syncBtn.setBackground(glassBg(0xFF38BDF8, 0xFF38BDF8, 16));
        syncBtn.setOnClickListener(v -> {
            Toast.makeText(this, "Canlı veriler yenileniyor...", Toast.LENGTH_SHORT).show();
            AetherDataManager.refreshNow(this, () -> runOnUiThread(this::bindData));
        });
        hdr.addView(syncBtn);
        root.addView(hdr);

        // Weather & Location Glass Card
        LinearLayout wCard = new LinearLayout(this);
        wCard.setOrientation(LinearLayout.VERTICAL);
        wCard.setPadding(dp(16), dp(16), dp(16), dp(16));
        wCard.setBackground(glassBg(0xCC0D1526, 0x4438BDF8, 22));
        LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wLp.topMargin = dp(16);
        wLp.bottomMargin = dp(14);

        TextView wTag = new TextView(this);
        wTag.setText("CANLI KONUM & HAVA DURUMU");
        wTag.setTextColor(0xFF38BDF8);
        wTag.setTextSize(10.5f);
        wTag.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        wCard.addView(wTag);

        locTv = new TextView(this);
        locTv.setText("Konum alınıyor...");
        locTv.setTextColor(Color.WHITE);
        locTv.setTextSize(20f);
        locTv.setTypeface(Typeface.DEFAULT_BOLD);
        locTv.setPadding(0, dp(6), 0, dp(4));
        wCard.addView(locTv);

        weatherTv = new TextView(this);
        weatherTv.setText("");
        weatherTv.setTextColor(0xFFDCE6FF);
        weatherTv.setTextSize(14f);
        wCard.addView(weatherTv);
        root.addView(wCard, wLp);

        // Live Google Map Card
        mapView = new AetherMiniMapView(this);
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(260));
        mLp.bottomMargin = dp(14);
        root.addView(mapView, mLp);

        // Live Color-Coded FX Panel
        LinearLayout fxCard = new LinearLayout(this);
        fxCard.setOrientation(LinearLayout.VERTICAL);
        fxCard.setPadding(dp(16), dp(14), dp(16), dp(14));
        fxCard.setBackground(glassBg(0xCC0D1526, 0x33FFFFFF, 22));

        fxHeaderTv = new TextView(this);
        fxHeaderTv.setText("CANLI DÖVİZ PİYASASI");
        fxHeaderTv.setTextColor(0xFFFBBF24);
        fxHeaderTv.setTextSize(10.5f);
        fxHeaderTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        fxCard.addView(fxHeaderTv);

        usdTv = makeFxLine(fxCard);
        eurTv = makeFxLine(fxCard);
        gbpTv = makeFxLine(fxCard);
        root.addView(fxCard);

        // Open Navigation button
        TextView navBtn = new TextView(this);
        navBtn.setText("Google Haritalar'da Yol Tarifi Aç ▸");
        navBtn.setTextColor(0xFF7DD3FC);
        navBtn.setTextSize(13f);
        navBtn.setTypeface(Typeface.DEFAULT_BOLD);
        navBtn.setGravity(Gravity.CENTER);
        navBtn.setPadding(dp(14), dp(12), dp(14), dp(12));
        navBtn.setBackground(glassBg(0x2238BDF8, 0x5538BDF8, 18));
        navBtn.setOnClickListener(v -> {
            AetherDataManager.HudSnapshot s = AetherDataManager.getCached(this);
            String uri = s.hasCoords ? String.format(Locale.US, "geo:%.5f,%.5f", s.lat, s.lon) : "geo:0,0";
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(uri))); }
            catch (Exception ignored) {}
        });
        LinearLayout.LayoutParams nLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nLp.topMargin = dp(14);
        root.addView(navBtn, nLp);

        sv.addView(root);
        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        bindData();
        mapView.startRadar();
        AetherDataManager.startLiveSync(this, () -> runOnUiThread(this::bindData));
    }

    @Override
    protected void onPause() {
        super.onPause();
        mapView.stopRadar();
        AetherDataManager.stopLiveSync();
    }

    private void bindData() {
        AetherDataManager.HudSnapshot s = AetherDataManager.getCached(this);
        locTv.setText(s.locationName != null ? s.locationName : "Konum alınıyor...");
        weatherTv.setText(s.weatherText != null ? s.weatherText : "");
        fxHeaderTv.setText("CANLI DÖVİZ PİYASASI  •  " + s.fxTimeLabel);

        Locale tr = new Locale("tr", "TR");
        if (s.hasDetailedFx) {
            setFxRow(usdTv, "$ USD", s.usdPrice, s.usdChgPct, tr);
            setFxRow(eurTv, "€ EUR", s.eurPrice, s.eurChgPct, tr);
            setFxRow(gbpTv, "£ GBP", s.gbpPrice, s.gbpChgPct, tr);
        }
        Bitmap bm = AetherDataManager.loadCachedMap(this);
        mapView.setMapData(bm, s.pinRelX, s.pinRelY, s.lat, s.lon, s.hasCoords);
    }

    private void setFxRow(TextView tv, String sym, double price, double pct, Locale tr) {
        int col = pct > 0.0001 ? 0xFF00E676 : (pct < -0.0001 ? 0xFFFF3B5C : 0xFFFBBF24);
        String arr = pct > 0.0001 ? "▲" : (pct < -0.0001 ? "▼" : "•");
        tv.setTextColor(col);
        tv.setText(String.format(tr, "%s %s   ₺%.2f   (%+.2f%%)", sym, arr, price, pct));
    }

    private TextView makeFxLine(LinearLayout parent) {
        TextView tv = new TextView(this);
        tv.setText("—");
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(15.5f);
        tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tv.setPadding(0, dp(8), 0, dp(2));
        parent.addView(tv);
        return tv;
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
