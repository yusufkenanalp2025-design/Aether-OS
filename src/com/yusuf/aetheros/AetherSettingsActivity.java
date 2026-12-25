package com.yusuf.aetheros;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.role.RoleManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class AetherSettingsActivity extends Activity {

    private static final int REQ_ROLE_HOME = 8101;
    private static final int REQ_ROLE_DIALER = 8102;

    private float d;
    private AetherStore store;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.d = getResources().getDisplayMetrics().density;
        this.store = new AetherStore(this);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF050811);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(46), dp(18), dp(32));

        // Header
        TextView title = new TextView(this);
        title.setText("Aether Ayarlar");
        title.setTextColor(Color.WHITE);
        title.setTextSize(24f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        // Identity Banner (Apple-style profile header)
        LinearLayout idCard = new LinearLayout(this);
        idCard.setOrientation(LinearLayout.HORIZONTAL);
        idCard.setGravity(Gravity.CENTER_VERTICAL);
        idCard.setPadding(dp(16), dp(14), dp(16), dp(14));
        idCard.setBackground(cardBg(0xFF0D1526, 0x4438BDF8, 20));
        LinearLayout.LayoutParams idLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        idLp.topMargin = dp(14);
        idLp.bottomMargin = dp(18);

        TextView badge = new TextView(this);
        badge.setText("A1");
        badge.setTextColor(Color.WHITE);
        badge.setTextSize(18f);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(cardBg(0xFF0EA5E9, 0x8838BDF8, 16));
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(dp(48), dp(48));
        bLp.rightMargin = dp(14);
        idCard.addView(badge, bLp);

        LinearLayout idCol = new LinearLayout(this);
        idCol.setOrientation(LinearLayout.VERTICAL);
        TextView idName = new TextView(this);
        idName.setText("Aether OS 1.0 • AI Cihazı");
        idName.setTextColor(Color.WHITE);
        idName.setTextSize(16f);
        idName.setTypeface(Typeface.DEFAULT_BOLD);
        idCol.addView(idName);
        TextView idSub = new TextView(this);
        idSub.setText("Rehber, Wi-Fi ve uygulamalarınız %100 korundu");
        idSub.setTextColor(0xFF00E676);
        idSub.setTextSize(12f);
        idCol.addView(idSub);
        idCard.addView(idCol);
        root.addView(idCard, idLp);

        // Section 1: System Roles (One-Tap Default Launcher & Default Dialer)
        root.addView(makeSectionTitle("SİSTEM VARSAYILANLARI (YENİ ARAYÜZ)"));
        LinearLayout g1 = makeGroupBox();
        g1.addView(makeActionRow("Varsayılan Ana Ekran (Aether Home)", "Ana ekranı Aether OS yap", 0xFF38BDF8, () -> requestRole(RoleManager.ROLE_HOME, REQ_ROLE_HOME)));
        g1.addView(makeDivider());
        g1.addView(makeActionRow("Varsayılan Telefon & Gelen Arama", "Aramalar yeni Aether ekranında açılsın", 0xFF00E676, () -> requestRole(RoleManager.ROLE_DIALER, REQ_ROLE_DIALER)));
        g1.addView(makeDivider());
        g1.addView(makeActionRow("Gelen Arama Ekranını Önizle", "Yeni tam ekran arama tasarımını gör", 0xFFA78BFA, () -> {
            Intent i = new Intent(this, AetherInCallActivity.class);
            i.putExtra("preview", true);
            startActivity(i);
        }));
        root.addView(g1);

        // Section 2: Lockscreen HUD (Preserved & Integrated!)
        root.addView(makeSectionTitle("KİLİT EKRANI HUD (CANLI DÖVİZ + HARİTA)"));
        LinearLayout g2 = makeGroupBox();
        g2.addView(makeSwitchRow("Kilit Ekranı HUD Aktif", store.isHudEnabled(), v -> store.setHudEnabled(v)));
        g2.addView(makeDivider());
        g2.addView(makeSwitchRow("Kilitlenince Otomatik Sabit Aç", store.isHudAutoOnLock(), v -> store.setHudAutoOnLock(v)));
        g2.addView(makeDivider());
        g2.addView(makeSwitchRow("Canlı Google Mini Harita", store.isHudMapEnabled(), v -> store.setHudMapEnabled(v)));
        g2.addView(makeDivider());
        g2.addView(makeActionRow("Harita Stili", currentMapLabel(), 0xFF38BDF8, this::chooseMapStyle));
        g2.addView(makeDivider());
        g2.addView(makeActionRow("Kilit Ekranı HUD Önizle", "Şimdi canlı görüntüle", 0xFF00E676, () -> {
            Intent i = new Intent(this, AetherLockHudActivity.class);
            i.putExtra(AetherLockHudActivity.EXTRA_IS_PREVIEW, true);
            startActivity(i);
        }));
        g2.addView(makeDivider());
        g2.addView(makeActionRow("Verileri Şimdi Güncelle", "Konum, hava, canlı kur ve harita", 0xFFFBBF24, () -> {
            AetherDataManager.refreshNow(this, () -> runOnUiThread(() ->
                Toast.makeText(this, "Aether canlı verileri güncellendi", Toast.LENGTH_SHORT).show()));
        }));
        root.addView(g2);

        // Section 3: AI Brain & Privacy Audit
        root.addView(makeSectionTitle("YAPAY ZEKA ÇEKİRDEĞİ & GİZLİLİK"));
        LinearLayout g3 = makeGroupBox();
        g3.addView(makeSwitchRow("Türkçe Sesli AI Yanıtı (TTS)", store.isAiVoiceOutEnabled(), v -> store.setAiVoiceOutEnabled(v)));
        g3.addView(makeDivider());
        g3.addView(makeActionRow("Gizlilik & AI Kayıt Defteri",
            "Yerel: " + store.getAiLocalQueryCount() + "  •  Bulut: " + store.getAiCloudQueryCount(),
            0xFF00E676, this::showAuditDialog));
        g3.addView(makeDivider());
        g3.addView(makeActionRow("Cihaz Wi-Fi Ayarları", "Kayıtlı Wi-Fi şifreleriniz güvende", 0xFF38BDF8, () ->
            startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS))));
        root.addView(g3);

        sv.addView(root);
        setContentView(sv);
    }

    private void requestRole(String role, int reqCode) {
        try {
            RoleManager rm = getSystemService(RoleManager.class);
            if (rm != null && rm.isRoleAvailable(role)) {
                if (rm.isRoleHeld(role)) {
                    Toast.makeText(this, "Zaten Aether OS varsayılan olarak seçili ✓", Toast.LENGTH_SHORT).show();
                } else {
                    startActivityForResult(rm.createRequestRoleIntent(role), reqCode);
                }
                return;
            }
        } catch (Exception ignored) {}
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));
        } catch (Exception ignored) {}
    }

    private String currentMapLabel() {
        String s = store.getHudMapStyle();
        if (AetherStore.MAP_GOOGLE_HYBRID.equals(s)) return "Google Uydu + Sokak";
        if (AetherStore.MAP_DARK.equals(s)) return "Koyu AMOLED Harita";
        return "Google Canlı Harita";
    }

    private void chooseMapStyle() {
        String[] labels = { "Google Canlı Harita", "Google Uydu + Sokak", "Koyu AMOLED Harita" };
        String[] vals = { AetherStore.MAP_GOOGLE_STANDARD, AetherStore.MAP_GOOGLE_HYBRID, AetherStore.MAP_DARK };
        new AlertDialog.Builder(this)
            .setTitle("Harita Görünümü")
            .setItems(labels, (d, w) -> {
                store.setHudMapStyle(vals[w]);
                AetherDataManager.refreshNow(this, null);
                Toast.makeText(this, labels[w] + " seçildi", Toast.LENGTH_SHORT).show();
                recreate();
            })
            .show();
    }

    private void showAuditDialog() {
        List<String> logs = store.getAuditEntries();
        String body = logs.isEmpty()
            ? "Henüz AI sorgusu yok. Tüm yerel işlemler 0 bayt bulut verisiyle çalışır."
            : String.join("\n\n", logs);
        new AlertDialog.Builder(this)
            .setTitle("Aether AI Gizlilik Kayıt Defteri")
            .setMessage(body)
            .setPositiveButton("Tamam", null)
            .setNeutralButton("Kaydı Temizle", (d, w) -> {
                store.clearAuditLog();
                recreate();
            })
            .show();
    }

    private TextView makeSectionTitle(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(0xFF7D8BA6);
        tv.setTextSize(11f);
        tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        lp.bottomMargin = dp(7);
        lp.leftMargin = dp(4);
        tv.setLayoutParams(lp);
        return tv;
    }

    private LinearLayout makeGroupBox() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(cardBg(0xFF0C1322, 0x26FFFFFF, 18));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        box.setLayoutParams(lp);
        return box;
    }

    private LinearLayout makeSwitchRow(String title, boolean checked, java.util.function.Consumer<Boolean> onToggle) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(13), dp(16), dp(13));
        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(14.5f);
        row.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Switch sw = new Switch(this);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener((b, v) -> onToggle.accept(v));
        row.addView(sw);
        return row;
    }

    private LinearLayout makeActionRow(String title, String sub, int accent, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(13), dp(16), dp(13));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(Color.WHITE);
        t.setTextSize(14.5f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(t);

        TextView s = new TextView(this);
        s.setText(sub);
        s.setTextColor(accent);
        s.setTextSize(12f);
        col.addView(s);

        row.addView(col, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView chev = new TextView(this);
        chev.setText("▸");
        chev.setTextColor(0xFF64748B);
        chev.setTextSize(16f);
        row.addView(chev);

        row.setOnClickListener(v -> action.run());
        return row;
    }

    private android.view.View makeDivider() {
        android.view.View v = new android.view.View(this);
        v.setBackgroundColor(0x18FFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1);
        lp.leftMargin = dp(16);
        v.setLayoutParams(lp);
        return v;
    }

    private GradientDrawable cardBg(int fill, int stroke, int radDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radDp));
        g.setStroke(dp(1), stroke);
        return g;
    }

    private int dp(int v) { return Math.round(v * d); }
}
