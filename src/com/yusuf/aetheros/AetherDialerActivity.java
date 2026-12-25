package com.yusuf.aetheros;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CallLog;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AetherDialerActivity extends Activity {

    private float d;
    private TextView tabRecents, tabKeypad;
    private View recentsPane, keypadPane;
    private LinearLayout recentsList;
    private TextView dialedTv, matchHintTv;
    private final StringBuilder dialed = new StringBuilder();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.d = getResources().getDisplayMetrics().density;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF050811);
        root.setPadding(dp(18), dp(46), dp(18), dp(22));

        // Header
        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("Aether Telefon");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        hdr.addView(title);

        TextView contactsShortcut = new TextView(this);
        contactsShortcut.setText("Kişiler ▸");
        contactsShortcut.setTextColor(0xFF38BDF8);
        contactsShortcut.setTextSize(13f);
        contactsShortcut.setTypeface(Typeface.DEFAULT_BOLD);
        contactsShortcut.setPadding(dp(12), dp(7), dp(12), dp(7));
        contactsShortcut.setBackground(cardBg(0x2238BDF8, 0x5538BDF8, 16));
        contactsShortcut.setOnClickListener(v -> startActivity(new Intent(this, AetherContactsActivity.class)));
        hdr.addView(contactsShortcut);
        root.addView(hdr);

        // Segmented Apple-style Switcher (Son Aramalar | Tuş Takımı)
        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setPadding(dp(4), dp(4), dp(4), dp(4));
        seg.setBackground(cardBg(0xFF0E1525, 0x33FFFFFF, 16));
        LinearLayout.LayoutParams segLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        segLp.topMargin = dp(14);
        segLp.bottomMargin = dp(14);

        tabRecents = makeTabBtn("Son Aramalar", () -> selectTab(0));
        tabKeypad = makeTabBtn("Tuş Takımı", () -> selectTab(1));
        seg.addView(tabRecents, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        seg.addView(tabKeypad, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(seg, segLp);

        // Pane 1: Recents List
        ScrollView sv = new ScrollView(this);
        recentsList = new LinearLayout(this);
        recentsList.setOrientation(LinearLayout.VERTICAL);
        sv.addView(recentsList);
        recentsPane = sv;
        root.addView(recentsPane, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // Pane 2: Flagship Circular Glass Keypad
        keypadPane = buildKeypadPane();
        root.addView(keypadPane, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);

        // Handle tel: URI or prefill
        String pre = null;
        if (getIntent() != null) {
            if (getIntent().getData() != null && "tel".equals(getIntent().getData().getScheme())) {
                pre = getIntent().getData().getSchemeSpecificPart();
            } else if (getIntent().hasExtra("prefill")) {
                pre = getIntent().getStringExtra("prefill");
            }
        }
        if (pre != null && !pre.isEmpty()) {
            dialed.append(pre);
            updateDialDisplay();
            selectTab(1);
        } else {
            selectTab(0);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadRecents();
    }

    private void selectTab(int idx) {
        boolean isRecents = (idx == 0);
        recentsPane.setVisibility(isRecents ? View.VISIBLE : View.GONE);
        keypadPane.setVisibility(isRecents ? View.GONE : View.VISIBLE);

        tabRecents.setBackground(isRecents ? cardBg(0xFF38BDF8, 0xFF38BDF8, 12) : null);
        tabRecents.setTextColor(isRecents ? 0xFF040711 : 0xFFAAB8D3);
        tabKeypad.setBackground(!isRecents ? cardBg(0xFF38BDF8, 0xFF38BDF8, 12) : null);
        tabKeypad.setTextColor(!isRecents ? 0xFF040711 : 0xFFAAB8D3);
    }

    private LinearLayout buildKeypadPane() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);

        dialedTv = new TextView(this);
        dialedTv.setText("");
        dialedTv.setTextColor(Color.WHITE);
        dialedTv.setTextSize(34f);
        dialedTv.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        dialedTv.setGravity(Gravity.CENTER);
        dialedTv.setSingleLine(true);
        box.addView(dialedTv);

        matchHintTv = new TextView(this);
        matchHintTv.setText("Numara girin veya rehberden seçin");
        matchHintTv.setTextColor(0xFF38BDF8);
        matchHintTv.setTextSize(12.5f);
        matchHintTv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams mhLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mhLp.topMargin = dp(4);
        mhLp.bottomMargin = dp(20);
        box.addView(matchHintTv, mhLp);

        String[][][] keys = {
            { {"1",""}, {"2","ABC"}, {"3","DEF"} },
            { {"4","GHI"}, {"5","JKL"}, {"6","MNO"} },
            { {"7","PQRS"}, {"8","TUV"}, {"9","WXYZ"} },
            { {"*",""}, {"0","+"}, {"#",""} }
        };

        for (String[][] rowData : keys) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER);
            for (String[] k : rowData) {
                LinearLayout keyBtn = new LinearLayout(this);
                keyBtn.setOrientation(LinearLayout.VERTICAL);
                keyBtn.setGravity(Gravity.CENTER);
                keyBtn.setBackground(circleBg(0x1CFFFFFF, 0x30FFFFFF));

                TextView numTv = new TextView(this);
                numTv.setText(k[0]);
                numTv.setTextColor(Color.WHITE);
                numTv.setTextSize(26f);
                numTv.setTypeface(Typeface.create("sans-serif-light", Typeface.BOLD));
                numTv.setGravity(Gravity.CENTER);
                keyBtn.addView(numTv);

                if (!k[1].isEmpty()) {
                    TextView subTv = new TextView(this);
                    subTv.setText(k[1]);
                    subTv.setTextColor(0xFF94A3B8);
                    subTv.setTextSize(9.5f);
                    subTv.setTypeface(Typeface.MONOSPACE);
                    subTv.setGravity(Gravity.CENTER);
                    keyBtn.addView(subTv);
                }

                keyBtn.setOnClickListener(v -> {
                    if (dialed.length() < 20) {
                        dialed.append(k[0]);
                        updateDialDisplay();
                    }
                });
                if ("0".equals(k[0])) {
                    keyBtn.setOnLongClickListener(v -> {
                        dialed.append("+");
                        updateDialDisplay();
                        return true;
                    });
                }

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(74), dp(74));
                lp.setMargins(dp(12), dp(6), dp(12), dp(6));
                row.addView(keyBtn, lp);
            }
            box.addView(row);
        }

        // Bottom Call + Backspace row
        LinearLayout actRow = new LinearLayout(this);
        actRow.setOrientation(LinearLayout.HORIZONTAL);
        actRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams arLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        arLp.topMargin = dp(16);

        View spacer = new View(this);
        actRow.addView(spacer, new LinearLayout.LayoutParams(dp(74), dp(74)));

        TextView callBtn = new TextView(this);
        callBtn.setText("Ara");
        callBtn.setTextColor(Color.WHITE);
        callBtn.setTextSize(17f);
        callBtn.setTypeface(Typeface.DEFAULT_BOLD);
        callBtn.setGravity(Gravity.CENTER);
        callBtn.setBackground(circleBg(0xFF00C853, 0x66FFFFFF));
        callBtn.setOnClickListener(v -> placeCall(dialed.toString()));
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(dp(76), dp(76));
        cLp.setMargins(dp(24), 0, dp(24), 0);
        actRow.addView(callBtn, cLp);

        TextView delBtn = new TextView(this);
        delBtn.setText("⌫");
        delBtn.setTextColor(0xFFCBD5E1);
        delBtn.setTextSize(24f);
        delBtn.setGravity(Gravity.CENTER);
        delBtn.setOnClickListener(v -> {
            if (dialed.length() > 0) {
                dialed.deleteCharAt(dialed.length() - 1);
                updateDialDisplay();
            }
        });
        delBtn.setOnLongClickListener(v -> {
            dialed.setLength(0);
            updateDialDisplay();
            return true;
        });
        actRow.addView(delBtn, new LinearLayout.LayoutParams(dp(74), dp(74)));

        box.addView(actRow, arLp);
        return box;
    }

    private void updateDialDisplay() {
        String s = dialed.toString();
        dialedTv.setText(s);
        if (s.length() >= 3) {
            String name = AetherCallManager.lookupContactName(this, s);
            matchHintTv.setText(name != null ? "Rehberde kayıtlı: " + name : "Yeni numara");
        } else {
            matchHintTv.setText("Numara girin veya rehberden seçin");
        }
    }

    private void loadRecents() {
        recentsList.removeAllViews();
        Cursor c = null;
        int count = 0;
        try {
            c = getContentResolver().query(
                CallLog.Calls.CONTENT_URI,
                new String[]{ CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.DATE },
                null, null, CallLog.Calls.DATE + " DESC"
            );
            SimpleDateFormat fmt = new SimpleDateFormat("d MMM HH:mm", new Locale("tr", "TR"));
            if (c != null) {
                while (c.moveToNext() && count < 40) {
                    String name = c.getString(0);
                    String num = c.getString(1);
                    int type = c.getInt(2);
                    long dt = c.getLong(3);

                    String display = (name != null && !name.trim().isEmpty()) ? name : num;
                    String typeTag;
                    int typeColor;
                    if (type == CallLog.Calls.MISSED_TYPE) { typeTag = "↙ Cevapsız"; typeColor = 0xFFFF3B5C; }
                    else if (type == CallLog.Calls.OUTGOING_TYPE) { typeTag = "↗ Giden"; typeColor = 0xFF38BDF8; }
                    else { typeTag = "↙ Gelen"; typeColor = 0xFF00E676; }

                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(14), dp(12), dp(14), dp(12));
                    row.setBackground(cardBg(0xFF0D1424, 0x22FFFFFF, 16));

                    LinearLayout left = new LinearLayout(this);
                    left.setOrientation(LinearLayout.VERTICAL);
                    TextView nTv = new TextView(this);
                    nTv.setText(display != null ? display : "Bilinmeyen");
                    nTv.setTextColor(type == CallLog.Calls.MISSED_TYPE ? 0xFFFF6B81 : Color.WHITE);
                    nTv.setTextSize(15f);
                    nTv.setTypeface(Typeface.DEFAULT_BOLD);
                    left.addView(nTv);

                    TextView sTv = new TextView(this);
                    sTv.setText(typeTag + "  •  " + fmt.format(new Date(dt)));
                    sTv.setTextColor(typeColor);
                    sTv.setTextSize(11.5f);
                    left.addView(sTv);

                    row.addView(left, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                    TextView callTag = new TextView(this);
                    callTag.setText("Ara");
                    callTag.setTextColor(0xFF00E676);
                    callTag.setTextSize(12.5f);
                    callTag.setTypeface(Typeface.DEFAULT_BOLD);
                    callTag.setPadding(dp(12), dp(6), dp(12), dp(6));
                    callTag.setBackground(cardBg(0x2200E676, 0x5500E676, 12));
                    row.addView(callTag);

                    final String targetNum = num;
                    row.setOnClickListener(v -> placeCall(targetNum));

                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    lp.bottomMargin = dp(8);
                    recentsList.addView(row, lp);
                    count++;
                }
            }
        } catch (SecurityException se) {
            addInfoRow("Arama geçmişi izni bekleniyor. Tuş Takımı üzerinden doğrudan arama yapabilirsiniz.");
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        if (count == 0 && recentsList.getChildCount() == 0) {
            addInfoRow("Henüz arama geçmişi kaydı görünmüyor.");
        }
    }

    private void addInfoRow(String txt) {
        TextView tv = new TextView(this);
        tv.setText(txt);
        tv.setTextColor(0xFF94A3B8);
        tv.setTextSize(13f);
        tv.setPadding(dp(12), dp(24), dp(12), dp(12));
        tv.setGravity(Gravity.CENTER);
        recentsList.addView(tv);
    }

    private void placeCall(String num) {
        if (num == null || num.trim().isEmpty()) {
            Toast.makeText(this, "Lütfen numara girin", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent i = new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(num.trim())));
            startActivity(i);
        } catch (SecurityException se) {
            Intent i = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(num.trim())));
            startActivity(i);
        }
    }

    private TextView makeTabBtn(String text, Runnable onClick) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(8), dp(9), dp(8), dp(9));
        tv.setOnClickListener(v -> onClick.run());
        return tv;
    }

    private GradientDrawable cardBg(int fill, int stroke, int radDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radDp));
        g.setStroke(dp(1), stroke);
        return g;
    }

    private GradientDrawable circleBg(int fill, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(fill);
        g.setStroke(dp(1), stroke);
        return g;
    }

    private int dp(int v) { return Math.round(v * d); }
}
