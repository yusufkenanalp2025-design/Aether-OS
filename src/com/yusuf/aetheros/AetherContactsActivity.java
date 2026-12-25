package com.yusuf.aetheros;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AetherContactsActivity extends Activity {

    private float d;
    private LinearLayout listBox;
    private TextView countTv;
    private final List<ContactEntry> allContacts = new ArrayList<>();

    private static class ContactEntry {
        String name;
        String number;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.d = getResources().getDisplayMetrics().density;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF050811);
        root.setPadding(dp(18), dp(46), dp(18), dp(20));

        // Top Bar
        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText("Aether Kişiler");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        titleCol.addView(title);

        countTv = new TextView(this);
        countTv.setText("Rehberiniz korunarak yükleniyor...");
        countTv.setTextColor(0xFF00E676);
        countTv.setTextSize(11.5f);
        titleCol.addView(countTv);

        hdr.addView(titleCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView addBtn = new TextView(this);
        addBtn.setText("+ Yeni");
        addBtn.setTextColor(0xFF38BDF8);
        addBtn.setTextSize(13.5f);
        addBtn.setTypeface(Typeface.DEFAULT_BOLD);
        addBtn.setPadding(dp(14), dp(8), dp(14), dp(8));
        addBtn.setBackground(cardBg(0x2238BDF8, 0x5538BDF8, 16));
        addBtn.setOnClickListener(v -> {
            try {
                startActivity(new Intent(ContactsContract.Intents.Insert.ACTION).setType(ContactsContract.RawContacts.CONTENT_TYPE));
            } catch (Exception e) {
                Toast.makeText(this, "Kişi ekleme açılamadı", Toast.LENGTH_SHORT).show();
            }
        });
        hdr.addView(addBtn);
        root.addView(hdr);

        // Search Bar
        EditText search = new EditText(this);
        search.setHint("Rehberde isim veya numara ara...");
        search.setHintTextColor(0xFF7D8BA6);
        search.setTextColor(Color.WHITE);
        search.setTextSize(14f);
        search.setPadding(dp(14), dp(11), dp(14), dp(11));
        search.setBackground(cardBg(0xFF0F172A, 0x4438BDF8, 16));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = dp(14);
        sLp.bottomMargin = dp(12);
        root.addView(search, sLp);

        ScrollView sv = new ScrollView(this);
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        sv.addView(listBox);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderList(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadContacts();
    }

    private void loadContacts() {
        allContacts.clear();
        Cursor c = null;
        try {
            c = getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                },
                null, null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
            );
            Map<String, ContactEntry> dedup = new LinkedHashMap<>();
            if (c != null) {
                while (c.moveToNext()) {
                    String name = c.getString(0);
                    String num = c.getString(1);
                    if (name == null || num == null) continue;
                    String key = name.trim().toLowerCase(Locale.ROOT) + "|" + num.replaceAll("[^0-9+]", "");
                    if (!dedup.containsKey(key)) {
                        ContactEntry e = new ContactEntry();
                        e.name = name.trim();
                        e.number = num.trim();
                        dedup.put(key, e);
                    }
                }
            }
            allContacts.addAll(dedup.values());
            countTv.setText(allContacts.size() + " kişi • Tamamı korundu ve senkronize");
        } catch (SecurityException se) {
            countTv.setText("Rehber izni gerekli");
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        renderList("");
    }

    private void renderList(String filter) {
        listBox.removeAllViews();
        String needle = filter == null ? "" : filter.trim().toLowerCase(new Locale("tr", "TR"));
        int[] palette = { 0xFF0EA5E9, 0xFF6366F1, 0xFF10B981, 0xFFF59E0B, 0xFFEC4899 };
        int shown = 0;

        for (int i = 0; i < allContacts.size(); i++) {
            ContactEntry ce = allContacts.get(i);
            if (!needle.isEmpty()
                && !ce.name.toLowerCase(new Locale("tr", "TR")).contains(needle)
                && !ce.number.contains(needle)) {
                continue;
            }
            if (shown >= 150 && needle.isEmpty()) break;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(11), dp(12), dp(11));
            row.setBackground(cardBg(0xFF0C1322, 0x22FFFFFF, 16));

            TextView av = new TextView(this);
            av.setText(ce.name.isEmpty() ? "#" : ce.name.substring(0, 1).toUpperCase(new Locale("tr", "TR")));
            av.setTextColor(Color.WHITE);
            av.setTextSize(16f);
            av.setTypeface(Typeface.DEFAULT_BOLD);
            av.setGravity(Gravity.CENTER);
            int col = palette[Math.abs(ce.name.hashCode()) % palette.length];
            av.setBackground(circleBg(col));
            LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(dp(42), dp(42));
            avLp.rightMargin = dp(12);
            row.addView(av, avLp);

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            TextView nTv = new TextView(this);
            nTv.setText(ce.name);
            nTv.setTextColor(Color.WHITE);
            nTv.setTextSize(15f);
            nTv.setTypeface(Typeface.DEFAULT_BOLD);
            info.addView(nTv);

            TextView pTv = new TextView(this);
            pTv.setText(ce.number);
            pTv.setTextColor(0xFF94A3B8);
            pTv.setTextSize(12f);
            pTv.setTypeface(Typeface.MONOSPACE);
            info.addView(pTv);

            row.addView(info, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView callPill = new TextView(this);
            callPill.setText("Ara");
            callPill.setTextColor(0xFF00E676);
            callPill.setTextSize(12.5f);
            callPill.setTypeface(Typeface.DEFAULT_BOLD);
            callPill.setPadding(dp(12), dp(7), dp(12), dp(7));
            callPill.setBackground(cardBg(0x2200E676, 0x5500E676, 12));
            callPill.setOnClickListener(v -> callNumber(ce.number));
            row.addView(callPill);

            row.setOnClickListener(v -> showContactActions(ce));

            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = dp(8);
            listBox.addView(row, rLp);
            shown++;
        }

        if (shown == 0) {
            TextView empty = new TextView(this);
            empty.setText("Eşleşen kişi bulunamadı.");
            empty.setTextColor(0xFF94A3B8);
            empty.setTextSize(14f);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(32), 0, 0);
            listBox.addView(empty);
        }
    }

    private void showContactActions(ContactEntry ce) {
        String[] opts = { "Aether Telefon ile Ara", "SMS Mesaj Gönder", "WhatsApp ile Yaz" };
        new AlertDialog.Builder(this)
            .setTitle(ce.name + "\n" + ce.number)
            .setItems(opts, (d, which) -> {
                if (which == 0) {
                    callNumber(ce.number);
                } else if (which == 1) {
                    Intent i = new Intent(this, AetherMessagesActivity.class);
                    i.putExtra("address", ce.number);
                    i.putExtra("name", ce.name);
                    startActivity(i);
                } else {
                    String clean = ce.number.replaceAll("[^0-9]", "");
                    if (clean.startsWith("0")) clean = "90" + clean.substring(1);
                    else if (clean.length() == 10) clean = "90" + clean;
                    try {
                        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + clean));
                        startActivity(i);
                    } catch (Exception e) {
                        Toast.makeText(this, "WhatsApp açılamadı", Toast.LENGTH_SHORT).show();
                    }
                }
            })
            .show();
    }

    private void callNumber(String num) {
        try {
            startActivity(new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(num))));
        } catch (SecurityException se) {
            startActivity(new Intent(this, AetherDialerActivity.class).putExtra("prefill", num));
        }
    }

    private GradientDrawable cardBg(int fill, int stroke, int radDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radDp));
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
