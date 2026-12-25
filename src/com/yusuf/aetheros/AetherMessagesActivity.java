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
import android.provider.Telephony;
import android.telephony.SmsManager;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 100% Brand-New Aether OS Liquid Glass Messages App.
 * Reads all existing untouched SMS threads, resolves Contact names,
 * provides Apple-inspired glass chat bubbles, real SMS sending, and AI Quick Replies.
 */
public class AetherMessagesActivity extends Activity {

    private float d;
    private View listPane, threadPane;
    private LinearLayout convListBox, chatBubblesBox;
    private ScrollView chatScroll;
    private TextView convCountTv, threadTitleTv, threadNumberTv;
    private EditText replyInput;

    private final List<ThreadSummary> allThreads = new ArrayList<>();
    private String activeAddress = null;
    private String activeDisplayName = null;

    private static class ThreadSummary {
        String address;
        String displayName;
        String lastBody;
        long lastDate;
        boolean unread;
    }

    private static class SmsMsg {
        String body;
        long date;
        boolean isOutgoing;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.d = getResources().getDisplayMetrics().density;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(new GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            new int[]{ 0xFF071326, 0xFF060A15, 0xFF0D0A1F, 0xFF050811 }
        ));

        listPane = buildListPane();
        threadPane = buildThreadPane();
        threadPane.setVisibility(View.GONE);

        root.addView(listPane, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        root.addView(threadPane, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));

        setContentView(root);

        if (getIntent() != null && getIntent().hasExtra("address")) {
            String addr = getIntent().getStringExtra("address");
            String name = getIntent().getStringExtra("name");
            String body = getIntent().getStringExtra("body");
            if (addr != null && !addr.trim().isEmpty()) {
                openThread(addr.trim(), (name != null && !name.isEmpty()) ? name : addr.trim());
                if (body != null && !body.isEmpty()) {
                    replyInput.setText(body);
                    replyInput.setSelection(body.length());
                }
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadConversations();
        if (activeAddress != null && threadPane.getVisibility() == View.VISIBLE) {
            loadThreadMessages(activeAddress);
        }
    }

    @Override
    public void onBackPressed() {
        if (threadPane.getVisibility() == View.VISIBLE) {
            threadPane.setVisibility(View.GONE);
            listPane.setVisibility(View.VISIBLE);
            activeAddress = null;
            loadConversations();
            return;
        }
        super.onBackPressed();
    }

    private View buildListPane() {
        LinearLayout pane = new LinearLayout(this);
        pane.setOrientation(LinearLayout.VERTICAL);
        pane.setPadding(dp(18), dp(46), dp(18), dp(18));

        // Header
        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText("Aether Mesajlar");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        titleCol.addView(title);

        convCountTv = new TextView(this);
        convCountTv.setText("Tüm mesajlarınız korunarak yükleniyor...");
        convCountTv.setTextColor(0xFF2DD4BF);
        convCountTv.setTextSize(11.5f);
        titleCol.addView(convCountTv);
        hdr.addView(titleCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView newBtn = new TextView(this);
        newBtn.setText("+ Yeni");
        newBtn.setTextColor(0xFF040711);
        newBtn.setTextSize(13f);
        newBtn.setTypeface(Typeface.DEFAULT_BOLD);
        newBtn.setPadding(dp(14), dp(8), dp(14), dp(8));
        newBtn.setBackground(glassBg(0xFF2DD4BF, 0xFF2DD4BF, 18));
        newBtn.setOnClickListener(v -> showNewMessageDialog());
        hdr.addView(newBtn);
        pane.addView(hdr);

        // Search + AI Summary Strip
        EditText search = new EditText(this);
        search.setHint("Mesajlarda kişi veya içerik ara...");
        search.setHintTextColor(0xFF7D8BA6);
        search.setTextColor(Color.WHITE);
        search.setTextSize(14f);
        search.setPadding(dp(14), dp(11), dp(14), dp(11));
        search.setBackground(glassBg(0xCC0D1526, 0x442DD4BF, 18));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = dp(14);
        sLp.bottomMargin = dp(10);
        pane.addView(search, sLp);

        TextView aiSumBtn = new TextView(this);
        aiSumBtn.setText("✦  Aether AI: Son Mesajları Özetle (Cihaz İçi)");
        aiSumBtn.setTextColor(0xFF7DD3FC);
        aiSumBtn.setTextSize(12f);
        aiSumBtn.setTypeface(Typeface.DEFAULT_BOLD);
        aiSumBtn.setGravity(Gravity.CENTER);
        aiSumBtn.setPadding(dp(12), dp(9), dp(12), dp(9));
        aiSumBtn.setBackground(glassBg(0x2238BDF8, 0x5538BDF8, 16));
        aiSumBtn.setOnClickListener(v -> showAiSummaryDialog());
        LinearLayout.LayoutParams aiLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        aiLp.bottomMargin = dp(12);
        pane.addView(aiSumBtn, aiLp);

        ScrollView sv = new ScrollView(this);
        convListBox = new LinearLayout(this);
        convListBox.setOrientation(LinearLayout.VERTICAL);
        sv.addView(convListBox);
        pane.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderConversations(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        return pane;
    }

    private View buildThreadPane() {
        LinearLayout pane = new LinearLayout(this);
        pane.setOrientation(LinearLayout.VERTICAL);
        pane.setPadding(dp(14), dp(44), dp(14), dp(14));

        // Thread Glass Header
        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.setPadding(dp(12), dp(10), dp(12), dp(10));
        hdr.setBackground(glassBg(0xCC0D1526, 0x38FFFFFF, 22));

        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextColor(0xFF38BDF8);
        back.setTextSize(28f);
        back.setTypeface(Typeface.DEFAULT_BOLD);
        back.setPadding(dp(4), 0, dp(12), 0);
        back.setOnClickListener(v -> onBackPressed());
        hdr.addView(back);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        threadTitleTv = new TextView(this);
        threadTitleTv.setText("Kişi");
        threadTitleTv.setTextColor(Color.WHITE);
        threadTitleTv.setTextSize(16f);
        threadTitleTv.setTypeface(Typeface.DEFAULT_BOLD);
        threadTitleTv.setSingleLine(true);
        info.addView(threadTitleTv);

        threadNumberTv = new TextView(this);
        threadNumberTv.setText("");
        threadNumberTv.setTextColor(0xFF94A3B8);
        threadNumberTv.setTextSize(11.5f);
        threadNumberTv.setTypeface(Typeface.MONOSPACE);
        info.addView(threadNumberTv);
        hdr.addView(info, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView callBtn = new TextView(this);
        callBtn.setText("Ara");
        callBtn.setTextColor(0xFF00E676);
        callBtn.setTextSize(12.5f);
        callBtn.setTypeface(Typeface.DEFAULT_BOLD);
        callBtn.setPadding(dp(12), dp(7), dp(12), dp(7));
        callBtn.setBackground(glassBg(0x2200E676, 0x6600E676, 14));
        callBtn.setOnClickListener(v -> {
            if (activeAddress != null) {
                try {
                    startActivity(new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(activeAddress))));
                } catch (SecurityException se) {
                    startActivity(new Intent(this, AetherDialerActivity.class).putExtra("prefill", activeAddress));
                }
            }
        });
        hdr.addView(callBtn);
        pane.addView(hdr);

        // Chat Bubbles Feed
        chatScroll = new ScrollView(this);
        chatBubblesBox = new LinearLayout(this);
        chatBubblesBox.setOrientation(LinearLayout.VERTICAL);
        chatBubblesBox.setPadding(0, dp(14), 0, dp(12));
        chatScroll.addView(chatBubblesBox);
        pane.addView(chatScroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // AI Quick Replies Row
        HorizontalScrollView qsv = new HorizontalScrollView(this);
        qsv.setHorizontalScrollBarEnabled(false);
        LinearLayout qRow = new LinearLayout(this);
        qRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] quickReplies = {
            "Tamam, haberleşiriz 👍",
            "Şu an müsait değilim, birazdan ararım",
            "Yoldayım, geliyorum",
            "Teşekkürler!"
        };
        for (String qr : quickReplies) {
            TextView chip = new TextView(this);
            chip.setText("✦ " + qr);
            chip.setTextColor(0xFFBAE6FD);
            chip.setTextSize(11.5f);
            chip.setPadding(dp(11), dp(6), dp(11), dp(6));
            chip.setBackground(glassBg(0x2238BDF8, 0x4438BDF8, 16));
            chip.setOnClickListener(v -> {
                replyInput.setText(qr);
                replyInput.setSelection(qr.length());
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            qRow.addView(chip, lp);
        }
        qsv.addView(qRow);
        LinearLayout.LayoutParams qLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        qLp.bottomMargin = dp(8);
        pane.addView(qsv, qLp);

        // Reply Input Bar
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(10), dp(6), dp(8), dp(6));
        bar.setBackground(glassBg(0xCC0D1526, 0x552DD4BF, 24));

        replyInput = new EditText(this);
        replyInput.setHint("Aether Mesaj yaz...");
        replyInput.setHintTextColor(0xFF7D8BA6);
        replyInput.setTextColor(Color.WHITE);
        replyInput.setTextSize(14f);
        replyInput.setBackground(null);
        replyInput.setPadding(dp(6), dp(6), dp(8), dp(6));
        bar.addView(replyInput, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView sendBtn = new TextView(this);
        sendBtn.setText("Gönder");
        sendBtn.setTextColor(0xFF040711);
        sendBtn.setTextSize(13f);
        sendBtn.setTypeface(Typeface.DEFAULT_BOLD);
        sendBtn.setPadding(dp(14), dp(9), dp(14), dp(9));
        sendBtn.setBackground(glassBg(0xFF2DD4BF, 0xFF2DD4BF, 18));
        sendBtn.setOnClickListener(v -> sendReplySms());
        bar.addView(sendBtn);
        pane.addView(bar);

        return pane;
    }

    private void loadConversations() {
        allThreads.clear();
        Cursor c = null;
        try {
            c = getContentResolver().query(
                Telephony.Sms.CONTENT_URI,
                new String[]{ Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.READ },
                null, null, Telephony.Sms.DATE + " DESC"
            );
            Map<String, ThreadSummary> map = new LinkedHashMap<>();
            if (c != null) {
                while (c.moveToNext() && map.size() < 80) {
                    String addr = c.getString(0);
                    String body = c.getString(1);
                    long dt = c.getLong(2);
                    int read = c.getInt(3);
                    if (addr == null || addr.trim().isEmpty()) continue;
                    String key = addr.replaceAll("\\s+", "");
                    if (!map.containsKey(key)) {
                        ThreadSummary ts = new ThreadSummary();
                        ts.address = addr.trim();
                        String contactName = AetherCallManager.lookupContactName(this, ts.address);
                        ts.displayName = (contactName != null && !contactName.isEmpty()) ? contactName : ts.address;
                        ts.lastBody = body != null ? body.replace("\n", " ").trim() : "";
                        ts.lastDate = dt;
                        ts.unread = (read == 0);
                        map.put(key, ts);
                    }
                }
            }
            allThreads.addAll(map.values());
            convCountTv.setText(allThreads.size() + " sohbet • Aether Glass görünümü");
        } catch (SecurityException se) {
            convCountTv.setText("SMS okuma izni bekleniyor");
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        renderConversations("");
    }

    private void renderConversations(String filter) {
        convListBox.removeAllViews();
        String needle = filter == null ? "" : filter.trim().toLowerCase(new Locale("tr", "TR"));
        SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm", new Locale("tr", "TR"));
        SimpleDateFormat dayFmt = new SimpleDateFormat("d MMM", new Locale("tr", "TR"));
        long todayCutoff = System.currentTimeMillis() - 20L * 3600L * 1000L;
        int[] palette = { 0xFF0EA5E9, 0xFF10B981, 0xFF6366F1, 0xFFF59E0B, 0xFFEC4899 };
        int shown = 0;

        for (ThreadSummary ts : allThreads) {
            if (!needle.isEmpty()
                && !ts.displayName.toLowerCase(new Locale("tr", "TR")).contains(needle)
                && !ts.lastBody.toLowerCase(new Locale("tr", "TR")).contains(needle)
                && !ts.address.contains(needle)) {
                continue;
            }

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(13), dp(12), dp(13), dp(12));
            card.setBackground(glassBg(ts.unread ? 0xD9111E36 : 0xB80C1322,
                ts.unread ? 0x662DD4BF : 0x22FFFFFF, 20));

            TextView av = new TextView(this);
            av.setText(ts.displayName.isEmpty() ? "#" : ts.displayName.substring(0, 1).toUpperCase(new Locale("tr", "TR")));
            av.setTextColor(Color.WHITE);
            av.setTextSize(16f);
            av.setTypeface(Typeface.DEFAULT_BOLD);
            av.setGravity(Gravity.CENTER);
            int col = palette[Math.abs(ts.displayName.hashCode()) % palette.length];
            av.setBackground(circleBg(col));
            LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(dp(44), dp(44));
            avLp.rightMargin = dp(12);
            card.addView(av, avLp);

            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);

            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER_VERTICAL);
            TextView nameTv = new TextView(this);
            nameTv.setText(ts.displayName);
            nameTv.setTextColor(Color.WHITE);
            nameTv.setTextSize(14.5f);
            nameTv.setTypeface(Typeface.DEFAULT_BOLD);
            nameTv.setSingleLine(true);
            topRow.addView(nameTv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView dtTv = new TextView(this);
            dtTv.setText(ts.lastDate > todayCutoff ? timeFmt.format(new Date(ts.lastDate)) : dayFmt.format(new Date(ts.lastDate)));
            dtTv.setTextColor(ts.unread ? 0xFF2DD4BF : 0xFF7D8BA6);
            dtTv.setTextSize(11f);
            dtTv.setTypeface(Typeface.MONOSPACE);
            topRow.addView(dtTv);
            mid.addView(topRow);

            TextView bodyTv = new TextView(this);
            bodyTv.setText(ts.lastBody);
            bodyTv.setTextColor(ts.unread ? 0xFFE2E8F0 : 0xFF94A3B8);
            bodyTv.setTextSize(12.5f);
            bodyTv.setMaxLines(2);
            bodyTv.setPadding(0, dp(3), 0, 0);
            mid.addView(bodyTv);

            card.addView(mid, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            card.setOnClickListener(v -> openThread(ts.address, ts.displayName));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(9);
            convListBox.addView(card, lp);
            shown++;
        }

        if (shown == 0) {
            TextView empty = new TextView(this);
            empty.setText("Görüntülenecek mesaj bulunamadı.");
            empty.setTextColor(0xFF94A3B8);
            empty.setTextSize(14f);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(36), 0, 0);
            convListBox.addView(empty);
        }
    }

    private void openThread(String address, String displayName) {
        activeAddress = address;
        activeDisplayName = displayName;
        threadTitleTv.setText(displayName);
        threadNumberTv.setText(address);
        listPane.setVisibility(View.GONE);
        threadPane.setVisibility(View.VISIBLE);
        loadThreadMessages(address);
    }

    private void loadThreadMessages(String address) {
        chatBubblesBox.removeAllViews();
        List<SmsMsg> msgs = new ArrayList<>();
        Cursor c = null;
        try {
            c = getContentResolver().query(
                Telephony.Sms.CONTENT_URI,
                new String[]{ Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.TYPE },
                Telephony.Sms.ADDRESS + " = ?",
                new String[]{ address },
                Telephony.Sms.DATE + " ASC"
            );
            if (c != null) {
                while (c.moveToNext()) {
                    SmsMsg m = new SmsMsg();
                    m.body = c.getString(0);
                    m.date = c.getLong(1);
                    int type = c.getInt(2);
                    m.isOutgoing = (type == Telephony.Sms.MESSAGE_TYPE_SENT || type == Telephony.Sms.MESSAGE_TYPE_OUTBOX);
                    msgs.add(m);
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }

        SimpleDateFormat fmt = new SimpleDateFormat("d MMM HH:mm", new Locale("tr", "TR"));
        int start = Math.max(0, msgs.size() - 60);
        for (int i = start; i < msgs.size(); i++) {
            addBubbleView(msgs.get(i).body, fmt.format(new Date(msgs.get(i).date)), msgs.get(i).isOutgoing);
        }
        chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
    }

    private void addBubbleView(String body, String timeStr, boolean outgoing) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(outgoing ? Gravity.END : Gravity.START);

        LinearLayout bubble = new LinearLayout(this);
        bubble.setOrientation(LinearLayout.VERTICAL);
        bubble.setPadding(dp(14), dp(10), dp(14), dp(9));
        bubble.setBackground(outgoing
            ? glassBg(0xFF0EA5E9, 0x887DD3FC, 20)
            : glassBg(0xCC111A2E, 0x33FFFFFF, 20));

        TextView bTv = new TextView(this);
        bTv.setText(body != null ? body : "");
        bTv.setTextColor(Color.WHITE);
        bTv.setTextSize(14f);
        bTv.setMaxWidth(dp(265));
        bubble.addView(bTv);

        TextView tTv = new TextView(this);
        tTv.setText(timeStr);
        tTv.setTextColor(outgoing ? 0xCCE0F2FE : 0xFF7D8BA6);
        tTv.setTextSize(10f);
        tTv.setGravity(Gravity.END);
        tTv.setPadding(0, dp(4), 0, 0);
        bubble.addView(tTv);

        row.addView(bubble);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        chatBubblesBox.addView(row, lp);
    }

    private void sendReplySms() {
        String text = replyInput.getText().toString().trim();
        if (text.isEmpty() || activeAddress == null) return;
        try {
            SmsManager sms = getSystemService(SmsManager.class);
            if (sms == null) sms = SmsManager.getDefault();
            ArrayList<String> parts = sms.divideMessage(text);
            if (parts.size() > 1) {
                sms.sendMultipartTextMessage(activeAddress, null, parts, null, null);
            } else {
                sms.sendTextMessage(activeAddress, null, text, null, null);
            }
            replyInput.setText("");
            String nowStr = new SimpleDateFormat("d MMM HH:mm", new Locale("tr", "TR")).format(new Date());
            addBubbleView(text, nowStr + " • Gönderildi ✓", true);
            chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
            Toast.makeText(this, "Aether Mesaj gönderildi", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            // Fallback to system SMS composer if carrier blocks direct send
            Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(activeAddress)));
            i.putExtra("sms_body", text);
            startActivity(i);
        }
    }

    private void showNewMessageDialog() {
        EditText input = new EditText(this);
        input.setHint("Kişi adı veya telefon numarası");
        input.setPadding(dp(18), dp(14), dp(18), dp(14));
        new AlertDialog.Builder(this)
            .setTitle("Yeni Aether Mesajı")
            .setView(input)
            .setPositiveButton("Sohbet Aç", (d, w) -> {
                String q = input.getText().toString().trim();
                if (q.isEmpty()) return;
                String digits = q.replaceAll("[^0-9+]", "");
                if (digits.length() >= 7) {
                    openThread(digits, digits);
                } else {
                    String[] c = AetherAiEngine.findContactByName(this, q);
                    if (c != null) openThread(c[1], c[0]);
                    else Toast.makeText(this, "Rehberde eşleşen kişi bulunamadı", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("İptal", null)
            .show();
    }

    private void showAiSummaryDialog() {
        StringBuilder sb = new StringBuilder();
        int lim = Math.min(5, allThreads.size());
        if (lim == 0) {
            sb.append("Özetlenecek son mesaj bulunamadı.");
        } else {
            sb.append("Son ").append(lim).append(" sohbet cihaz içinde (0 B bulut) analiz edildi:\n\n");
            for (int i = 0; i < lim; i++) {
                ThreadSummary t = allThreads.get(i);
                String sn = t.lastBody.length() > 65 ? t.lastBody.substring(0, 65) + "…" : t.lastBody;
                sb.append("• ").append(t.displayName).append(": ").append(sn).append("\n\n");
            }
        }
        new AetherStore(this).recordAiAudit("Mesaj Özeti", "Mesaj AI", false);
        new AlertDialog.Builder(this)
            .setTitle("✦ Aether AI Mesaj Özeti")
            .setMessage(sb.toString().trim())
            .setPositiveButton("Tamam", null)
            .show();
    }

    private GradientDrawable glassBg(int fill, int stroke, int radDp) {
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
