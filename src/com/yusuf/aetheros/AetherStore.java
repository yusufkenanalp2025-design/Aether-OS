package com.yusuf.aetheros;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AetherStore {

    public static final String MAP_GOOGLE_STANDARD = "GOOGLE_STD";
    public static final String MAP_GOOGLE_HYBRID = "GOOGLE_HYBRID";
    public static final String MAP_DARK = "CARTO_DARK";

    public static final String TYPE_FAST = "FAST";
    public static final String TYPE_BALANCED = "BALANCED";
    public static final String TYPE_CINEMATIC = "CINEMATIC";

    private static final String PREFS = "aether_os_store";
    private final SharedPreferences sp;

    public AetherStore(Context context) {
        this.sp = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    // ---- Lockscreen HUD Settings ----
    public boolean isHudEnabled() { return sp.getBoolean("hud_enabled", true); }
    public void setHudEnabled(boolean v) { sp.edit().putBoolean("hud_enabled", v).apply(); }

    public boolean isHudAutoOnLock() { return sp.getBoolean("hud_auto_lock", true); }
    public void setHudAutoOnLock(boolean v) { sp.edit().putBoolean("hud_auto_lock", v).apply(); }

    public boolean isHudOnWake() { return sp.getBoolean("hud_on_wake", true); }
    public void setHudOnWake(boolean v) { sp.edit().putBoolean("hud_on_wake", v).apply(); }

    public boolean isHudMapEnabled() { return sp.getBoolean("hud_map", true); }
    public void setHudMapEnabled(boolean v) { sp.edit().putBoolean("hud_map", v).apply(); }

    public int getHudDurationSec() { return sp.getInt("hud_dur_sec", 0); } // 0 = Sabit Always-On
    public void setHudDurationSec(int sec) { sp.edit().putInt("hud_dur_sec", sec).apply(); }

    public String getHudMapStyle() { return sp.getString("hud_map_style", MAP_GOOGLE_STANDARD); }
    public void setHudMapStyle(String style) { sp.edit().putString("hud_map_style", style).apply(); }

    public String getHudTypeSpeed() { return sp.getString("hud_type_speed", TYPE_BALANCED); }
    public void setHudTypeSpeed(String spd) { sp.edit().putString("hud_type_speed", spd).apply(); }

    // ---- AI Core Settings ----
    public boolean isAiVoiceOutEnabled() { return sp.getBoolean("ai_tts", true); }
    public void setAiVoiceOutEnabled(boolean v) { sp.edit().putBoolean("ai_tts", v).apply(); }

    public boolean isAiPrivacyStrict() { return sp.getBoolean("ai_strict", true); }
    public void setAiPrivacyStrict(boolean v) { sp.edit().putBoolean("ai_strict", v).apply(); }

    public String getCloudApiKey() { return sp.getString("ai_cloud_key", ""); }
    public void setCloudApiKey(String key) { sp.edit().putString("ai_cloud_key", key == null ? "" : key.trim()).apply(); }

    public int getAiLocalQueryCount() { return sp.getInt("ai_local_cnt", 0); }
    public int getAiCloudQueryCount() { return sp.getInt("ai_cloud_cnt", 0); }

    public void recordAiAudit(String query, String mode, boolean sentToCloud) {
        int local = sp.getInt("ai_local_cnt", 0) + (sentToCloud ? 0 : 1);
        int cloud = sp.getInt("ai_cloud_cnt", 0) + (sentToCloud ? 1 : 0);
        try {
            JSONArray arr = new JSONArray(sp.getString("ai_audit_log", "[]"));
            JSONObject item = new JSONObject();
            String ts = new SimpleDateFormat("dd.MM HH:mm:ss", new Locale("tr", "TR")).format(new Date());
            item.put("ts", ts);
            item.put("q", query != null && query.length() > 60 ? query.substring(0, 60) + "…" : query);
            item.put("mode", mode);
            item.put("cloud", sentToCloud);
            JSONArray next = new JSONArray();
            next.put(item);
            for (int i = 0; i < Math.min(arr.length(), 24); i++) next.put(arr.get(i));
            sp.edit()
                .putInt("ai_local_cnt", local)
                .putInt("ai_cloud_cnt", cloud)
                .putString("ai_audit_log", next.toString())
                .apply();
        } catch (Exception ignored) {}
    }

    public List<String> getAuditEntries() {
        List<String> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp.getString("ai_audit_log", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                String tag = o.optBoolean("cloud", false) ? "[BULUT]" : "[YEREL • 0 B]";
                out.add(o.optString("ts") + "  " + tag + "  " + o.optString("q"));
            }
        } catch (Exception ignored) {}
        return out;
    }

    public void clearAuditLog() {
        sp.edit().putString("ai_audit_log", "[]").putInt("ai_local_cnt", 0).putInt("ai_cloud_cnt", 0).apply();
    }

    // ---- On-Device Personal AI Memory / Notes ----
    public static class NoteItem {
        public long id;
        public String title;
        public String body;
        public String dateStr;
    }

    public List<NoteItem> getNotes() {
        List<NoteItem> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp.getString("aether_notes", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                NoteItem n = new NoteItem();
                n.id = o.optLong("id", i + 1L);
                n.title = o.optString("title", "Not");
                n.body = o.optString("body", "");
                n.dateStr = o.optString("date", "");
                list.add(n);
            }
        } catch (Exception ignored) {}
        return list;
    }

    public void addNote(String title, String body) {
        try {
            JSONArray arr = new JSONArray(sp.getString("aether_notes", "[]"));
            JSONObject o = new JSONObject();
            o.put("id", System.currentTimeMillis());
            o.put("title", (title == null || title.trim().isEmpty()) ? "AI Notu" : title.trim());
            o.put("body", body == null ? "" : body.trim());
            o.put("date", new SimpleDateFormat("d MMM HH:mm", new Locale("tr", "TR")).format(new Date()));
            JSONArray next = new JSONArray();
            next.put(o);
            for (int i = 0; i < arr.length(); i++) next.put(arr.get(i));
            sp.edit().putString("aether_notes", next.toString()).apply();
        } catch (Exception ignored) {}
    }

    public void deleteNote(long id) {
        try {
            JSONArray arr = new JSONArray(sp.getString("aether_notes", "[]"));
            JSONArray next = new JSONArray();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                if (o.optLong("id", -1L) != id) next.put(o);
            }
            sp.edit().putString("aether_notes", next.toString()).apply();
        } catch (Exception ignored) {}
    }
}
