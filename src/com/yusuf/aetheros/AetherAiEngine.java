package com.yusuf.aetheros;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.provider.AlarmClock;
import android.provider.ContactsContract;
import android.provider.Settings;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AetherAiEngine {

    public static final int ACTION_NONE = 0;
    public static final int ACTION_APPROVE_CALL = 1;
    public static final int ACTION_APPROVE_SMS = 2;
    public static final int ACTION_OPEN_APP = 3;

    public static class AiResponse {
        public String title;
        public String message;
        public String voiceText;
        public String privacyTag;
        public int actionType = ACTION_NONE;
        public String actionLabel;
        public String actionTargetName;
        public String actionTargetValue;
        public String actionExtraText;
    }

    private static boolean torchState = false;

    public static boolean toggleTorch(Context ctx, Boolean forceState) {
        try {
            CameraManager cm = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) return false;
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics cc = cm.getCameraCharacteristics(id);
                Boolean flash = cc.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer facing = cc.get(CameraCharacteristics.LENS_FACING);
                if (Boolean.TRUE.equals(flash) && facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    boolean next = forceState != null ? forceState : !torchState;
                    cm.setTorchMode(id, next);
                    torchState = next;
                    return next;
                }
            }
        } catch (Exception ignored) {}
        return torchState;
    }

    public static boolean isTorchOn() { return torchState; }

    public static AiResponse process(Context ctx, String rawInput) {
        AetherStore store = new AetherStore(ctx);
        String q = rawInput == null ? "" : rawInput.trim();
        String low = q.toLowerCase(new Locale("tr", "TR"));
        AiResponse res = new AiResponse();
        res.privacyTag = "YEREL NPU • 0 B BULUT";

        if (low.isEmpty()) {
            res.title = "Aether AI Hazır";
            res.message = "Sesli veya yazılı bir komut verebilirsiniz. Örn: 'Dolar ne kadar?', 'Ahmet\\'i ara', 'Not al: Yarın toplantı', 'Feneri aç'.";
            res.voiceText = "Aether yapay zeka hazır, sizi dinliyorum.";
            return res;
        }

        // 1. Live Forex / Currency
        if (containsAny(low, "dolar", "euro", "sterlin", "döviz", "doviz", "kur ", "kurlar", "piyasa")) {
            AetherDataManager.HudSnapshot snap = AetherDataManager.getCached(ctx);
            AetherDataManager.refreshFxNow(ctx, null);
            Locale tr = new Locale("tr", "TR");
            if (snap.hasDetailedFx) {
                String uDir = snap.usdChgPct >= 0 ? "yükselişte ▲" : "düşüşte ▼";
                String eDir = snap.eurChgPct >= 0 ? "yükselişte ▲" : "düşüşte ▼";
                String gDir = snap.gbpChgPct >= 0 ? "yükselişte ▲" : "düşüşte ▼";
                res.title = "Canlı Döviz Özeti (" + snap.fxTimeLabel + ")";
                res.message = String.format(tr,
                    "$ USD: ₺%.2f (%s %+.2f%%)\n€ EUR: ₺%.2f (%s %+.2f%%)\n£ GBP: ₺%.2f (%s %+.2f%%)",
                    snap.usdPrice, uDir, snap.usdChgPct,
                    snap.eurPrice, eDir, snap.eurChgPct,
                    snap.gbpPrice, gDir, snap.gbpChgPct);
                res.voiceText = String.format(tr, "Dolar %.2f lira, Euro %.2f lira, Sterlin %.2f lira.",
                    snap.usdPrice, snap.eurPrice, snap.gbpPrice);
            } else {
                res.title = "Canlı Döviz Güncelleniyor";
                res.message = "Anlık kurlar şu an çekiliyor, birkaç saniye sonra tekrar sorun.";
                res.voiceText = res.message;
            }
            store.recordAiAudit(q, "Canlı Piyasa", false);
            return res;
        }

        // 2. Live Weather
        if (containsAny(low, "hava", "sıcaklık", "sicaklik", "yağmur", "yagmur", "derece")) {
            AetherDataManager.HudSnapshot snap = AetherDataManager.getCached(ctx);
            res.title = "Canlı Hava Durumu";
            res.message = snap.locationName + "\n" + snap.weatherText;
            res.voiceText = snap.locationName + " için hava durumu: " + snap.weatherText.replace("•", ",");
            store.recordAiAudit(q, "Hava Durumu", false);
            return res;
        }

        // 3. Location
        if (containsAny(low, "neredeyim", "konumum", "konum ", "hangi şehir", "nerede")) {
            AetherDataManager.HudSnapshot snap = AetherDataManager.getCached(ctx);
            res.title = "Anlık Konumun";
            res.message = snap.locationName + (snap.hasCoords
                ? String.format(Locale.US, "\nKoordinat: %.4f°K, %.4f°D", snap.lat, snap.lon) : "");
            res.voiceText = "Şu an " + snap.locationName + " konumundasınız.";
            store.recordAiAudit(q, "Konum", false);
            return res;
        }

        // 4. Time & Date
        if (containsAny(low, "saat kaç", "saat kac", "tarih ne", "bugün günlerden", "bugun gunlerden")) {
            Date now = new Date();
            Locale tr = new Locale("tr", "TR");
            String hm = new SimpleDateFormat("HH:mm", tr).format(now);
            String dt = new SimpleDateFormat("d MMMM yyyy, EEEE", tr).format(now);
            res.title = "Saat & Tarih";
            res.message = hm + "  •  " + dt;
            res.voiceText = "Saat " + hm + ", tarih " + dt;
            store.recordAiAudit(q, "Zaman", false);
            return res;
        }

        // 5. Battery & Device Health
        if (containsAny(low, "pil", "şarj", "sarj", "batarya")) {
            int pct = 0;
            boolean charging = false;
            try {
                Intent bi = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                if (bi != null) {
                    int lvl = bi.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
                    int sc = bi.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                    int st = bi.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                    pct = Math.round((lvl * 100f) / Math.max(1, sc));
                    charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
                }
            } catch (Exception ignored) {}
            res.title = "Cihaz Güç Durumu";
            res.message = "Pil seviyesi: %" + pct + (charging ? " (Şarj oluyor ⚡)" : " (Pilde çalışıyor)");
            res.voiceText = "Pil seviyeniz yüzde " + pct + (charging ? ", cihaz şarj oluyor." : ".");
            store.recordAiAudit(q, "Donanım", false);
            return res;
        }

        // 6. Torch / Flashlight Hardware Control
        if (containsAny(low, "fener", "el feneri", "ışığı aç", "isigi ac", "ışığı kapat", "isigi kapat")) {
            Boolean force = null;
            if (containsAny(low, "kapat", "söndür", "sondur")) force = false;
            else if (containsAny(low, "aç", "ac", "yak")) force = true;
            boolean state = toggleTorch(ctx, force);
            res.title = "Donanım Eylemi • Fener";
            res.message = state ? "Arka fener açıldı." : "Arka fener kapatıldı.";
            res.voiceText = res.message;
            store.recordAiAudit(q, "Donanım", false);
            return res;
        }

        // 7. Personal On-Device AI Memory (Save Note)
        if (low.startsWith("not al") || low.startsWith("kaydet") || low.startsWith("hatırla") || low.startsWith("hatirla")) {
            String body = q.replaceFirst("(?i)^(not al|kaydet|hatırla|hatirla)[:\\s,-]*", "").trim();
            if (body.isEmpty()) {
                res.title = "AI Hafıza";
                res.message = "Kaydetmemi istediğiniz metni yazın. Örn: 'Not al: Yarın saat 10 toplantı'.";
                res.voiceText = "Ne kaydetmemi istersiniz?";
            } else {
                store.addNote("AI Hafıza Notu", body);
                res.title = "✓ Cihaz İçi AI Hafızaya Kaydedildi";
                res.message = "“" + body + "”\n(Sadece cihazınızda saklanır, buluta gönderilmez.)";
                res.voiceText = "Notunuz cihaz içi hafızaya kaydedildi.";
            }
            store.recordAiAudit(q, "AI Hafıza", false);
            return res;
        }

        // 8. Recall Notes
        if (containsAny(low, "notlarım", "notlarim", "notları oku", "notlari oku", "hafızam", "hafizam")) {
            List<AetherStore.NoteItem> notes = store.getNotes();
            res.title = "Cihaz İçi AI Hafıza (" + notes.size() + " kayıt)";
            if (notes.isEmpty()) {
                res.message = "Henüz kayıtlı notunuz yok. 'Not al: ...' diyerek ekleyebilirsiniz.";
                res.voiceText = "Henüz kayıtlı notunuz yok.";
            } else {
                StringBuilder sb = new StringBuilder();
                int lim = Math.min(5, notes.size());
                for (int i = 0; i < lim; i++) {
                    AetherStore.NoteItem n = notes.get(i);
                    sb.append("• ").append(n.body.isEmpty() ? n.title : n.body)
                      .append(" (").append(n.dateStr).append(")\n");
                }
                res.message = sb.toString().trim();
                res.voiceText = notes.size() + " adet kayıtlı notunuz var. En yenisi: " + notes.get(0).body;
            }
            store.recordAiAudit(q, "AI Hafıza", false);
            return res;
        }

        // 9. Alarm Setup (Real AlarmClock Intent)
        if (containsAny(low, "alarm kur", "alarmı kur", "uyandır", "uyandir")) {
            Matcher m = Pattern.compile("(\\d{1,2})[:.\\s](\\d{2})").matcher(low);
            int h = 8, min = 0;
            boolean found = false;
            if (m.find()) {
                h = Math.min(23, Integer.parseInt(m.group(1)));
                min = Math.min(59, Integer.parseInt(m.group(2)));
                found = true;
            }
            try {
                Intent i = new Intent(AlarmClock.ACTION_SET_ALARM);
                i.putExtra(AlarmClock.EXTRA_HOUR, h);
                i.putExtra(AlarmClock.EXTRA_MINUTES, min);
                i.putExtra(AlarmClock.EXTRA_MESSAGE, "Aether AI Alarmı");
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
                res.title = "✓ Alarm Eylemi";
                res.message = found
                    ? String.format(Locale.US, "%02d:%02d için alarm kurulumu açıldı.", h, min)
                    : "Alarm kurulum ekranı açıldı.";
                res.voiceText = res.message;
            } catch (Exception e) {
                res.title = "Alarm";
                res.message = "Alarm uygulaması başlatılamadı.";
                res.voiceText = res.message;
            }
            store.recordAiAudit(q, "Alarm", false);
            return res;
        }

        // 10. Human-in-the-Loop Contact Call ("Ahmet'i ara", "0532... ara")
        if (low.endsWith(" ara") || low.startsWith("ara ") || low.contains(" arar mısın") || low.contains(" ararmısın")) {
            String target = q
                .replaceAll("(?i)(arar\\s*mısın|ararmısın|ara)$", "")
                .replaceAll("(?i)^ara\\s+", "")
                .replaceAll("(?i)['’](i|ı|u|ü|yi|yı|yu|yü)$", "")
                .trim();
            String digits = target.replaceAll("[^0-9+]", "");
            if (digits.length() >= 7) {
                res.title = "🛡 Onay Gerekli • Telefon Araması";
                res.message = digits + " numarasını Aether Telefon ile aramamı onaylıyor musunuz?";
                res.voiceText = digits + " numarasını aramak için onayınızı bekliyorum.";
                res.actionType = ACTION_APPROVE_CALL;
                res.actionLabel = "✓ Onayla & Ara";
                res.actionTargetName = digits;
                res.actionTargetValue = digits;
                store.recordAiAudit(q, "Arama Onayı", false);
                return res;
            }
            String[] contact = findContactByName(ctx, target);
            if (contact != null) {
                res.title = "🛡 Onay Gerekli • Kişi Araması";
                res.message = "Kişi: " + contact[0] + "\nNumara: " + contact[1] + "\nAramayı başlatmamı onaylıyor musunuz?";
                res.voiceText = contact[0] + " kişisini aramak için onayınızı bekliyorum.";
                res.actionType = ACTION_APPROVE_CALL;
                res.actionLabel = "✓ Onayla & Ara";
                res.actionTargetName = contact[0];
                res.actionTargetValue = contact[1];
            } else {
                res.title = "Kişi Bulunamadı";
                res.message = "Rehberinizde “" + target + "” ile eşleşen bir kişi bulunamadı.";
                res.voiceText = "Rehberde bu isimle eşleşen kişi bulamadım.";
            }
            store.recordAiAudit(q, "Rehber Arama", false);
            return res;
        }

        // 11. Human-in-the-Loop SMS Draft ("Ahmet'e mesaj yaz: Yoldayım")
        if (containsAny(low, "mesaj yaz", "sms gönder", "sms gonder", "mesaj gönder", "mesaj gonder")) {
            String msgBody = "";
            String whoPart = q;
            int colon = q.indexOf(':');
            if (colon > 0) {
                whoPart = q.substring(0, colon);
                msgBody = q.substring(colon + 1).trim();
            }
            String target = whoPart
                .replaceAll("(?i)(mesaj yaz|sms gönder|sms gonder|mesaj gönder|mesaj gonder)", "")
                .replaceAll("(?i)['’]?(e|a|ye|ya)$", "")
                .trim();
            String[] contact = findContactByName(ctx, target);
            if (contact != null) {
                res.title = "🛡 Onay Gerekli • Mesaj Hazırlandı";
                res.message = "Alıcı: " + contact[0] + " (" + contact[1] + ")\nMesaj: “"
                    + (msgBody.isEmpty() ? "(Mesaj ekranında yazılacak)" : msgBody) + "”";
                res.voiceText = contact[0] + " için mesaj taslağı hazır, onayınızı bekliyorum.";
                res.actionType = ACTION_APPROVE_SMS;
                res.actionLabel = "✓ Onayla & Mesaj Aç";
                res.actionTargetName = contact[0];
                res.actionTargetValue = contact[1];
                res.actionExtraText = msgBody;
            } else {
                res.title = "Mesaj Alıcısı Bulunamadı";
                res.message = "Rehberde “" + target + "” bulunamadı. Örn: 'Ahmet'e mesaj yaz: Yoldayım'.";
                res.voiceText = "Mesaj göndereceğim kişiyi rehberde bulamadım.";
            }
            store.recordAiAudit(q, "Mesaj Onayı", false);
            return res;
        }

        // 12. Open Built-in Aether Apps or Any Installed App
        if (low.endsWith(" aç") || low.endsWith(" ac") || low.startsWith("aç ") || low.startsWith("ac ")) {
            String appQuery = low
                .replaceAll("(aç|ac)$", "")
                .replaceAll("^(aç|ac)\\s+", "")
                .replaceAll("(uygulamasını|uygulamasini|ekranını|ekranini)$", "")
                .trim();

            if (containsAny(appQuery, "kilit", "hud")) {
                Intent i = new Intent(ctx, AetherLockHudActivity.class);
                i.putExtra(AetherLockHudActivity.EXTRA_IS_PREVIEW, true);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
                res.title = "✓ Kilit Ekranı HUD Açıldı";
                res.message = "Aether OS canlı kilit ekranı gösteriliyor.";
                res.voiceText = "Kilit ekranı açılıyor.";
                store.recordAiAudit(q, "Sistem Eylemi", false);
                return res;
            }
            if (containsAny(appQuery, "rehber", "kişiler", "kisiler")) {
                ctx.startActivity(new Intent(ctx, AetherContactsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                res.title = "✓ Aether Kişiler Açıldı";
                res.message = "Yeni rehber arayüzü başlatıldı.";
                res.voiceText = "Kişiler açılıyor.";
                store.recordAiAudit(q, "Sistem Eylemi", false);
                return res;
            }
            if (containsAny(appQuery, "telefon", "arama")) {
                ctx.startActivity(new Intent(ctx, AetherDialerActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                res.title = "✓ Aether Telefon Açıldı";
                res.message = "Yeni telefon ve arama ekranı başlatıldı.";
                res.voiceText = "Telefon açılıyor.";
                store.recordAiAudit(q, "Sistem Eylemi", false);
                return res;
            }
            if (containsAny(appQuery, "mesaj", "sms")) {
                ctx.startActivity(new Intent(ctx, AetherMessagesActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                res.title = "✓ Aether Mesajlar Açıldı";
                res.message = "Yeni Aether Mesajlar arayüzü başlatıldı.";
                res.voiceText = "Mesajlar açılıyor.";
                store.recordAiAudit(q, "Sistem Eylemi", false);
                return res;
            }
            if (containsAny(appQuery, "saat", "kronometre")) {
                ctx.startActivity(new Intent(ctx, AetherClockActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                res.title = "✓ Aether Saat Açıldı";
                res.message = "Yeni Aether Saat ekranı başlatıldı.";
                res.voiceText = "Saat açılıyor.";
                store.recordAiAudit(q, "Sistem Eylemi", false);
                return res;
            }
            if (containsAny(appQuery, "hesap", "makine")) {
                ctx.startActivity(new Intent(ctx, AetherCalcActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                res.title = "✓ Aether Hesap Makinesi Açıldı";
                res.message = "Hesap makinesi başlatıldı.";
                res.voiceText = "Hesap makinesi açılıyor.";
                store.recordAiAudit(q, "Sistem Eylemi", false);
                return res;
            }
            if (containsAny(appQuery, "not")) {
                ctx.startActivity(new Intent(ctx, AetherNotesActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                res.title = "✓ Aether Notlar Açıldı";
                res.message = "Notlar uygulaması başlatıldı.";
                res.voiceText = "Notlar açılıyor.";
                store.recordAiAudit(q, "Sistem Eylemi", false);
                return res;
            }
            if (containsAny(appQuery, "wi-fi", "wifi")) {
                ctx.startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                res.title = "✓ Wi-Fi Ayarları Açıldı";
                res.message = "Kayıtlı Wi-Fi ağlarınız güvenle korundu.";
                res.voiceText = "Wi-Fi ayarları açılıyor.";
                store.recordAiAudit(q, "Sistem Eylemi", false);
                return res;
            }
            if (containsAny(appQuery, "ayar")) {
                ctx.startActivity(new Intent(ctx, AetherSettingsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                res.title = "✓ Aether Ayarlar Açıldı";
                res.message = "Sistem ayarları açılıyor.";
                res.voiceText = "Ayarlar açılıyor.";
                store.recordAiAudit(q, "Sistem Eylemi", false);
                return res;
            }

            // Search all installed apps on phone
            String[] foundApp = findInstalledApp(ctx, appQuery);
            if (foundApp != null) {
                Intent launch = ctx.getPackageManager().getLaunchIntentForPackage(foundApp[1]);
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    ctx.startActivity(launch);
                    res.title = "✓ Uygulama Başlatıldı";
                    res.message = foundApp[0] + " açılıyor.";
                    res.voiceText = foundApp[0] + " açılıyor.";
                    store.recordAiAudit(q, "Uygulama", false);
                    return res;
                }
            }
        }

        // 13. Math Expression Evaluation
        Double mathRes = tryEvaluateMath(low);
        if (mathRes != null) {
            Locale tr = new Locale("tr", "TR");
            String formatted = (Math.abs(mathRes - Math.rint(mathRes)) < 1e-9)
                ? String.format(tr, "%.0f", mathRes)
                : String.format(tr, "%.2f", mathRes);
            res.title = "Aether Anlık Hesaplama";
            res.message = "Sonuç: " + formatted;
            res.voiceText = "Sonuç " + formatted;
            store.recordAiAudit(q, "Hesaplama", false);
            return res;
        }

        // 14. Contact number lookup fallback
        if (containsAny(low, "numarası", "numarasi", "telefonu")) {
            String target = q.replaceAll("(?i)(numarası|numarasi|telefonu|ne|kaç|kac|\\?)", "")
                .replaceAll("(?i)['’]?(in|ın|un|ün|nin|nın)$", "").trim();
            String[] c = findContactByName(ctx, target);
            if (c != null) {
                res.title = "Rehber Bilgisi";
                res.message = c[0] + "\n" + c[1];
                res.voiceText = c[0] + " numarası bulundu.";
                res.actionType = ACTION_APPROVE_CALL;
                res.actionLabel = "✓ Ara";
                res.actionTargetName = c[0];
                res.actionTargetValue = c[1];
                store.recordAiAudit(q, "Rehber", false);
                return res;
            }
        }

        // 15. Smart Conversational Offline Reply
        res.title = "Aether Yerel AI Çekirdeği";
        res.message = "Bunu cihaz içi gizli modda (0 B bulut) işledim. Şu an yapabileceklerim:\n"
            + "• Canlı bilgi: 'Dolar ne kadar?', 'Hava nasıl?', 'Neredeyim?', 'Pil kaç?'\n"
            + "• Güvenli iletişim: 'Ahmet\\'i ara', 'Ahmet\\'e mesaj yaz: Yoldayım'\n"
            + "• Cihaz kontrolü: 'Feneri aç', 'Alarm kur 07:30', 'WhatsApp aç'\n"
            + "• Kişisel hafıza: 'Not al: Yarın toplantı', 'Notlarımı oku'\n"
            + "• Hesaplama: '4500 * 51.2'";
        res.voiceText = "Komutunuzu cihaz içi gizli modda işledim. Arama, mesaj, döviz, hava durumu, fener, alarm veya not için doğrudan söyleyebilirsiniz.";
        store.recordAiAudit(q, "Yerel Asistan", false);
        return res;
    }

    public static String[] findContactByName(Context ctx, String query) {
        if (query == null || query.trim().length() < 2) return null;
        String needle = query.trim().toLowerCase(new Locale("tr", "TR"));
        Cursor c = null;
        try {
            c = ctx.getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                },
                null, null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
            );
            if (c != null) {
                while (c.moveToNext()) {
                    String name = c.getString(0);
                    String num = c.getString(1);
                    if (name != null && num != null && name.toLowerCase(new Locale("tr", "TR")).contains(needle)) {
                        return new String[]{ name, num };
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return null;
    }

    public static String[] findInstalledApp(Context ctx, String query) {
        if (query == null || query.trim().isEmpty()) return null;
        String needle = query.trim().toLowerCase(new Locale("tr", "TR"));
        try {
            PackageManager pm = ctx.getPackageManager();
            Intent main = new Intent(Intent.ACTION_MAIN, null);
            main.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> apps = pm.queryIntentActivities(main, 0);
            for (ResolveInfo ri : apps) {
                CharSequence lbl = ri.loadLabel(pm);
                if (lbl != null && lbl.toString().toLowerCase(new Locale("tr", "TR")).contains(needle)) {
                    return new String[]{ lbl.toString(), ri.activityInfo.packageName };
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static boolean containsAny(String src, String... keys) {
        for (String k : keys) {
            if (src.contains(k)) return true;
        }
        return false;
    }

    private static Double tryEvaluateMath(String raw) {
        String s = raw.replace("çarpı", "*").replace("carpi", "*")
            .replace("artı", "+").replace("arti", "+")
            .replace("eksi", "-").replace("bölü", "/").replace("bolu", "/")
            .replace("x", "*").replace(",", ".");
        Matcher m = Pattern.compile("(-?\\d+(?:\\.\\d+)?)\\s*([+\\-*/])\\s*(-?\\d+(?:\\.\\d+)?)").matcher(s);
        if (!m.find()) return null;
        try {
            double a = Double.parseDouble(m.group(1));
            String op = m.group(2);
            double b = Double.parseDouble(m.group(3));
            switch (op) {
                case "+": return a + b;
                case "-": return a - b;
                case "*": return a * b;
                case "/": return Math.abs(b) > 1e-12 ? a / b : null;
            }
        } catch (Exception ignored) {}
        return null;
    }
}
