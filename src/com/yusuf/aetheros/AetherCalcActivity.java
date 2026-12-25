package com.yusuf.aetheros;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

public class AetherCalcActivity extends Activity {

    private float d;
    private TextView exprTv, displayTv;
    private String current = "0";
    private double stored = 0;
    private String pendingOp = "";
    private boolean resetOnNext = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.d = getResources().getDisplayMetrics().density;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF000000);
        root.setPadding(dp(18), dp(50), dp(18), dp(28));

        TextView top = new TextView(this);
        top.setText("AETHER HESAP MAKİNESİ");
        top.setTextColor(0xFF38BDF8);
        top.setTextSize(11f);
        top.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        root.addView(top);

        LinearLayout displayWrap = new LinearLayout(this);
        displayWrap.setOrientation(LinearLayout.VERTICAL);
        displayWrap.setGravity(Gravity.BOTTOM | Gravity.END);

        exprTv = new TextView(this);
        exprTv.setText("");
        exprTv.setTextColor(0xFF64748B);
        exprTv.setTextSize(18f);
        exprTv.setGravity(Gravity.END);
        displayWrap.addView(exprTv);

        displayTv = new TextView(this);
        displayTv.setText("0");
        displayTv.setTextColor(Color.WHITE);
        displayTv.setTextSize(56f);
        displayTv.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
        displayTv.setGravity(Gravity.END);
        displayTv.setSingleLine(true);
        displayWrap.addView(displayTv);

        root.addView(displayWrap, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        String[][] rows = {
            {"AC", "±", "%", "÷"},
            {"7", "8", "9", "×"},
            {"4", "5", "6", "−"},
            {"1", "2", "3", "+"},
            {"0", ",", "⌫", "="}
        };

        for (String[] r : rows) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rLp.topMargin = dp(10);

            for (int i = 0; i < r.length; i++) {
                String k = r[i];
                int fill;
                int txtCol = Color.WHITE;
                if (i == 3) {
                    fill = 0xFF0EA5E9;
                } else if ("AC".equals(k) || "±".equals(k) || "%".equals(k)) {
                    fill = 0xFF334155;
                } else {
                    fill = 0xFF141B2D;
                }

                TextView btn = new TextView(this);
                btn.setText(k);
                btn.setTextColor(txtCol);
                btn.setTextSize(24f);
                btn.setTypeface(Typeface.DEFAULT_BOLD);
                btn.setGravity(Gravity.CENTER);
                btn.setBackground(circleBg(fill));
                btn.setOnClickListener(v -> onKey(k));

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(74), 1f);
                lp.setMargins(dp(6), 0, dp(6), 0);
                row.addView(btn, lp);
            }
            root.addView(row, rLp);
        }

        setContentView(root);
    }

    private void onKey(String k) {
        if ("AC".equals(k)) {
            current = "0"; stored = 0; pendingOp = ""; resetOnNext = false;
            exprTv.setText("");
        } else if ("⌫".equals(k)) {
            if (current.length() > 1) current = current.substring(0, current.length() - 1);
            else current = "0";
        } else if ("±".equals(k)) {
            if (!"0".equals(current)) {
                current = current.startsWith("-") ? current.substring(1) : "-" + current;
            }
        } else if ("%".equals(k)) {
            double v = parseNum(current) / 100.0;
            current = fmt(v);
        } else if ("+".equals(k) || "−".equals(k) || "×".equals(k) || "÷".equals(k)) {
            stored = parseNum(current);
            pendingOp = k;
            exprTv.setText(fmt(stored) + " " + pendingOp);
            resetOnNext = true;
        } else if ("=".equals(k)) {
            if (!pendingOp.isEmpty()) {
                double b = parseNum(current);
                double res = stored;
                if ("+".equals(pendingOp)) res = stored + b;
                else if ("−".equals(pendingOp)) res = stored - b;
                else if ("×".equals(pendingOp)) res = stored * b;
                else if ("÷".equals(pendingOp)) res = Math.abs(b) > 1e-12 ? stored / b : 0;
                exprTv.setText(fmt(stored) + " " + pendingOp + " " + fmt(b) + " =");
                current = fmt(res);
                pendingOp = "";
                resetOnNext = true;
            }
        } else if (",".equals(k)) {
            if (resetOnNext) { current = "0,"; resetOnNext = false; }
            else if (!current.contains(",")) current += ",";
        } else {
            if (resetOnNext || "0".equals(current)) {
                current = k;
                resetOnNext = false;
            } else if (current.length() < 14) {
                current += k;
            }
        }
        displayTv.setText(current);
    }

    private double parseNum(String s) {
        try { return Double.parseDouble(s.replace(",", ".")); }
        catch (Exception e) { return 0; }
    }

    private String fmt(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-9) return String.format(Locale.US, "%.0f", v);
        return String.format(new Locale("tr", "TR"), "%.4f", v).replaceAll("0+$", "").replaceAll(",$", "");
    }

    private GradientDrawable circleBg(int fill) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(37));
        return g;
    }

    private int dp(int v) { return Math.round(v * d); }
}
