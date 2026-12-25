package com.yusuf.aetheros;

import android.app.Activity;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AetherHomeActivity extends Activity {

    private float d;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView capsuleStatusTv;
    private TextView aiWidgetGreetTv;
    private TextView aiWidgetSubTv;
    private TextView mktUsdTv, mktEurTv, mktWeatherTv;

    private FrameLayout overlayHost;
    private TextView ccTorchBtn;
    private boolean appLibCategoryMode = true;

    private final List<AppEntry> cachedApps = new ArrayList<>();

    private static class AppEntry {
        String label;
        String pkg;
        Drawable icon;
        String category;
        int accent;
    }

    private final Runnable liveWidgetUpdater = new Runnable() {
        @Override
        public void run() {
            updateHomeWidgets();
            handler.postDelayed(this, 10000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.d = getResources().getDisplayMetrics().density;

        AetherCoreService.start(this);
        AetherDataManager.refreshIfStale(this, () -> runOnUiThread(this::updateHomeWidgets));
        AetherDataManager.refreshFxNow(this, () -> runOnUiThread(this::updateHomeWidgets));

        FrameLayout root = new FrameLayout(this);
        root.setBackground(makeAetherWallpaper());

        LinearLayout homeCol = new LinearLayout(this);
        homeCol.setOrientation(LinearLayout.VERTICAL);
        homeCol.setPadding(dp(18), dp(46), dp(18), dp(22));

        // 1. Dynamic AI Capsule Bar
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout capsule = new LinearLayout(this);
        capsule.setOrientation(LinearLayout.HORIZONTAL);
        capsule.setGravity(Gravity.CENTER_VERTICAL);
        capsule.setPadding(dp(12), dp(8), dp(14), dp(8));
        capsule.setBackground(glassBg(0xCC0A1120, 0x4438BDF8, 24));
        capsule.setOnClickListener(v -> startActivity(new Intent(this, AetherAiActivity.class)));

        View dot = new View(this);
        dot.setBackground(circleBg(0xFF00E676));
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(8), dp(8));
        dotLp.rightMargin = dp(8);
        capsule.addView(dot, dotLp);

        capsuleStatusTv = new TextView(this);
        capsuleStatusTv.setText("AETHER OS 1.0  •  AI HAZIR");
        capsuleStatusTv.setTextColor(Color.WHITE);
        capsuleStatusTv.setTextSize(11.5f);
        capsuleStatusTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        capsule.addView(capsuleStatusTv);

        topRow.addView(capsule, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView ccPill = new TextView(this);
        ccPill.setText("Kontrol ▾");
        ccPill.setTextColor(0xFF7DD3FC);
        ccPill.setTextSize(11.5f);
        ccPill.setTypeface(Typeface.DEFAULT_BOLD);
        ccPill.setPadding(dp(13), dp(8), dp(13), dp(8));
        ccPill.setBackground(glassBg(0x2838BDF8, 0x5538BDF8, 22));
        ccPill.setOnClickListener(v -> showControlCenter());
        LinearLayout.LayoutParams ccLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ccLp.leftMargin = dp(8);
        topRow.addView(ccPill, ccLp);

        homeCol.addView(topRow);

        // 2. Proactive AI + Live Market Widgets Row
        LinearLayout widgetsRow = new LinearLayout(this);
        widgetsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams wrLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(136));
        wrLp.topMargin = dp(18);
        wrLp.bottomMargin = dp(20);

        LinearLayout aiCard = new LinearLayout(this);
        aiCard.setOrientation(LinearLayout.VERTICAL);
        aiCard.setPadding(dp(14), dp(13), dp(14), dp(13));
        aiCard.setBackground(glassBg(0xCC0D172B, 0x5538BDF8, 24));
        aiCard.setOnClickListener(v -> startActivity(new Intent(this, AetherAiActivity.class)));

        TextView aiTag = new TextView(this);
        aiTag.setText("✦  AETHER AI");
        aiTag.setTextColor(0xFF38BDF8);
        aiTag.setTextSize(10.5f);
        aiTag.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        aiCard.addView(aiTag);

        aiWidgetGreetTv = new TextView(this);
        aiWidgetGreetTv.setText("Seni dinlemeye hazırım");
        aiWidgetGreetTv.setTextColor(Color.WHITE);
        aiWidgetGreetTv.setTextSize(14f);
        aiWidgetGreetTv.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams agLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        agLp.topMargin = dp(6);
        aiCard.addView(aiWidgetGreetTv, agLp);

        aiWidgetSubTv = new TextView(this);
        aiWidgetSubTv.setText("Sesli komut veya dokun");
        aiWidgetSubTv.setTextColor(0xFF94A3B8);
        aiWidgetSubTv.setTextSize(11f);
        aiWidgetSubTv.setSingleLine(true);
        aiCard.addView(aiWidgetSubTv);

        LinearLayout.LayoutParams wc1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        wc1.rightMargin = dp(10);
        widgetsRow.addView(aiCard, wc1);

        LinearLayout mktCard = new LinearLayout(this);
        mktCard.setOrientation(LinearLayout.VERTICAL);
        mktCard.setPadding(dp(14), dp(13), dp(14), dp(13));
        mktCard.setBackground(glassBg(0xCC0E1525, 0x38FFFFFF, 24));
        mktCard.setOnClickListener(v -> startActivity(new Intent(this, AetherWeatherMapActivity.class)));

        TextView mktTag = new TextView(this);
        mktTag.setText("●  PİYASA & KONUM");
        mktTag.setTextColor(0xFF00E676);
        mktTag.setTextSize(10f);
        mktTag.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        mktCard.addView(mktTag);

        mktUsdTv = new TextView(this);
        mktUsdTv.setText("$ USD  ₺—");
        mktUsdTv.setTextColor(0xFF00E676);
        mktUsdTv.setTextSize(14.5f);
        mktUsdTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        LinearLayout.LayoutParams uLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        uLp.topMargin = dp(8);
        mktCard.addView(mktUsdTv, uLp);

        mktEurTv = new TextView(this);
        mktEurTv.setText("€ EUR  ₺—");
        mktEurTv.setTextColor(0xFFFF3B5C);
        mktEurTv.setTextSize(14.5f);
        mktEurTv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        eLp.topMargin = dp(4);
        mktCard.addView(mktEurTv, eLp);

        mktWeatherTv = new TextView(this);
        mktWeatherTv.setText("Güncelleniyor...");
        mktWeatherTv.setTextColor(0xFF94A3B8);
        mktWeatherTv.setTextSize(11f);
        mktWeatherTv.setSingleLine(true);
        mktCard.addView(mktWeatherTv);

        widgetsRow.addView(mktCard, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        homeCol.addView(widgetsRow, wrLp);

        // 3. 12 Cohesive Liquid Glass Native Icons (ALL opening brand-new Aether OS apps!)
        LinearLayout gridBox = new LinearLayout(this);
        gridBox.setOrientation(LinearLayout.VERTICAL);

        gridBox.addView(makeIconRow(
            new IconSpec("Telefon", AetherIconFactory.ICON_PHONE, () -> startActivity(new Intent(this, AetherDialerActivity.class))),
            new IconSpec("Kişiler", AetherIconFactory.ICON_CONTACTS, () -> startActivity(new Intent(this, AetherContactsActivity.class))),
            new IconSpec("Mesajlar", AetherIconFactory.ICON_MESSAGES, () -> startActivity(new Intent(this, AetherMessagesActivity.class))),
            new IconSpec("Aether AI", AetherIconFactory.ICON_AI, () -> startActivity(new Intent(this, AetherAiActivity.class)))
        ));

        gridBox.addView(makeIconRow(
            new IconSpec("Harita & Hava", AetherIconFactory.ICON_WEATHER_MAP, () -> startActivity(new Intent(this, AetherWeatherMapActivity.class))),
            new IconSpec("Saat", AetherIconFactory.ICON_CLOCK, () -> startActivity(new Intent(this, AetherClockActivity.class))),
            new IconSpec("Notlar", AetherIconFactory.ICON_NOTES, () -> startActivity(new Intent(this, AetherNotesActivity.class))),
            new IconSpec("Hesap", AetherIconFactory.ICON_CALC, () -> startActivity(new Intent(this, AetherCalcActivity.class)))
        ));

        gridBox.addView(makeIconRow(
            new IconSpec("Kamera", AetherIconFactory.ICON_CAMERA, () -> openPackageOrAction(
                new String[]{ "com.android.camera", "com.vivo.camera" },
                new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))),
            new IconSpec("Fotoğraflar", AetherIconFactory.ICON_PHOTOS, () -> openPackageOrAction(
                new String[]{ "com.vivo.gallery", "com.google.android.apps.photos" },
                new Intent(Intent.ACTION_VIEW).setType("image/*"))),
            new IconSpec("Ayarlar", AetherIconFactory.ICON_SETTINGS, () -> startActivity(new Intent(this, AetherSettingsActivity.class))),
            new IconSpec("Uygulamalar", AetherIconFactory.ICON_APPS, this::showAppLibrary)
        ));

        homeCol.addView(gridBox, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // 4. Spotlight Universal AI Search Pill
        LinearLayout searchPill = new LinearLayout(this);
        searchPill.setOrientation(LinearLayout.HORIZONTAL);
        searchPill.setGravity(Gravity.CENTER);
        searchPill.setPadding(dp(18), dp(11), dp(18), dp(11));
        searchPill.setBackground(glassBg(0xCC0E1627, 0x4438BDF8, 24));
        searchPill.setOnClickListener(v -> showSpotlight());

        TextView spTxt = new TextView(this);
        spTxt.setText("✦   AI, Kişi, Mesaj veya Uygulama Ara");
        spTxt.setTextColor(0xFFE2E8F0);
        spTxt.setTextSize(12.5f);
        searchPill.addView(spTxt);

        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        spLp.gravity = Gravity.CENTER_HORIZONTAL;
        spLp.bottomMargin = dp(16);
        homeCol.addView(searchPill, spLp);

        // 5. Liquid Glass Bottom Dock
        LinearLayout dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER_VERTICAL);
        dock.setPadding(dp(12), dp(12), dp(12), dp(12));
        dock.setBackground(glassBg(0xCC0D1526, 0x3DFFFFFF, 30));

        dock.addView(makeDockButton(AetherIconFactory.ICON_PHONE, () -> startActivity(new Intent(this, AetherDialerActivity.class))));
        dock.addView(makeDockButton(AetherIconFactory.ICON_MESSAGES, () -> startActivity(new Intent(this, AetherMessagesActivity.class))));
        dock.addView(makeDockButton(AetherIconFactory.ICON_AI, () -> startActivity(new Intent(this, AetherAiActivity.class))));
        dock.addView(makeDockButton(AetherIconFactory.ICON_APPS, this::showAppLibrary));

        homeCol.addView(dock, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        root.addView(homeCol, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        overlayHost = new FrameLayout(this);
        overlayHost.setVisibility(View.GONE);
        root.addView(overlayHost, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        setContentView(root);
        loadInstalledAppsAsync();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateHomeWidgets();
        handler.removeCallbacks(liveWidgetUpdater);
        handler.postDelayed(liveWidgetUpdater, 8000L);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(liveWidgetUpdater);
    }

    @Override
    public void onBackPressed() {
        if (overlayHost != null && overlayHost.getVisibility() == View.VISIBLE) {
            hideOverlays();
        }
    }

    private void updateHomeWidgets() {
        int pct = getBatteryPct();
        String hm = new SimpleDateFormat("HH:mm", new Locale("tr", "TR")).format(new Date());
        capsuleStatusTv.setText("AETHER OS  •  " + hm + "  •  %" + pct);

        int hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greet = (hr < 6) ? "İyi geceler" : (hr < 12) ? "Günaydın" : (hr < 18) ? "İyi günler" : "İyi akşamlar";
        aiWidgetGreetTv.setText(greet + ".\nNasıl yardımcı olayım?");

        AetherDataManager.HudSnapshot snap = AetherDataManager.getCached(this);
        aiWidgetSubTv.setText(snap.locationName != null ? snap.locationName : "Cihaz içi AI aktif");

        Locale tr = new Locale("tr", "TR");
        if (snap.hasDetailedFx && snap.usdPrice > 0) {
            int uCol = snap.usdChgPct >= 0 ? 0xFF00E676 : 0xFFFF3B5C;
            String uArr = snap.usdChgPct >= 0 ? "▲" : "▼";
            mktUsdTv.setTextColor(uCol);
            mktUsdTv.setText(String.format(tr, "$ USD %s ₺%.2f", uArr, snap.usdPrice));

            int eCol = snap.eurChgPct >= 0 ? 0xFF00E676 : 0xFFFF3B5C;
            String eArr = snap.eurChgPct >= 0 ? "▲" : "▼";
            mktEurTv.setTextColor(eCol);
            mktEurTv.setText(String.format(tr, "€ EUR %s ₺%.2f", eArr, snap.eurPrice));
        }
        if (snap.weatherText != null) {
            String shortW = snap.weatherText.split("•")[0].trim();
            if (snap.weatherText.contains("•")) {
                String[] parts = snap.weatherText.split("•");
                if (parts.length > 1) shortW = parts[0].trim() + " • " + parts[1].trim();
            }
            mktWeatherTv.setText(shortW);
        }
    }

    // ==================== UNIFIED LIQUID GLASS APP LIBRARY (MATCHES HOME 100%!) ====================
    private void showAppLibrary() {
        overlayHost.removeAllViews();
        LinearLayout bg = new LinearLayout(this);
        bg.setOrientation(LinearLayout.VERTICAL);
        bg.setBackground(makeAetherWallpaper());
        bg.setPadding(dp(18), dp(46), dp(18), dp(18));

        // Header
        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText("Uygulama Kitaplığı");
        title.setTextColor(Color.WHITE);
        title.setTextSize(21f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        titleCol.addView(title);

        TextView sub = new TextView(this);
        sub.setText(cachedApps.size() + " uygulama • Aether Glass görünümü");
        sub.setTextColor(0xFF38BDF8);
        sub.setTextSize(11.5f);
        titleCol.addView(sub);
        hdr.addView(titleCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView close = new TextView(this);
        close.setText("Ana Ekran ✕");
        close.setTextColor(0xFF7DD3FC);
        close.setTextSize(12.5f);
        close.setTypeface(Typeface.DEFAULT_BOLD);
        close.setPadding(dp(12), dp(7), dp(12), dp(7));
        close.setBackground(glassBg(0x2638BDF8, 0x5538BDF8, 18));
        close.setOnClickListener(v -> hideOverlays());
        hdr.addView(close);
        bg.addView(hdr);

        // Search + View Mode Switcher (Apple Category Cards vs Unified 4-Col Grid)
        EditText search = new EditText(this);
        search.setHint("Uygulama ara...");
        search.setHintTextColor(0xFF7D8BA6);
        search.setTextColor(Color.WHITE);
        search.setTextSize(14f);
        search.setPadding(dp(14), dp(11), dp(14), dp(11));
        search.setBackground(glassBg(0xCC0D1526, 0x4438BDF8, 18));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = dp(12);
        sLp.bottomMargin = dp(10);
        bg.addView(search, sLp);

        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setPadding(dp(4), dp(4), dp(4), dp(4));
        seg.setBackground(glassBg(0xCC0D1526, 0x2AFFFFFF, 16));
        LinearLayout.LayoutParams segLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        segLp.bottomMargin = dp(14);

        TextView tabCat = new TextView(this);
        tabCat.setText("Kategoriler (Cam Kart)");
        tabCat.setTextSize(12.5f);
        tabCat.setTypeface(Typeface.DEFAULT_BOLD);
        tabCat.setGravity(Gravity.CENTER);
        tabCat.setPadding(dp(8), dp(8), dp(8), dp(8));

        TextView tabAll = new TextView(this);
        tabAll.setText("Tümü (A-Z)");
        tabAll.setTextSize(12.5f);
        tabAll.setTypeface(Typeface.DEFAULT_BOLD);
        tabAll.setGravity(Gravity.CENTER);
        tabAll.setPadding(dp(8), dp(8), dp(8), dp(8));

        seg.addView(tabCat, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        seg.addView(tabAll, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        bg.addView(seg, segLp);

        ScrollView sv = new ScrollView(this);
        LinearLayout contentBox = new LinearLayout(this);
        contentBox.setOrientation(LinearLayout.VERTICAL);
        sv.addView(contentBox);
        bg.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        Runnable refreshView = () -> {
            tabCat.setBackground(appLibCategoryMode ? glassBg(0xFF38BDF8, 0xFF38BDF8, 12) : null);
            tabCat.setTextColor(appLibCategoryMode ? 0xFF040711 : 0xFFAAB8D3);
            tabAll.setBackground(!appLibCategoryMode ? glassBg(0xFF38BDF8, 0xFF38BDF8, 12) : null);
            tabAll.setTextColor(!appLibCategoryMode ? 0xFF040711 : 0xFFAAB8D3);

            String q = search.getText().toString();
            if (!q.trim().isEmpty() || !appLibCategoryMode) {
                renderUnifiedAppGrid(contentBox, q);
            } else {
                renderAppleStyleCategoryCards(contentBox);
            }
        };

        tabCat.setOnClickListener(v -> { appLibCategoryMode = true; refreshView.run(); });
        tabAll.setOnClickListener(v -> { appLibCategoryMode = false; refreshView.run(); });

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { refreshView.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        refreshView.run();

        overlayHost.addView(bg, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        overlayHost.setVisibility(View.VISIBLE);
    }

    private void renderAppleStyleCategoryCards(LinearLayout container) {
        container.removeAllViews();
        Map<String, List<AppEntry>> groups = new LinkedHashMap<>();
        groups.put("İletişim & Sosyal", new ArrayList<>());
        groups.put("Medya & Eğlence", new ArrayList<>());
        groups.put("Araçlar, Finans & Sistem", new ArrayList<>());
        groups.put("Diğer Uygulamalar", new ArrayList<>());

        for (AppEntry app : cachedApps) {
            List<AppEntry> bucket = groups.get(app.category);
            if (bucket == null) bucket = groups.get("Diğer Uygulamalar");
            bucket.add(app);
        }

        for (Map.Entry<String, List<AppEntry>> entry : groups.entrySet()) {
            List<AppEntry> apps = entry.getValue();
            if (apps.isEmpty()) continue;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(14), dp(14), dp(14), dp(10));
            card.setBackground(glassBg(0xB80E1628, 0x33FFFFFF, 24));

            LinearLayout cHdr = new LinearLayout(this);
            cHdr.setOrientation(LinearLayout.HORIZONTAL);
            cHdr.setGravity(Gravity.CENTER_VERTICAL);
            TextView cTitle = new TextView(this);
            cTitle.setText(entry.getKey());
            cTitle.setTextColor(Color.WHITE);
            cTitle.setTextSize(14f);
            cTitle.setTypeface(Typeface.DEFAULT_BOLD);
            cHdr.addView(cTitle, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView cCnt = new TextView(this);
            cCnt.setText(apps.size() + " uygulama");
            cCnt.setTextColor(0xFF7DD3FC);
            cCnt.setTextSize(11f);
            cCnt.setTypeface(Typeface.MONOSPACE);
            cHdr.addView(cCnt);

            LinearLayout.LayoutParams chLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            chLp.bottomMargin = dp(12);
            card.addView(cHdr, chLp);

            appendAppRows(card, apps);

            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cardLp.bottomMargin = dp(14);
            container.addView(card, cardLp);
        }
    }

    private void renderUnifiedAppGrid(LinearLayout container, String filter) {
        container.removeAllViews();
        String needle = filter == null ? "" : filter.trim().toLowerCase(new Locale("tr", "TR"));
        List<AppEntry> filtered = new ArrayList<>();
        for (AppEntry a : cachedApps) {
            if (needle.isEmpty() || a.label.toLowerCase(new Locale("tr", "TR")).contains(needle)) {
                filtered.add(a);
            }
        }
        LinearLayout glassWrap = new LinearLayout(this);
        glassWrap.setOrientation(LinearLayout.VERTICAL);
        glassWrap.setPadding(dp(12), dp(14), dp(12), dp(8));
        glassWrap.setBackground(glassBg(0xB80E1628, 0x33FFFFFF, 24));
        appendAppRows(glassWrap, filtered);
        container.addView(glassWrap);
    }

    private void appendAppRows(LinearLayout target, List<AppEntry> apps) {
        int cols = 4;
        for (int i = 0; i < apps.size(); i += cols) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = dp(14);
            for (int c = 0; c < cols; c++) {
                LinearLayout cell = new LinearLayout(this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                if (i + c < apps.size()) {
                    AppEntry app = apps.get(i + c);
                    // Unified Aether Liquid Glass Squircle wrapper for EVERY app!
                    View unifiedIcon = AetherIconFactory.createUnifiedThirdPartyIcon(this, app.icon, app.accent);
                    cell.addView(unifiedIcon, new LinearLayout.LayoutParams(dp(54), dp(54)));

                    TextView tv = new TextView(this);
                    tv.setText(app.label);
                    tv.setTextColor(0xFFE8EEFF);
                    tv.setTextSize(11f);
                    tv.setSingleLine(true);
                    tv.setGravity(Gravity.CENTER);
                    tv.setPadding(dp(3), dp(6), dp(3), 0);
                    cell.addView(tv);

                    cell.setOnClickListener(v -> {
                        hideOverlays();
                        try {
                            Intent launch = getPackageManager().getLaunchIntentForPackage(app.pkg);
                            if (launch != null) startActivity(launch);
                        } catch (Exception ignored) {}
                    });
                }
                row.addView(cell, cLp);
            }
            target.addView(row, rLp);
        }
    }

    // ==================== CONTROL CENTER OVERLAY ====================
    private void showControlCenter() {
        overlayHost.removeAllViews();
        LinearLayout bg = new LinearLayout(this);
        bg.setOrientation(LinearLayout.VERTICAL);
        bg.setBackgroundColor(0xEE040711);
        bg.setPadding(dp(20), dp(54), dp(20), dp(28));

        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("Aether Kontrol Merkezi");
        title.setTextColor(Color.WHITE);
        title.setTextSize(19f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        hdr.addView(title);

        TextView close = new TextView(this);
        close.setText("Kapat ✕");
        close.setTextColor(0xFF38BDF8);
        close.setTextSize(14f);
        close.setTypeface(Typeface.DEFAULT_BOLD);
        close.setPadding(dp(12), dp(6), dp(12), dp(6));
        close.setOnClickListener(v -> hideOverlays());
        hdr.addView(close);
        bg.addView(hdr);

        LinearLayout r1 = makeCcRow();
        r1.addView(makeCcTile("Wi-Fi", "Kayıtlı ağlar", 0xFF0EA5E9, () -> {
            hideOverlays();
            startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));
        }), makeHalfLp(true));
        r1.addView(makeCcTile("Bluetooth", "Cihaz bağlantısı", 0xFF6366F1, () -> {
            hideOverlays();
            startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
        }), makeHalfLp(false));
        bg.addView(r1);

        LinearLayout r2 = makeCcRow();
        LinearLayout torchTile = makeCcTile("El Feneri", AetherAiEngine.isTorchOn() ? "Açık ●" : "Kapalı", 0xFFF59E0B, () -> {
            boolean on = AetherAiEngine.toggleTorch(this, null);
            if (ccTorchBtn != null) ccTorchBtn.setText(on ? "Açık ●" : "Kapalı");
        });
        ccTorchBtn = (TextView) torchTile.getChildAt(1);
        r2.addView(torchTile, makeHalfLp(true));
        r2.addView(makeCcTile("Kilit HUD", "Canlı Önizle", 0xFF00E676, () -> {
            hideOverlays();
            Intent i = new Intent(this, AetherLockHudActivity.class);
            i.putExtra(AetherLockHudActivity.EXTRA_IS_PREVIEW, true);
            startActivity(i);
        }), makeHalfLp(false));
        bg.addView(r2);

        LinearLayout r3 = makeCcRow();
        r3.addView(makeCcTile("✦ Aether AI", "Sesli & Yazılı Beyin", 0xFF38BDF8, () -> {
            hideOverlays();
            startActivity(new Intent(this, AetherAiActivity.class));
        }), makeHalfLp(true));
        r3.addView(makeCcTile("⚙ Ayarlar", "Sistem & Gizlilik", 0xFF64748B, () -> {
            hideOverlays();
            startActivity(new Intent(this, AetherSettingsActivity.class));
        }), makeHalfLp(false));
        bg.addView(r3);

        LinearLayout r4 = makeCcRow();
        r4.addView(makeCcTile("Ekran & Parlaklık", "Sistem ekran ayarı", 0xFF818CF8, () -> {
            hideOverlays();
            startActivity(new Intent(Settings.ACTION_DISPLAY_SETTINGS));
        }), makeHalfLp(true));
        r4.addView(makeCcTile("Ses & Titreşim", "Sistem ses ayarı", 0xFFEC4899, () -> {
            hideOverlays();
            startActivity(new Intent(Settings.ACTION_SOUND_SETTINGS));
        }), makeHalfLp(false));
        bg.addView(r4);

        overlayHost.addView(bg, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        overlayHost.setVisibility(View.VISIBLE);
    }

    // ==================== SPOTLIGHT UNIVERSAL SEARCH ====================
    private void showSpotlight() {
        overlayHost.removeAllViews();
        LinearLayout bg = new LinearLayout(this);
        bg.setOrientation(LinearLayout.VERTICAL);
        bg.setBackground(makeAetherWallpaper());
        bg.setPadding(dp(18), dp(50), dp(18), dp(20));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        EditText input = new EditText(this);
        input.setHint("AI'ya sor, kişi veya uygulama ara...");
        input.setHintTextColor(0xFF7D8BA6);
        input.setTextColor(Color.WHITE);
        input.setTextSize(14.5f);
        input.setPadding(dp(14), dp(12), dp(14), dp(12));
        input.setBackground(glassBg(0xCC0D1526, 0x6638BDF8, 18));
        top.addView(input, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView close = new TextView(this);
        close.setText("İptal");
        close.setTextColor(0xFF38BDF8);
        close.setTextSize(14f);
        close.setTypeface(Typeface.DEFAULT_BOLD);
        close.setPadding(dp(12), dp(8), dp(4), dp(8));
        close.setOnClickListener(v -> hideOverlays());
        top.addView(close);
        bg.addView(top);

        ScrollView sv = new ScrollView(this);
        LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        results.setPadding(0, dp(14), 0, dp(14));
        sv.addView(results);
        bg.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                populateSpotlight(results, s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        populateSpotlight(results, "");

        overlayHost.addView(bg, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        overlayHost.setVisibility(View.VISIBLE);
        input.requestFocus();
    }

    private void populateSpotlight(LinearLayout box, String q) {
        box.removeAllViews();
        String trimmed = q == null ? "" : q.trim();
        String low = trimmed.toLowerCase(new Locale("tr", "TR"));

        LinearLayout aiCard = new LinearLayout(this);
        aiCard.setOrientation(LinearLayout.VERTICAL);
        aiCard.setPadding(dp(14), dp(12), dp(14), dp(12));
        aiCard.setBackground(glassBg(0x3338BDF8, 0x7738BDF8, 18));
        TextView t1 = new TextView(this);
        t1.setText(trimmed.isEmpty() ? "✦  Aether AI Beynini Aç" : "✦  Aether AI'ya Sor: “" + trimmed + "”");
        t1.setTextColor(Color.WHITE);
        t1.setTextSize(14f);
        t1.setTypeface(Typeface.DEFAULT_BOLD);
        aiCard.addView(t1);
        aiCard.setOnClickListener(v -> {
            hideOverlays();
            Intent i = new Intent(this, AetherAiActivity.class);
            if (!trimmed.isEmpty()) i.putExtra("prompt", trimmed);
            startActivity(i);
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        box.addView(aiCard, lp);

        if (low.length() >= 2) {
            Cursor c = null;
            int foundContacts = 0;
            try {
                c = getContentResolver().query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{ ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER },
                    null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
                );
                if (c != null) {
                    while (c.moveToNext() && foundContacts < 4) {
                        String name = c.getString(0);
                        String num = c.getString(1);
                        if (name != null && num != null &&
                            (name.toLowerCase(new Locale("tr", "TR")).contains(low) || num.contains(low))) {
                            addSpotlightRow(box, "👤  " + name, num + "  •  Ara", 0xFF00E676, () -> {
                                hideOverlays();
                                dialOrCall(num);
                            });
                            foundContacts++;
                        }
                    }
                }
            } catch (Exception ignored) {
            } finally {
                if (c != null) c.close();
            }

            int foundApps = 0;
            for (AppEntry app : cachedApps) {
                if (foundApps >= 6) break;
                if (app.label.toLowerCase(new Locale("tr", "TR")).contains(low)) {
                    addSpotlightRow(box, "◈  " + app.label, app.category, 0xFF38BDF8, () -> {
                        hideOverlays();
                        try {
                            Intent launch = getPackageManager().getLaunchIntentForPackage(app.pkg);
                            if (launch != null) startActivity(launch);
                        } catch (Exception ignored) {}
                    });
                    foundApps++;
                }
            }
        }
    }

    private void addSpotlightRow(LinearLayout box, String title, String sub, int accent, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(14), dp(11), dp(14), dp(11));
        row.setBackground(glassBg(0xCC0D1526, 0x2AFFFFFF, 16));
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(Color.WHITE);
        t.setTextSize(14f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(t);

        TextView s = new TextView(this);
        s.setText(sub);
        s.setTextColor(accent);
        s.setTextSize(11.5f);
        row.addView(s);

        row.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        box.addView(row, lp);
    }

    private void hideOverlays() {
        overlayHost.removeAllViews();
        overlayHost.setVisibility(View.GONE);
    }

    // ==================== HELPERS ====================
    private GradientDrawable makeAetherWallpaper() {
        return new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{ 0xFF071326, 0xFF060A15, 0xFF0D0A1F, 0xFF050811 }
        );
    }

    private static class IconSpec {
        String label;
        int iconType;
        Runnable onClick;
        IconSpec(String l, int t, Runnable r) { label = l; iconType = t; onClick = r; }
    }

    private LinearLayout makeIconRow(IconSpec... specs) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rLp.bottomMargin = dp(18);
        row.setLayoutParams(rLp);

        for (IconSpec sp : specs) {
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            View icon = AetherIconFactory.createIconView(this, sp.iconType);
            cell.addView(icon, new LinearLayout.LayoutParams(dp(58), dp(58)));

            TextView tv = new TextView(this);
            tv.setText(sp.label);
            tv.setTextColor(0xFFE8EEFF);
            tv.setTextSize(11f);
            tv.setGravity(Gravity.CENTER);
            tv.setSingleLine(true);
            LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            tLp.topMargin = dp(6);
            cell.addView(tv, tLp);

            cell.setOnClickListener(v -> sp.onClick.run());
            row.addView(cell, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        return row;
    }

    private View makeDockButton(int iconType, Runnable onClick) {
        FrameLayout wrap = new FrameLayout(this);
        View icon = AetherIconFactory.createIconView(this, iconType);
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(dp(56), dp(56));
        flp.gravity = Gravity.CENTER;
        wrap.addView(icon, flp);
        wrap.setOnClickListener(v -> onClick.run());
        wrap.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return wrap;
    }

    private LinearLayout makeCcRow() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        r.setLayoutParams(lp);
        return r;
    }

    private LinearLayout makeCcTile(String title, String sub, int accent, Runnable action) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setPadding(dp(16), dp(16), dp(16), dp(16));
        int bgCol = Color.argb(42, Color.red(accent), Color.green(accent), Color.blue(accent));
        int stCol = Color.argb(120, Color.red(accent), Color.green(accent), Color.blue(accent));
        tile.setBackground(glassBg(bgCol, stCol, 20));

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(Color.WHITE);
        t.setTextSize(15f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        tile.addView(t);

        TextView s = new TextView(this);
        s.setText(sub);
        s.setTextColor(accent);
        s.setTextSize(12f);
        s.setPadding(0, dp(4), 0, 0);
        tile.addView(s);

        tile.setOnClickListener(v -> action.run());
        return tile;
    }

    private LinearLayout.LayoutParams makeHalfLp(boolean left) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (left) lp.rightMargin = dp(10);
        return lp;
    }

    private void openPackageOrAction(String[] pkgs, Intent fallback) {
        PackageManager pm = getPackageManager();
        for (String pkg : pkgs) {
            try {
                Intent i = pm.getLaunchIntentForPackage(pkg);
                if (i != null) { startActivity(i); return; }
            } catch (Exception ignored) {}
        }
        try { startActivity(fallback); }
        catch (Exception e) { Toast.makeText(this, "Uygulama bulunamadı", Toast.LENGTH_SHORT).show(); }
    }

    private void dialOrCall(String num) {
        try {
            startActivity(new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(num))));
        } catch (SecurityException se) {
            startActivity(new Intent(this, AetherDialerActivity.class).putExtra("prefill", num));
        }
    }

    private String classifyCategory(String pkg, String label) {
        String p = (pkg + " " + label).toLowerCase(Locale.ROOT);
        if (p.contains("whatsapp") || p.contains("instagram") || p.contains("facebook") || p.contains("telegram")
            || p.contains("twitter") || p.contains("tiktok") || p.contains("mail") || p.contains("gm")
            || p.contains("messag") || p.contains("dialer") || p.contains("contact") || p.contains("bip")) {
            return "İletişim & Sosyal";
        }
        if (p.contains("youtube") || p.contains("spotify") || p.contains("music") || p.contains("video")
            || p.contains("camera") || p.contains("gallery") || p.contains("photos") || p.contains("netflix")) {
            return "Medya & Eğlence";
        }
        if (p.contains("bank") || p.contains("ziraat") || p.contains("garanti") || p.contains("akbank")
            || p.contains("isbank") || p.contains("yapikredi") || p.contains("vakif") || p.contains("finans")
            || p.contains("papara") || p.contains("settings") || p.contains("chrome") || p.contains("maps")
            || p.contains("clock") || p.contains("calc") || p.contains("files") || p.contains("drive")
            || p.contains("edevlet") || p.contains("e-devlet")) {
            return "Araçlar, Finans & Sistem";
        }
        return "Diğer Uygulamalar";
    }

    private int accentForCategory(String cat) {
        if ("İletişim & Sosyal".equals(cat)) return 0xFF00E676;
        if ("Medya & Eğlence".equals(cat)) return 0xFFF472B6;
        if ("Araçlar, Finans & Sistem".equals(cat)) return 0xFF38BDF8;
        return 0xFF818CF8;
    }

    private void loadInstalledAppsAsync() {
        new Thread(() -> {
            try {
                PackageManager pm = getPackageManager();
                Intent main = new Intent(Intent.ACTION_MAIN, null);
                main.addCategory(Intent.CATEGORY_LAUNCHER);
                List<ResolveInfo> list = pm.queryIntentActivities(main, 0);
                List<AppEntry> entries = new ArrayList<>();
                for (ResolveInfo ri : list) {
                    if (getPackageName().equals(ri.activityInfo.packageName)) continue;
                    AppEntry e = new AppEntry();
                    e.label = ri.loadLabel(pm).toString();
                    e.pkg = ri.activityInfo.packageName;
                    e.icon = ri.loadIcon(pm);
                    e.category = classifyCategory(e.pkg, e.label);
                    e.accent = accentForCategory(e.category);
                    entries.add(e);
                }
                Collections.sort(entries, (a, b) -> a.label.compareToIgnoreCase(b.label));
                runOnUiThread(() -> {
                    cachedApps.clear();
                    cachedApps.addAll(entries);
                });
            } catch (Exception ignored) {}
        }).start();
    }

    private int getBatteryPct() {
        try {
            Intent bi = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (bi != null) {
                int lvl = bi.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
                int sc = bi.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                return Math.round((lvl * 100f) / Math.max(1, sc));
            }
        } catch (Exception ignored) {}
        return 0;
    }

    private GradientDrawable glassBg(int fill, int stroke, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        g.setStroke(dp(1), stroke);
        return g;
    }

    private GradientDrawable circleBg(int fill) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(fill);
        return g;
    }

    private int dp(int v) { return Math.round(v * d); }
}
