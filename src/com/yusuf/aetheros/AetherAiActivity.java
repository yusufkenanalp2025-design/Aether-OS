package com.yusuf.aetheros;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Locale;

public class AetherAiActivity extends Activity {

    private static final int REQ_VOICE = 7101;

    private float d;
    private ScrollView chatScroll;
    private LinearLayout chatFeed;
    private EditText promptInput;
    private TextToSpeech tts;
    private boolean ttsReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.d = getResources().getDisplayMetrics().density;

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int r = tts.setLanguage(new Locale("tr", "TR"));
                ttsReady = (r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED);
            }
        });

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{ 0xFF061022, 0xFF040711, 0xFF09071A }
        );
        root.setBackground(bg);
        root.setPadding(dp(16), dp(46), dp(16), dp(16));

        // Header
        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText("✦  Aether AI Beyni");
        title.setTextColor(Color.WHITE);
        title.setTextSize(21f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        titleCol.addView(title);

        TextView sub = new TextView(this);
        sub.setText("CİHAZ İÇİ EYLEM KATMANI  •  0 B BULUT VERİSİ");
        sub.setTextColor(0xFF00E676);
        sub.setTextSize(10.5f);
        sub.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        titleCol.addView(sub);

        hdr.addView(titleCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView close = new TextView(this);
        close.setText("Kapat ✕");
        close.setTextColor(0xFF38BDF8);
        close.setTextSize(13.5f);
        close.setTypeface(Typeface.DEFAULT_BOLD);
        close.setOnClickListener(v -> finish());
        hdr.addView(close);
        root.addView(hdr);

        // Chat Feed
        chatScroll = new ScrollView(this);
        chatFeed = new LinearLayout(this);
        chatFeed.setOrientation(LinearLayout.VERTICAL);
        chatFeed.setPadding(0, dp(16), 0, dp(12));
        chatScroll.addView(chatFeed);
        root.addView(chatScroll, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // Quick AI Action Chips
        HorizontalScrollView chipsScroll = new HorizontalScrollView(this);
        chipsScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chipsRow = new LinearLayout(this);
        chipsRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] chips = {
            "Dolar ne kadar?",
            "Hava nasıl?",
            "Neredeyim?",
            "Pil durumu",
            "Feneri aç",
            "Notlarımı oku",
            "Kilit HUD aç"
        };
        for (String chip : chips) {
            TextView c = new TextView(this);
            c.setText(chip);
            c.setTextColor(0xFFBAE6FD);
            c.setTextSize(12f);
            c.setPadding(dp(12), dp(7), dp(12), dp(7));
            c.setBackground(cardBg(0x2238BDF8, 0x5538BDF8, 18));
            c.setOnClickListener(v -> submitPrompt(chip));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            chipsRow.addView(c, lp);
        }
        chipsScroll.addView(chipsRow);
        LinearLayout.LayoutParams csLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        csLp.bottomMargin = dp(10);
        root.addView(chipsScroll, csLp);

        // Bottom Voice + Text Input Bar
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(8), dp(6), dp(8), dp(6));
        bar.setBackground(cardBg(0xFF0E1627, 0x5538BDF8, 24));

        TextView micBtn = new TextView(this);
        micBtn.setText("🎙");
        micBtn.setTextSize(19f);
        micBtn.setGravity(Gravity.CENTER);
        micBtn.setBackground(circleBg(0x3338BDF8));
        micBtn.setOnClickListener(v -> startVoiceInput());
        bar.addView(micBtn, new LinearLayout.LayoutParams(dp(42), dp(42)));

        promptInput = new EditText(this);
        promptInput.setHint("Aether AI'ya yaz veya konuş...");
        promptInput.setHintTextColor(0xFF7D8BA6);
        promptInput.setTextColor(Color.WHITE);
        promptInput.setTextSize(14f);
        promptInput.setBackground(null);
        promptInput.setPadding(dp(10), dp(6), dp(10), dp(6));
        bar.addView(promptInput, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView sendBtn = new TextView(this);
        sendBtn.setText("Gönder");
        sendBtn.setTextColor(0xFF040711);
        sendBtn.setTextSize(13f);
        sendBtn.setTypeface(Typeface.DEFAULT_BOLD);
        sendBtn.setGravity(Gravity.CENTER);
        sendBtn.setPadding(dp(14), dp(9), dp(14), dp(9));
        sendBtn.setBackground(cardBg(0xFF38BDF8, 0xFF38BDF8, 18));
        sendBtn.setOnClickListener(v -> {
            String txt = promptInput.getText().toString().trim();
            if (!txt.isEmpty()) {
                promptInput.setText("");
                submitPrompt(txt);
            }
        });
        bar.addView(sendBtn);
        root.addView(bar);

        setContentView(root);

        // Welcome card
        AetherAiEngine.AiResponse welcome = new AetherAiEngine.AiResponse();
        welcome.title = "Aether OS 1.0 Yapay Zeka Çekirdeği Aktif";
        welcome.privacyTag = "YEREL NPU • %100 GİZLİ";
        welcome.message = "Tüm temel işlemler cihaz içinde işlenir. Canlı döviz, hava durumu, rehberden arama, mesaj taslağı, fener, alarm, hesaplama, notlar ve uygulama açma için konuşabilir veya yazabilirsiniz.";
        addAiCard(welcome);

        if (getIntent() != null && getIntent().hasExtra("prompt")) {
            String p = getIntent().getStringExtra("prompt");
            if (p != null && !p.trim().isEmpty()) submitPrompt(p.trim());
        }
    }

    private void submitPrompt(String text) {
        addUserBubble(text);
        AetherAiEngine.AiResponse res = AetherAiEngine.process(this, text);
        addAiCard(res);

        if (new AetherStore(this).isAiVoiceOutEnabled() && ttsReady && res.voiceText != null) {
            tts.speak(res.voiceText, TextToSpeech.QUEUE_FLUSH, null, "aether_ai");
        }
        chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
    }

    private void addUserBubble(String text) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.HORIZONTAL);
        wrap.setGravity(Gravity.END);

        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(14f);
        tv.setPadding(dp(14), dp(10), dp(14), dp(10));
        tv.setBackground(cardBg(0x3838BDF8, 0x8838BDF8, 18));
        wrap.addView(tv);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        chatFeed.addView(wrap, lp);
    }

    private void addAiCard(AetherAiEngine.AiResponse res) {
        boolean needsApproval = (res.actionType == AetherAiEngine.ACTION_APPROVE_CALL
            || res.actionType == AetherAiEngine.ACTION_APPROVE_SMS);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(13), dp(14), dp(13));
        card.setBackground(cardBg(
            needsApproval ? 0x26F59E0B : 0xFF0E1626,
            needsApproval ? 0x99F59E0B : 0x4438BDF8,
            18
        ));

        TextView tag = new TextView(this);
        tag.setText(res.privacyTag != null ? res.privacyTag : "YEREL AI");
        tag.setTextColor(needsApproval ? 0xFFFBBF24 : 0xFF00E676);
        tag.setTextSize(10f);
        tag.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        card.addView(tag);

        TextView title = new TextView(this);
        title.setText(res.title);
        title.setTextColor(Color.WHITE);
        title.setTextSize(15f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tLp.topMargin = dp(3);
        card.addView(title, tLp);

        TextView msg = new TextView(this);
        msg.setText(res.message);
        msg.setTextColor(0xFFDCE6FF);
        msg.setTextSize(13.5f);
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mLp.topMargin = dp(5);
        card.addView(msg, mLp);

        if (needsApproval) {
            LinearLayout btnRow = new LinearLayout(this);
            btnRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            bLp.topMargin = dp(12);

            TextView okBtn = new TextView(this);
            okBtn.setText(res.actionLabel != null ? res.actionLabel : "✓ Onayla");
            okBtn.setTextColor(0xFF040711);
            okBtn.setTextSize(13f);
            okBtn.setTypeface(Typeface.DEFAULT_BOLD);
            okBtn.setGravity(Gravity.CENTER);
            okBtn.setPadding(dp(14), dp(10), dp(14), dp(10));
            okBtn.setBackground(cardBg(0xFF00E676, 0xFF00E676, 14));
            okBtn.setOnClickListener(v -> {
                executeApprovedAction(res);
                btnRow.setVisibility(View.GONE);
                tag.setText("✓ KULLANICI ONAYIYLA UYGULANDI");
                tag.setTextColor(0xFF00E676);
            });

            TextView cancelBtn = new TextView(this);
            cancelBtn.setText("İptal");
            cancelBtn.setTextColor(0xFFE2E8F0);
            cancelBtn.setTextSize(13f);
            cancelBtn.setGravity(Gravity.CENTER);
            cancelBtn.setPadding(dp(16), dp(10), dp(16), dp(10));
            cancelBtn.setBackground(cardBg(0x22FFFFFF, 0x44FFFFFF, 14));
            cancelBtn.setOnClickListener(v -> {
                btnRow.setVisibility(View.GONE);
                tag.setText("✕ İPTAL EDİLDİ");
                tag.setTextColor(0xFFFF3B5C);
            });

            LinearLayout.LayoutParams okLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            okLp.rightMargin = dp(8);
            btnRow.addView(okBtn, okLp);
            btnRow.addView(cancelBtn);
            card.addView(btnRow, bLp);
        }

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        chatFeed.addView(card, lp);
    }

    private void executeApprovedAction(AetherAiEngine.AiResponse res) {
        if (res.actionType == AetherAiEngine.ACTION_APPROVE_CALL && res.actionTargetValue != null) {
            try {
                startActivity(new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(res.actionTargetValue))));
            } catch (SecurityException se) {
                startActivity(new Intent(this, AetherDialerActivity.class).putExtra("prefill", res.actionTargetValue));
            }
        } else if (res.actionType == AetherAiEngine.ACTION_APPROVE_SMS && res.actionTargetValue != null) {
            Intent i = new Intent(this, AetherMessagesActivity.class);
            i.putExtra("address", res.actionTargetValue);
            i.putExtra("name", res.actionTargetName);
            if (res.actionExtraText != null && !res.actionExtraText.isEmpty()) {
                i.putExtra("body", res.actionExtraText);
            }
            startActivity(i);
        }
    }

    private void startVoiceInput() {
        try {
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR");
            i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Aether AI sizi dinliyor...");
            startActivityForResult(i, REQ_VOICE);
        } catch (Exception e) {
            Toast.makeText(this, "Sesli giriş servisi bulunamadı, yazarak sorabilirsiniz", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_VOICE && resultCode == RESULT_OK && data != null) {
            ArrayList<String> matches = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (matches != null && !matches.isEmpty()) {
                submitPrompt(matches.get(0));
            }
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

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }

    private int dp(int v) { return Math.round(v * d); }
}
