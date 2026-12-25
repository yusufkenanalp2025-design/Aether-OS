package com.yusuf.aetheros;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

public class AetherNotesActivity extends Activity {

    private float d;
    private AetherStore store;
    private LinearLayout listBox;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.d = getResources().getDisplayMetrics().density;
        this.store = new AetherStore(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF050811);
        root.setPadding(dp(18), dp(46), dp(18), dp(20));

        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("Aether Notlar");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        hdr.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView addBtn = new TextView(this);
        addBtn.setText("+ Yeni Not");
        addBtn.setTextColor(0xFF040711);
        addBtn.setTextSize(13f);
        addBtn.setTypeface(Typeface.DEFAULT_BOLD);
        addBtn.setPadding(dp(14), dp(8), dp(14), dp(8));
        addBtn.setBackground(cardBg(0xFFFBBF24, 0xFFFBBF24, 16));
        addBtn.setOnClickListener(v -> showNewNoteDialog());
        hdr.addView(addBtn);
        root.addView(hdr);

        TextView sub = new TextView(this);
        sub.setText("Cihaz içi Aether AI Hafızası ile senkronize");
        sub.setTextColor(0xFF94A3B8);
        sub.setTextSize(12f);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = dp(4);
        sLp.bottomMargin = dp(16);
        root.addView(sub, sLp);

        ScrollView sv = new ScrollView(this);
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        sv.addView(listBox);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        renderNotes();
    }

    private void renderNotes() {
        listBox.removeAllViews();
        List<AetherStore.NoteItem> notes = store.getNotes();
        if (notes.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Henüz not yok.\nÜstten '+ Yeni Not' ekleyin veya Aether AI'ya 'Not al: ...' deyin.");
            empty.setTextColor(0xFF94A3B8);
            empty.setTextSize(14f);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(16), dp(48), dp(16), dp(16));
            listBox.addView(empty);
            return;
        }
        for (AetherStore.NoteItem n : notes) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(15), dp(13), dp(15), dp(13));
            card.setBackground(cardBg(0xFF0E1626, 0x33FBBF24, 16));

            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            TextView t = new TextView(this);
            t.setText(n.title);
            t.setTextColor(0xFFFBBF24);
            t.setTextSize(13f);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            top.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView dt = new TextView(this);
            dt.setText(n.dateStr);
            dt.setTextColor(0xFF7D8BA6);
            dt.setTextSize(11f);
            top.addView(dt);
            card.addView(top);

            TextView b = new TextView(this);
            b.setText(n.body);
            b.setTextColor(Color.WHITE);
            b.setTextSize(14.5f);
            b.setPadding(0, dp(6), 0, 0);
            card.addView(b);

            card.setOnLongClickListener(v -> {
                new AlertDialog.Builder(this)
                    .setTitle("Notu Sil")
                    .setMessage("Bu not silinsin mi?")
                    .setPositiveButton("Sil", (d, w) -> {
                        store.deleteNote(n.id);
                        renderNotes();
                    })
                    .setNegativeButton("İptal", null)
                    .show();
                return true;
            });

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(10);
            listBox.addView(card, lp);
        }
    }

    private void showNewNoteDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(8));

        EditText titleIn = new EditText(this);
        titleIn.setHint("Başlık");
        box.addView(titleIn);

        EditText bodyIn = new EditText(this);
        bodyIn.setHint("Notunuzu yazın...");
        bodyIn.setMinLines(3);
        box.addView(bodyIn);

        new AlertDialog.Builder(this)
            .setTitle("Yeni Aether Notu")
            .setView(box)
            .setPositiveButton("Kaydet", (d, w) -> {
                String body = bodyIn.getText().toString().trim();
                if (!body.isEmpty()) {
                    store.addNote(titleIn.getText().toString(), body);
                    renderNotes();
                }
            })
            .setNegativeButton("İptal", null)
            .show();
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
