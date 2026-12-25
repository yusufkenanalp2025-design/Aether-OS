package com.yusuf.aetheros;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AetherHudLayout extends LinearLayout {

    private final float d;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final TextView sysLeft;
    private final TextView sysHeaderRight;
    private final TextView locVal;
    private final TextView weatherVal;
    private final TextView clockVal;
    private final TextView dateVal;
    private final TextView fxTagLabel;
    private final LinearLayout fxTilesRow;
    private final LinearLayout usdCard, eurCard, gbpCard;
    private final TextView usdSymTv, usdPriceTv, usdPctTv;
    private final TextView eurSymTv, eurPriceTv, eurPctTv;
    private final TextView gbpSymTv, gbpPriceTv, gbpPctTv;
    private final AetherMiniMapView mapCard;
    private final View mapContainer;
    private final TextView bottomHint;

    private final SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm:ss", new Locale("tr", "TR"));
    private final SimpleDateFormat dateFmt = new SimpleDateFormat("d MMMM yyyy, EEEE", new Locale("tr", "TR"));

    private String targetLoc = "";
    private String targetWeather = "";
    private String targetClock = "";
    private String targetDate = "";
    private String targetFx = "";

    private int stepIndex = 0;
    private int charIndex = 0;
    private boolean cursorOn = true;
    private boolean clockLive = false;
    private boolean showMiniMap = true;
    private long charDelayMs = 23L;
    private boolean running = false;
    private int burnInStep = 0;

    private final Runnable clockTicker = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            if (clockLive) {
                Date now = new Date();
                clockVal.setText(timeFmt.format(now));
                dateVal.setText(dateFmt.format(now));
            }
            handler.postDelayed(this, 1000L);
        }
    };

    private final Runnable burnInShifter = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            burnInStep = (burnInStep + 1) % 8;
            float dx = (float) Math.cos(burnInStep * Math.PI / 4.0) * (3.5f * d);
            float dy = (float) Math.sin(burnInStep * Math.PI / 4.0) * (3.5f * d);
            animate().translationX(dx).translationY(dy).setDuration(900L).start();
            sysHeaderRight.setText(getBatteryTag(getContext()));
            handler.postDelayed(this, 60000L);
        }
    };

    private final Runnable cursorBlink = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            cursorOn = !cursorOn;
            handler.postDelayed(this, 320L);
        }
    };

    private final Runnable typeStep = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            String cur = cursorOn ? " ▌" : "  ";
            switch (stepIndex) {
                case 0:
                    if (charIndex <= targetLoc.length()) {
                        locVal.setText(targetLoc.substring(0, charIndex) + (charIndex < targetLoc.length() ? cur : ""));
                        charIndex++;
                        handler.postDelayed(this, charDelayMs);
                    } else {
                        locVal.setText(targetLoc);
                        stepIndex = 1;
                        charIndex = 0;
                        handler.postDelayed(this, 120L);
                    }
                    break;
                case 1:
                    if (charIndex <= targetWeather.length()) {
                        weatherVal.setText(targetWeather.substring(0, charIndex) + (charIndex < targetWeather.length() ? cur : ""));
                        charIndex++;
                        handler.postDelayed(this, Math.max(12L, charDelayMs - 5L));
                    } else {
                        weatherVal.setText(targetWeather);
                        stepIndex = 2;
                        charIndex = 0;
                        handler.postDelayed(this, 120L);
                    }
                    break;
                case 2:
                    if (charIndex <= targetClock.length()) {
                        clockVal.setText(targetClock.substring(0, charIndex) + (charIndex < targetClock.length() ? cur : ""));
                        charIndex++;
                        handler.postDelayed(this, charDelayMs + 12L);
                    } else {
                        clockVal.setText(targetClock);
                        clockLive = true;
                        stepIndex = 3;
                        charIndex = 0;
                        handler.postDelayed(this, 85L);
                    }
                    break;
                case 3:
                    if (charIndex <= targetDate.length()) {
                        dateVal.setText(targetDate.substring(0, charIndex) + (charIndex < targetDate.length() ? cur : ""));
                        charIndex++;
                        handler.postDelayed(this, Math.max(12L, charDelayMs - 6L));
                    } else {
                        dateVal.setText(targetDate);
                        stepIndex = 4;
                        charIndex = 0;
                        handler.postDelayed(this, 120L);
                    }
                    break;
                case 4:
                    if (charIndex == 0) {
                        fxTilesRow.setVisibility(VISIBLE);
                        animateFxTileReveal(usdCard, 0L);
                        charIndex = 1;
                        handler.postDelayed(this, 130L);
                    } else if (charIndex == 1) {
                        animateFxTileReveal(eurCard, 0L);
                        charIndex = 2;
                        handler.postDelayed(this, 130L);
                    } else if (charIndex == 2) {
                        animateFxTileReveal(gbpCard, 0L);
                        stepIndex = 5;
                        charIndex = 0;
                        handler.postDelayed(this, 160L);
                    }
                    break;
                case 5:
                    if (showMiniMap) revealMiniMap();
                    stepIndex = 6;
                    break;
            }
        }
    };

    public AetherHudLayout(Context context) {
        super(context);
        this.d = context.getResources().getDisplayMetrics().density;

        setOrientation(VERTICAL);
        setPadding(dp(22), dp(52), dp(22), dp(26));
        setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout topBar = new LinearLayout(context);
        topBar.setOrientation(HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        sysLeft = new TextView(context);
        sysLeft.setText("●  AETHER OS 1.0  //  CANLI SENKRON");
        sysLeft.setTextColor(0xFF38BDF8);
        sysLeft.setTextSize(10.5f);
        sysLeft.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        sysLeft.setLetterSpacing(0.12f);
        sysLeft.setLayoutParams(new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        topBar.addView(sysLeft);

        sysHeaderRight = new TextView(context);
        sysHeaderRight.setText(getBatteryTag(context));
        sysHeaderRight.setTextColor(0xFF8C9BB8);
        sysHeaderRight.setTextSize(10.5f);
        sysHeaderRight.setTypeface(Typeface.MONOSPACE);
        sysHeaderRight.setLetterSpacing(0.1f);
        topBar.addView(sysHeaderRight);

        addView(topBar);
        addHairlineDivider(context, 10, 18);

        addView(makeTagRow(context, "01", "KONUM", 0xFF38BDF8));
        locVal = makeMonoValue(context, 19f, Color.WHITE, Typeface.BOLD);
        addView(locVal, marginBottom(14));

        addView(makeTagRow(context, "02", "HAVA DURUMU", 0xFF818CF8));
        weatherVal = makeMonoValue(context, 13.5f, 0xFFD9E4FF, Typeface.NORMAL);
        addView(weatherVal, marginBottom(18));

        addView(makeTagRow(context, "03", "SAAT", 0xFF00E676));
        clockVal = new TextView(context);
        clockVal.setTextColor(Color.WHITE);
        clockVal.setTextSize(46f);
        clockVal.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
        clockVal.setLetterSpacing(0.06f);
        clockVal.setShadowLayer(18f, 0f, 0f, 0x6638BDF8);
        addView(clockVal);

        dateVal = makeMonoValue(context, 12.5f, 0xFF93A5C6, Typeface.NORMAL);
        addView(dateVal, marginBottom(18));

        LinearLayout fxTagRow = new LinearLayout(context);
        fxTagRow.setOrientation(HORIZONTAL);
        fxTagRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView fxNum = new TextView(context);
        fxNum.setText("04");
        fxNum.setTextColor(0xFFFFCA28);
        fxNum.setTextSize(10f);
        fxNum.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        fxNum.setPadding(dp(6), dp(2), dp(6), dp(2));
        GradientDrawable fnBg = new GradientDrawable();
        fnBg.setColor(0x26FFCA28);
        fnBg.setCornerRadius(dp(5));
        fnBg.setStroke(dp(1), 0x78FFCA28);
        fxNum.setBackground(fnBg);
        fxTagRow.addView(fxNum);

        fxTagLabel = new TextView(context);
        fxTagLabel.setText("  //  DÖVİZ KURU  •  CANLI");
        fxTagLabel.setTextColor(0xFF7D8BA6);
        fxTagLabel.setTextSize(10.5f);
        fxTagLabel.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        fxTagLabel.setLetterSpacing(0.14f);
        fxTagRow.addView(fxTagLabel);
        LayoutParams ftrLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        ftrLp.bottomMargin = dp(6);
        addView(fxTagRow, ftrLp);

        fxTilesRow = new LinearLayout(context);
        fxTilesRow.setOrientation(HORIZONTAL);

        TextView[] usdViews = new TextView[3];
        usdCard = makeFxTile(context, "$ USD", usdViews);
        usdSymTv = usdViews[0]; usdPriceTv = usdViews[1]; usdPctTv = usdViews[2];

        TextView[] eurViews = new TextView[3];
        eurCard = makeFxTile(context, "€ EUR", eurViews);
        eurSymTv = eurViews[0]; eurPriceTv = eurViews[1]; eurPctTv = eurViews[2];

        TextView[] gbpViews = new TextView[3];
        gbpCard = makeFxTile(context, "£ GBP", gbpViews);
        gbpSymTv = gbpViews[0]; gbpPriceTv = gbpViews[1]; gbpPctTv = gbpViews[2];

        LayoutParams t1 = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        t1.rightMargin = dp(6);
        LayoutParams t2 = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        t2.rightMargin = dp(6);
        LayoutParams t3 = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);

        fxTilesRow.addView(usdCard, t1);
        fxTilesRow.addView(eurCard, t2);
        fxTilesRow.addView(gbpCard, t3);
        addView(fxTilesRow, marginBottom(16));

        LinearLayout mapWrap = new LinearLayout(context);
        mapWrap.setOrientation(VERTICAL);
        mapWrap.addView(makeTagRow(context, "05", "SON KONUM HARİTASI", 0xFFF472B6));

        mapCard = new AetherMiniMapView(context);
        LayoutParams mapLp = new LayoutParams(LayoutParams.MATCH_PARENT, dp(216));
        mapLp.topMargin = dp(6);
        mapWrap.addView(mapCard, mapLp);

        mapContainer = mapWrap;
        mapContainer.setVisibility(INVISIBLE);
        mapContainer.setAlpha(0f);
        mapContainer.setScaleX(0.90f);
        mapContainer.setScaleY(0.90f);
        addView(mapContainer);

        bottomHint = new TextView(context);
        bottomHint.setText("▲  kilidi açmak için yukarı kaydırın veya çift dokunun");
        bottomHint.setTextColor(0x6693A5C6);
        bottomHint.setTextSize(10.5f);
        bottomHint.setTypeface(Typeface.MONOSPACE);
        bottomHint.setGravity(Gravity.CENTER);
        LayoutParams hLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        hLp.topMargin = dp(18);
        addView(bottomHint, hLp);
    }

    public void setPreviewMode(boolean preview) {
        bottomHint.setText(preview
            ? "önizlemeyi kapatmak için dokunun veya yukarı kaydırın"
            : "▲  kilidi açmak için yukarı kaydırın veya çift dokunun");
    }

    public void startHudSequence(Context context) {
        stopHudSequence();
        running = true;

        AetherStore store = new AetherStore(context);
        showMiniMap = store.isHudMapEnabled();
        String spd = store.getHudTypeSpeed();
        if (AetherStore.TYPE_FAST.equals(spd)) charDelayMs = 15L;
        else if (AetherStore.TYPE_CINEMATIC.equals(spd)) charDelayMs = 36L;
        else charDelayMs = 23L;

        sysHeaderRight.setText(getBatteryTag(context));

        AetherDataManager.HudSnapshot snap = AetherDataManager.getCached(context);
        applySnapshotTargets(snap);
        sysLeft.setText("●  AETHER OS 1.0  //  CANLI  " + snap.syncTimeLabel);
        fxTagLabel.setText("  //  DÖVİZ KURU  •  CANLI " + snap.fxTimeLabel);
        Bitmap mapBm = AetherDataManager.loadCachedMap(context);
        mapCard.setMapData(mapBm, snap.pinRelX, snap.pinRelY, snap.lat, snap.lon, snap.hasCoords);

        locVal.setText("");
        weatherVal.setText("");
        clockVal.setText("");
        dateVal.setText("");
        bindFxTiles(snap, false);
        usdCard.setAlpha(0f); usdCard.setScaleX(0.92f); usdCard.setScaleY(0.92f);
        eurCard.setAlpha(0f); eurCard.setScaleX(0.92f); eurCard.setScaleY(0.92f);
        gbpCard.setAlpha(0f); gbpCard.setScaleX(0.92f); gbpCard.setScaleY(0.92f);
        fxTilesRow.setVisibility(INVISIBLE);
        clockLive = false;
        stepIndex = 0;
        charIndex = 0;

        setTranslationX(0f);
        setTranslationY(0f);

        mapContainer.setVisibility(showMiniMap ? INVISIBLE : GONE);
        mapContainer.setAlpha(0f);
        mapContainer.setScaleX(0.90f);
        mapContainer.setScaleY(0.90f);

        handler.post(cursorBlink);
        handler.post(clockTicker);
        handler.postDelayed(typeStep, 80L);
        handler.postDelayed(burnInShifter, 60000L);
    }

    public void onLiveDataSynchronized(Context context) {
        if (!running) return;
        AetherDataManager.HudSnapshot fresh = AetherDataManager.getCached(context);
        String newLoc = fresh.locationName != null ? fresh.locationName.toUpperCase(new Locale("tr", "TR")) : targetLoc;
        String newWeather = fresh.weatherText != null ? fresh.weatherText : targetWeather;
        String newFx = fresh.currencyText != null ? fresh.currencyText : targetFx;

        boolean locChanged = !newLoc.equals(targetLoc);
        boolean weatherChanged = !newWeather.equals(targetWeather);
        boolean fxChanged = !newFx.equals(targetFx);

        targetLoc = newLoc;
        targetWeather = newWeather;
        targetFx = newFx;

        sysLeft.setText("●  AETHER OS 1.0  //  CANLI  " + fresh.syncTimeLabel);
        fxTagLabel.setText("  //  DÖVİZ KURU  •  CANLI " + fresh.fxTimeLabel);
        sysHeaderRight.setText(getBatteryTag(context));

        if (stepIndex >= 6) {
            if (locChanged) typeSingleField(locVal, targetLoc, 22L);
            if (weatherChanged) typeSingleField(weatherVal, targetWeather, 16L);
            bindFxTiles(fresh, fxChanged);
        } else {
            bindFxTiles(fresh, false);
        }

        Bitmap freshMap = AetherDataManager.loadCachedMap(context);
        mapCard.setMapData(freshMap, fresh.pinRelX, fresh.pinRelY, fresh.lat, fresh.lon, fresh.hasCoords);
    }

    private void typeSingleField(TextView view, String fullText, long delayMs) {
        final int[] idx = { 0 };
        Runnable r = new Runnable() {
            @Override
            public void run() {
                if (!running) return;
                if (idx[0] <= fullText.length()) {
                    view.setText(fullText.substring(0, idx[0]) + (idx[0] < fullText.length() ? " ▌" : ""));
                    idx[0]++;
                    handler.postDelayed(this, delayMs);
                } else {
                    view.setText(fullText);
                }
            }
        };
        handler.post(r);
    }

    private void applySnapshotTargets(AetherDataManager.HudSnapshot snap) {
        Date now = new Date();
        targetLoc = snap.locationName != null ? snap.locationName.toUpperCase(new Locale("tr", "TR")) : "KONUM ALINIYOR...";
        targetWeather = snap.weatherText != null ? snap.weatherText : "Hava durumu güncelleniyor...";
        targetClock = timeFmt.format(now);
        targetDate = dateFmt.format(now);
        targetFx = snap.currencyText != null ? snap.currencyText : "USD —  •  EUR —  •  GBP —";
    }

    private void revealMiniMap() {
        mapContainer.setVisibility(VISIBLE);
        mapContainer.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(420L)
            .setInterpolator(new OvershootInterpolator(0.9f))
            .start();
        mapCard.startRadar();
    }

    private LinearLayout makeFxTile(Context ctx, String symLabel, TextView[] out) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(VERTICAL);
        card.setPadding(dp(10), dp(8), dp(10), dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xB30E1420);
        bg.setCornerRadius(dp(12));
        bg.setStroke(dp(1), 0x448C9BB8);
        card.setBackground(bg);

        TextView sym = new TextView(ctx);
        sym.setText(symLabel);
        sym.setTextColor(0xFFAAB8D3);
        sym.setTextSize(10.5f);
        sym.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        sym.setLetterSpacing(0.08f);
        card.addView(sym);

        TextView price = new TextView(ctx);
        price.setText("₺—");
        price.setTextColor(Color.WHITE);
        price.setTextSize(15.5f);
        price.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        LayoutParams pLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        pLp.topMargin = dp(2);
        card.addView(price, pLp);

        TextView pct = new TextView(ctx);
        pct.setText("• 0,00%");
        pct.setTextColor(0xFFFFD54F);
        pct.setTextSize(10f);
        pct.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        LayoutParams cLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        cLp.topMargin = dp(1);
        card.addView(pct, cLp);

        out[0] = sym;
        out[1] = price;
        out[2] = pct;
        return card;
    }

    private void animateFxTileReveal(View card, long delayMs) {
        card.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setStartDelay(delayMs)
            .setDuration(260L)
            .setInterpolator(new OvershootInterpolator(0.8f))
            .start();
    }

    private void bindFxTiles(AetherDataManager.HudSnapshot snap, boolean pulseOnTick) {
        if (!snap.hasDetailedFx) return;
        updateOneFxTile(usdCard, usdSymTv, usdPriceTv, usdPctTv, "$ USD", snap.usdPrice, snap.usdChgPct, pulseOnTick);
        updateOneFxTile(eurCard, eurSymTv, eurPriceTv, eurPctTv, "€ EUR", snap.eurPrice, snap.eurChgPct, pulseOnTick);
        updateOneFxTile(gbpCard, gbpSymTv, gbpPriceTv, gbpPctTv, "£ GBP", snap.gbpPrice, snap.gbpChgPct, pulseOnTick);
    }

    private void updateOneFxTile(LinearLayout card, TextView symTv, TextView priceTv, TextView pctTv,
                                 String symbolName, double price, double chgPct, boolean pulse) {
        if (price <= 0) return;
        Locale tr = new Locale("tr", "TR");
        String newPriceStr = String.format(tr, "₺%.2f", price);
        boolean changed = !newPriceStr.equals(priceTv.getText().toString());

        int accentColor, cardBgColor, strokeColor;
        String arrow;
        if (chgPct > 0.0001) {
            accentColor = 0xFF00E676;
            cardBgColor = 0xB8081F15;
            strokeColor = 0x8800E676;
            arrow = "▲";
        } else if (chgPct < -0.0001) {
            accentColor = 0xFFFF3B5C;
            cardBgColor = 0xB8240B13;
            strokeColor = 0x88FF3B5C;
            arrow = "▼";
        } else {
            accentColor = 0xFFFFD54F;
            cardBgColor = 0xB317150C;
            strokeColor = 0x66FFD54F;
            arrow = "•";
        }

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(cardBgColor);
        bg.setCornerRadius(dp(12));
        bg.setStroke(dp(1), strokeColor);
        card.setBackground(bg);

        symTv.setText(symbolName + " " + arrow);
        symTv.setTextColor(accentColor);

        priceTv.setText(newPriceStr);
        priceTv.setTextColor(accentColor);

        String sign = chgPct > 0 ? "+" : "";
        pctTv.setText(String.format(tr, "%s %s%.2f%%", arrow, sign, chgPct));
        pctTv.setTextColor(Color.argb(220, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)));

        if (pulse && changed) {
            card.animate().scaleX(1.06f).scaleY(1.06f).setDuration(140L).withEndAction(() ->
                card.animate().scaleX(1f).scaleY(1f).setDuration(180L).start()
            ).start();
        }
    }

    public void stopHudSequence() {
        running = false;
        clockLive = false;
        handler.removeCallbacksAndMessages(null);
        mapCard.stopRadar();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        stopHudSequence();
    }

    private View makeTagRow(Context ctx, String num, String label, int accent) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView n = new TextView(ctx);
        n.setText(num);
        n.setTextColor(accent);
        n.setTextSize(10f);
        n.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        n.setPadding(dp(6), dp(2), dp(6), dp(2));
        GradientDrawable nBg = new GradientDrawable();
        nBg.setColor(Color.argb(38, Color.red(accent), Color.green(accent), Color.blue(accent)));
        nBg.setCornerRadius(dp(5));
        nBg.setStroke(dp(1), Color.argb(120, Color.red(accent), Color.green(accent), Color.blue(accent)));
        n.setBackground(nBg);
        row.addView(n);

        TextView l = new TextView(ctx);
        l.setText("  //  " + label);
        l.setTextColor(0xFF7D8BA6);
        l.setTextSize(10.5f);
        l.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        l.setLetterSpacing(0.16f);
        row.addView(l);

        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(4);
        row.setLayoutParams(lp);
        return row;
    }

    private TextView makeMonoValue(Context ctx, float sp, int color, int style) {
        TextView tv = new TextView(ctx);
        tv.setTextColor(color);
        tv.setTextSize(sp);
        tv.setTypeface(Typeface.MONOSPACE, style);
        tv.setLetterSpacing(0.03f);
        return tv;
    }

    private void addHairlineDivider(Context ctx, int topDp, int bottomDp) {
        View line = new View(ctx);
        GradientDrawable gd = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{ 0x9938BDF8, 0x77818CF8, 0x4434D399, 0x00000000 }
        );
        line.setBackground(gd);
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        lp.topMargin = dp(topDp);
        lp.bottomMargin = dp(bottomDp);
        addView(line, lp);
    }

    private LayoutParams marginBottom(int bottomDp) {
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(bottomDp);
        return lp;
    }

    private String getBatteryTag(Context ctx) {
        try {
            Intent bi = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (bi != null) {
                int lvl = bi.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = bi.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                int status = bi.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                    || status == BatteryManager.BATTERY_STATUS_FULL;
                if (lvl >= 0 && scale > 0) {
                    int pct = Math.round((lvl * 100f) / scale);
                    return "PİL %" + pct + (charging ? " ⚡" : "");
                }
            }
        } catch (Exception ignored) {}
        return "AETHER";
    }

    private int dp(int v) { return Math.round(v * d); }
}
