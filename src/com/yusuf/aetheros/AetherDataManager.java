package com.yusuf.aetheros;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class AetherDataManager {

    private static final String PREFS = "aether_hud_cache";
    private static final String MAP_FILE = "aether_last_map.png";
    private static final ExecutorService executor = Executors.newSingleThreadExecutor();
    private static final ExecutorService fxExecutor = Executors.newSingleThreadExecutor();
    private static final AtomicBoolean refreshing = new AtomicBoolean(false);
    private static final AtomicBoolean fxRefreshing = new AtomicBoolean(false);
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    private static LocationManager liveLm;
    private static LocationListener liveLocListener;
    private static Runnable periodicSyncTask;
    private static Runnable liveFxTask;
    private static Runnable activeCallback;
    private static Context liveAppCtx;

    public static class HudSnapshot {
        public String locationName;
        public String weatherText;
        public String currencyText;
        public String fxTimeLabel;
        public double usdPrice, usdChgPct;
        public double eurPrice, eurChgPct;
        public double gbpPrice, gbpChgPct;
        public boolean hasDetailedFx;
        public String syncTimeLabel;
        public double lat;
        public double lon;
        public boolean hasCoords;
        public long updatedAtMs;
        public float pinRelX;
        public float pinRelY;
    }

    public static HudSnapshot getCached(Context context) {
        SharedPreferences sp = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        HudSnapshot s = new HudSnapshot();
        s.locationName = sp.getString("loc_name", "Konum alınıyor...");
        s.weatherText = sp.getString("weather", "Hava durumu güncelleniyor...");
        s.currencyText = sp.getString("currency", "USD —  •  EUR —  •  GBP —");
        s.fxTimeLabel = sp.getString("fx_hms", "--:--:--");
        s.usdPrice = Double.longBitsToDouble(sp.getLong("usd_p", Double.doubleToLongBits(0.0)));
        s.usdChgPct = Double.longBitsToDouble(sp.getLong("usd_c", Double.doubleToLongBits(0.0)));
        s.eurPrice = Double.longBitsToDouble(sp.getLong("eur_p", Double.doubleToLongBits(0.0)));
        s.eurChgPct = Double.longBitsToDouble(sp.getLong("eur_c", Double.doubleToLongBits(0.0)));
        s.gbpPrice = Double.longBitsToDouble(sp.getLong("gbp_p", Double.doubleToLongBits(0.0)));
        s.gbpChgPct = Double.longBitsToDouble(sp.getLong("gbp_c", Double.doubleToLongBits(0.0)));
        s.hasDetailedFx = sp.getBoolean("has_det_fx", false);
        s.syncTimeLabel = sp.getString("sync_hm", "--:--");
        s.lat = Double.longBitsToDouble(sp.getLong("lat", Double.doubleToLongBits(0.0)));
        s.lon = Double.longBitsToDouble(sp.getLong("lon", Double.doubleToLongBits(0.0)));
        s.hasCoords = sp.getBoolean("has_coords", false);
        s.updatedAtMs = sp.getLong("updated_at", 0L);
        s.pinRelX = sp.getFloat("pin_x", 0.5f);
        s.pinRelY = sp.getFloat("pin_y", 0.5f);
        return s;
    }

    public static Bitmap loadCachedMap(Context context) {
        try {
            File f = new File(context.getApplicationContext().getFilesDir(), MAP_FILE);
            if (f.exists() && f.length() > 100) {
                return BitmapFactory.decodeFile(f.getAbsolutePath());
            }
        } catch (Exception ignored) {}
        return null;
    }

    public static void startLiveSync(Context context, Runnable onUpdated) {
        stopLiveSync();
        liveAppCtx = context.getApplicationContext();
        activeCallback = onUpdated;

        refreshFxNow(liveAppCtx, () -> {
            Runnable cb = activeCallback;
            if (cb != null) mainHandler.post(cb);
        });
        refreshIfStale(liveAppCtx, () -> {
            Runnable cb = activeCallback;
            if (cb != null) mainHandler.post(cb);
        });

        try {
            liveLm = (LocationManager) liveAppCtx.getSystemService(Context.LOCATION_SERVICE);
            if (liveLm != null) {
                liveLocListener = new LocationListener() {
                    @Override
                    public void onLocationChanged(Location location) {
                        if (location == null || liveAppCtx == null) return;
                        syncForLocation(liveAppCtx, location.getLatitude(), location.getLongitude(), () -> {
                            Runnable cb = activeCallback;
                            if (cb != null) mainHandler.post(cb);
                        });
                    }
                    @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
                    @Override public void onProviderEnabled(String provider) {}
                    @Override public void onProviderDisabled(String provider) {}
                };

                if (Build.VERSION.SDK_INT >= 31 && liveLm.isProviderEnabled(LocationManager.FUSED_PROVIDER)) {
                    try {
                        liveLm.requestLocationUpdates(LocationManager.FUSED_PROVIDER, 12000L, 25f, liveLocListener, Looper.getMainLooper());
                    } catch (SecurityException | IllegalArgumentException ignored) {}
                }
                if (liveLm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    try {
                        liveLm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 15000L, 25f, liveLocListener, Looper.getMainLooper());
                    } catch (SecurityException | IllegalArgumentException ignored) {}
                }
                if (liveLm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    try {
                        liveLm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 20000L, 40f, liveLocListener, Looper.getMainLooper());
                    } catch (SecurityException | IllegalArgumentException ignored) {}
                }
            }
        } catch (Exception ignored) {}

        // Dedicated real-time FX ticker every 10 seconds
        liveFxTask = new Runnable() {
            @Override
            public void run() {
                if (liveAppCtx == null) return;
                refreshFxNow(liveAppCtx, () -> {
                    Runnable cb = activeCallback;
                    if (cb != null) mainHandler.post(cb);
                });
                mainHandler.postDelayed(this, 10000L);
            }
        };
        mainHandler.postDelayed(liveFxTask, 10000L);

        // Periodic 5-minute refresh for Weather + Location
        periodicSyncTask = new Runnable() {
            @Override
            public void run() {
                if (liveAppCtx == null) return;
                refreshNow(liveAppCtx, () -> {
                    Runnable cb = activeCallback;
                    if (cb != null) mainHandler.post(cb);
                });
                mainHandler.postDelayed(this, 5 * 60 * 1000L);
            }
        };
        mainHandler.postDelayed(periodicSyncTask, 5 * 60 * 1000L);
    }

    public static void stopLiveSync() {
        activeCallback = null;
        if (liveFxTask != null) {
            mainHandler.removeCallbacks(liveFxTask);
            liveFxTask = null;
        }
        if (periodicSyncTask != null) {
            mainHandler.removeCallbacks(periodicSyncTask);
            periodicSyncTask = null;
        }
        if (liveLm != null && liveLocListener != null) {
            try { liveLm.removeUpdates(liveLocListener); } catch (Exception ignored) {}
        }
        liveLocListener = null;
        liveLm = null;
        liveAppCtx = null;
    }

    public static void refreshIfStale(Context context, Runnable onDone) {
        HudSnapshot snap = getCached(context);
        SharedPreferences sp = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String desiredStyle = new AetherStore(context).getHudMapStyle();
        String cachedStyle = sp.getString("map_style_cached", "");
        long ageMs = System.currentTimeMillis() - snap.updatedAtMs;
        if (!snap.hasCoords || ageMs > 5 * 60 * 1000L || loadCachedMap(context) == null || !desiredStyle.equals(cachedStyle)) {
            refreshNow(context, onDone);
        }
    }

    public static void refreshFxNow(Context context, Runnable onDone) {
        if (!fxRefreshing.compareAndSet(false, true)) return;
        final Context appCtx = context.getApplicationContext();
        fxExecutor.execute(() -> {
            try {
                SharedPreferences sp = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
                SharedPreferences.Editor ed = sp.edit();
                if (fetchAndStoreRealTimeForex(ed)) {
                    ed.apply();
                }
            } catch (Exception ignored) {
            } finally {
                fxRefreshing.set(false);
                if (onDone != null) {
                    try { onDone.run(); } catch (Exception ignored) {}
                }
            }
        });
    }

    private static boolean fetchAndStoreRealTimeForex(SharedPreferences.Editor ed) {
        try {
            double[] usd = fetchYahooSpot("TRY=X");
            double[] eur = fetchYahooSpot("EURTRY=X");
            double[] gbp = fetchYahooSpot("GBPTRY=X");
            if (usd != null && eur != null && gbp != null) {
                Locale tr = new Locale("tr", "TR");
                String usdArrow = usd[1] >= 0 ? "▲" : "▼";
                String eurArrow = eur[1] >= 0 ? "▲" : "▼";
                String gbpArrow = gbp[1] >= 0 ? "▲" : "▼";
                String line = String.format(tr,
                    "$ ₺%.2f%s  •  € ₺%.2f%s  •  £ ₺%.2f%s",
                    usd[0], usdArrow, eur[0], eurArrow, gbp[0], gbpArrow);
                String hms = new SimpleDateFormat("HH:mm:ss", tr).format(new Date());
                ed.putString("currency", line);
                ed.putString("fx_hms", hms);
                ed.putLong("usd_p", Double.doubleToLongBits(usd[0]));
                ed.putLong("usd_c", Double.doubleToLongBits(usd[2]));
                ed.putLong("eur_p", Double.doubleToLongBits(eur[0]));
                ed.putLong("eur_c", Double.doubleToLongBits(eur[2]));
                ed.putLong("gbp_p", Double.doubleToLongBits(gbp[0]));
                ed.putLong("gbp_c", Double.doubleToLongBits(gbp[2]));
                ed.putBoolean("has_det_fx", true);
                ed.putLong("fx_at", System.currentTimeMillis());
                return true;
            }
        } catch (Exception ignored) {}

        try {
            String fxRaw = httpGet("https://open.er-api.com/v6/latest/TRY");
            if (fxRaw != null) {
                JSONObject root = new JSONObject(fxRaw);
                JSONObject rates = root.optJSONObject("rates");
                if (rates != null) {
                    double usdInv = rates.optDouble("USD", 0);
                    double eurInv = rates.optDouble("EUR", 0);
                    double gbpInv = rates.optDouble("GBP", 0);
                    if (usdInv > 0 && eurInv > 0 && gbpInv > 0) {
                        double u = 1.0 / usdInv, e = 1.0 / eurInv, g = 1.0 / gbpInv;
                        Locale tr = new Locale("tr", "TR");
                        String line = String.format(tr, "$ ₺%.2f  •  € ₺%.2f  •  £ ₺%.2f", u, e, g);
                        String hms = new SimpleDateFormat("HH:mm:ss", tr).format(new Date());
                        ed.putString("currency", line);
                        ed.putString("fx_hms", hms);
                        ed.putLong("usd_p", Double.doubleToLongBits(u));
                        ed.putLong("usd_c", Double.doubleToLongBits(0.0));
                        ed.putLong("eur_p", Double.doubleToLongBits(e));
                        ed.putLong("eur_c", Double.doubleToLongBits(0.0));
                        ed.putLong("gbp_p", Double.doubleToLongBits(g));
                        ed.putLong("gbp_c", Double.doubleToLongBits(0.0));
                        ed.putBoolean("has_det_fx", true);
                        ed.putLong("fx_at", System.currentTimeMillis());
                        return true;
                    }
                }
            }
        } catch (Exception ignored) {}
        return false;
    }

    private static double[] fetchYahooSpot(String symbol) {
        String url = "https://query1.finance.yahoo.com/v8/finance/chart/" + symbol + "?interval=1d&range=1d";
        String raw = httpGet(url);
        if (raw == null) return null;
        try {
            JSONObject meta = new JSONObject(raw)
                .getJSONObject("chart")
                .getJSONArray("result")
                .getJSONObject(0)
                .getJSONObject("meta");
            double price = meta.optDouble("regularMarketPrice", 0);
            double prev = meta.optDouble("chartPreviousClose", price);
            if (price <= 0) return null;
            double diff = price - prev;
            double pct = prev > 0 ? (diff / prev) * 100.0 : 0.0;
            return new double[]{ price, diff, pct };
        } catch (Exception e) {
            return null;
        }
    }

    public static void refreshNow(Context context, Runnable onDone) {
        syncInternal(context, false, 0.0, 0.0, onDone);
    }

    public static void syncForLocation(Context context, double lat, double lon, Runnable onDone) {
        syncInternal(context, true, lat, lon, onDone);
    }

    private static void syncInternal(Context context, boolean forcedCoords, double forcedLat, double forcedLon, Runnable onDone) {
        if (!refreshing.compareAndSet(false, true)) return;
        final Context appCtx = context.getApplicationContext();

        executor.execute(() -> {
            try {
                SharedPreferences sp = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
                double prevLat = Double.longBitsToDouble(sp.getLong("lat", Double.doubleToLongBits(0.0)));
                double prevLon = Double.longBitsToDouble(sp.getLong("lon", Double.doubleToLongBits(0.0)));
                boolean prevHasCoords = sp.getBoolean("has_coords", false);
                long prevWeatherMs = sp.getLong("weather_at", 0L);

                SharedPreferences.Editor ed = sp.edit();

                double lat = forcedLat;
                double lon = forcedLon;
                boolean hasCoords = forcedCoords;
                String ipCityLabel = null;

                if (!hasCoords) {
                    Location bestLoc = findBestLastLocation(appCtx);
                    if (bestLoc != null) {
                        lat = bestLoc.getLatitude();
                        lon = bestLoc.getLongitude();
                        hasCoords = true;
                    }
                }

                if (!hasCoords) {
                    try {
                        String rawIp = httpGet("https://ipwho.is/?lang=tr");
                        if (rawIp != null) {
                            JSONObject o = new JSONObject(rawIp);
                            if (o.optBoolean("success", false)) {
                                lat = o.optDouble("latitude", 0.0);
                                lon = o.optDouble("longitude", 0.0);
                                if (lat != 0.0 || lon != 0.0) hasCoords = true;
                                String city = o.optString("city", "");
                                String region = o.optString("region", "");
                                String country = o.optString("country", "");
                                if (!city.isEmpty() && !region.isEmpty() && !city.equalsIgnoreCase(region)) {
                                    ipCityLabel = city + ", " + region;
                                } else if (!city.isEmpty()) {
                                    ipCityLabel = city + (country.isEmpty() ? "" : ", " + country);
                                }
                            }
                        }
                    } catch (Exception ignored) {}
                }

                float movedMeters = (hasCoords && prevHasCoords)
                    ? distanceMeters(prevLat, prevLon, lat, lon)
                    : 99999f;

                long now = System.currentTimeMillis();

                if (hasCoords && (movedMeters > 25f || !sp.contains("loc_name"))) {
                    String geo = reverseGeocode(appCtx, lat, lon);
                    if (geo != null && !geo.isEmpty()) {
                        ed.putString("loc_name", geo);
                    } else if (ipCityLabel != null && !ipCityLabel.isEmpty()) {
                        ed.putString("loc_name", ipCityLabel);
                    } else if (!sp.contains("loc_name")) {
                        ed.putString("loc_name", String.format(Locale.US, "%.4f°K, %.4f°D", lat, lon));
                    }
                    ed.putLong("lat", Double.doubleToLongBits(lat));
                    ed.putLong("lon", Double.doubleToLongBits(lon));
                    ed.putBoolean("has_coords", true);
                }

                if (hasCoords && (movedMeters > 500f || (now - prevWeatherMs) > 5 * 60 * 1000L || !sp.contains("weather"))) {
                    try {
                        String wUrl = String.format(Locale.US,
                            "https://api.open-meteo.com/v1/forecast?latitude=%.5f&longitude=%.5f&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m&timezone=auto",
                            lat, lon);
                        String wRaw = httpGet(wUrl);
                        if (wRaw != null) {
                            JSONObject root = new JSONObject(wRaw);
                            JSONObject cur = root.getJSONObject("current");
                            int temp = (int) Math.round(cur.optDouble("temperature_2m", 0));
                            int feels = (int) Math.round(cur.optDouble("apparent_temperature", temp));
                            int hum = cur.optInt("relative_humidity_2m", 0);
                            int wind = (int) Math.round(cur.optDouble("wind_speed_10m", 0));
                            int code = cur.optInt("weather_code", 0);
                            String cond = weatherCodeToTurkish(code);
                            String weatherStr = temp + "°C  •  " + cond + "  •  Hissedilen " + feels + "°  •  Nem %" + hum + "  •  " + wind + " km/s";
                            ed.putString("weather", weatherStr);
                            ed.putLong("weather_at", now);
                        }
                    } catch (Exception ignored) {}
                }

                fetchAndStoreRealTimeForex(ed);

                String desiredStyle = new AetherStore(appCtx).getHudMapStyle();
                String cachedStyle = sp.getString("map_style_cached", "");
                boolean mapMissing = loadCachedMap(appCtx) == null || !desiredStyle.equals(cachedStyle);
                if (hasCoords && (movedMeters > 25f || mapMissing)) {
                    float[] pinPos = downloadAndSaveMap(appCtx, lat, lon, 16, desiredStyle);
                    if (pinPos != null) {
                        ed.putFloat("pin_x", pinPos[0]);
                        ed.putFloat("pin_y", pinPos[1]);
                        ed.putString("map_style_cached", desiredStyle);
                    }
                }

                String hm = new SimpleDateFormat("HH:mm", new Locale("tr", "TR")).format(new Date(now));
                ed.putString("sync_hm", hm);
                ed.putLong("updated_at", now);
                ed.apply();
            } catch (Exception ignored) {
            } finally {
                refreshing.set(false);
                if (onDone != null) {
                    try { onDone.run(); } catch (Exception ignored) {}
                }
            }
        });
    }

    private static float distanceMeters(double lat1, double lon1, double lat2, double lon2) {
        float[] res = new float[1];
        Location.distanceBetween(lat1, lon1, lat2, lon2, res);
        return res[0];
    }

    private static Location findBestLastLocation(Context ctx) {
        try {
            LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
            if (lm == null) return null;
            Location best = null;
            for (String provider : lm.getProviders(true)) {
                try {
                    Location l = lm.getLastKnownLocation(provider);
                    if (l != null && (best == null || l.getTime() > best.getTime())) {
                        best = l;
                    }
                } catch (SecurityException ignored) {}
            }
            return best;
        } catch (Exception e) {
            return null;
        }
    }

    private static String reverseGeocode(Context ctx, double lat, double lon) {
        try {
            Geocoder g = new Geocoder(ctx, new Locale("tr", "TR"));
            List<Address> list = g.getFromLocation(lat, lon, 1);
            if (list != null && !list.isEmpty()) {
                Address a = list.get(0);
                String subLoc = a.getSubLocality();
                String subAdmin = a.getSubAdminArea();
                String admin = a.getAdminArea();
                String locality = a.getLocality();
                StringBuilder sb = new StringBuilder();
                if (subLoc != null && !subLoc.isEmpty()) sb.append(subLoc);
                String district = (subAdmin != null && !subAdmin.isEmpty()) ? subAdmin : locality;
                if (district != null && !district.isEmpty() && !district.equalsIgnoreCase(subLoc)) {
                    if (sb.length() > 0) sb.append(", ");
                    sb.append(district);
                }
                if (admin != null && !admin.isEmpty() && !admin.equalsIgnoreCase(district)) {
                    if (sb.length() > 0) sb.append(" / ");
                    sb.append(admin);
                }
                if (sb.length() > 0) return sb.toString();
            }
        } catch (Exception ignored) {}

        try {
            String url = String.format(Locale.US,
                "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=%.5f&lon=%.5f&accept-language=tr",
                lat, lon);
            String raw = httpGet(url);
            if (raw != null) {
                JSONObject o = new JSONObject(raw);
                JSONObject addr = o.optJSONObject("address");
                if (addr != null) {
                    String nb = addr.optString("suburb", addr.optString("neighbourhood", ""));
                    String dist = addr.optString("town", addr.optString("county", addr.optString("city_district", "")));
                    String city = addr.optString("province", addr.optString("city", addr.optString("state", "")));
                    StringBuilder sb = new StringBuilder();
                    if (!nb.isEmpty()) sb.append(nb);
                    if (!dist.isEmpty() && !dist.equalsIgnoreCase(nb)) {
                        if (sb.length() > 0) sb.append(", ");
                        sb.append(dist);
                    }
                    if (!city.isEmpty() && !city.equalsIgnoreCase(dist)) {
                        if (sb.length() > 0) sb.append(" / ");
                        sb.append(city);
                    }
                    if (sb.length() > 0) return sb.toString();
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static float[] downloadAndSaveMap(Context ctx, double lat, double lon, int zoom, String style) {
        try {
            double n = Math.pow(2.0, zoom);
            double xExact = (lon + 180.0) / 360.0 * n;
            double latRad = Math.toRadians(lat);
            double yExact = (1.0 - Math.log(Math.tan(latRad) + 1.0 / Math.cos(latRad)) / Math.PI) / 2.0 * n;

            int cx = (int) Math.floor(xExact);
            int cy = (int) Math.floor(yExact);
            double fracX = xExact - cx;
            double fracY = yExact - cy;

            boolean isGoogle = !AetherStore.MAP_DARK.equals(style);
            int tileSize = isGoogle ? 512 : 256;
            Bitmap full = Bitmap.createBitmap(tileSize * 3, tileSize * 3, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(full);
            canvas.drawColor(0xFF0A0E16);
            Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
            android.graphics.Rect dst = new android.graphics.Rect();

            int loaded = 0;
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    Bitmap tile = fetchTile(zoom, cx + dx, cy + dy, style);
                    if (tile != null) {
                        int left = (dx + 1) * tileSize;
                        int top = (dy + 1) * tileSize;
                        dst.set(left, top, left + tileSize, top + tileSize);
                        canvas.drawBitmap(tile, null, dst, p);
                        tile.recycle();
                        loaded++;
                    }
                }
            }
            if (loaded == 0) {
                full.recycle();
                return null;
            }

            int px = (int) Math.round((1.0 + fracX) * tileSize);
            int py = (int) Math.round((1.0 + fracY) * tileSize);

            int cropW = isGoogle ? 960 : 600;
            int cropH = isGoogle ? 520 : 340;
            int left = Math.max(0, Math.min(full.getWidth() - cropW, px - cropW / 2));
            int top = Math.max(0, Math.min(full.getHeight() - cropH, py - cropH / 2));

            Bitmap cropped = Bitmap.createBitmap(full, left, top, cropW, cropH);
            full.recycle();

            File outFile = new File(ctx.getFilesDir(), MAP_FILE);
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                cropped.compress(Bitmap.CompressFormat.PNG, 92, fos);
            }
            cropped.recycle();

            return new float[]{ (px - left) / (float) cropW, (py - top) / (float) cropH };
        } catch (Exception e) {
            return null;
        }
    }

    private static Bitmap fetchTile(int z, int x, int y, String style) {
        String[] urls;
        if (AetherStore.MAP_GOOGLE_HYBRID.equals(style)) {
            urls = new String[]{
                "https://mt1.google.com/vt/lyrs=y&hl=tr&scale=2&x=" + x + "&y=" + y + "&z=" + z,
                "https://mt0.google.com/vt/lyrs=y&hl=tr&scale=2&x=" + x + "&y=" + y + "&z=" + z,
                "https://mt2.google.com/vt/lyrs=m&hl=tr&scale=2&x=" + x + "&y=" + y + "&z=" + z
            };
        } else if (AetherStore.MAP_DARK.equals(style)) {
            urls = new String[]{
                "https://a.basemaps.cartocdn.com/dark_all/" + z + "/" + x + "/" + y + ".png",
                "https://b.basemaps.cartocdn.com/dark_all/" + z + "/" + x + "/" + y + ".png"
            };
        } else {
            urls = new String[]{
                "https://mt1.google.com/vt/lyrs=m&hl=tr&scale=2&x=" + x + "&y=" + y + "&z=" + z,
                "https://mt0.google.com/vt/lyrs=m&hl=tr&scale=2&x=" + x + "&y=" + y + "&z=" + z,
                "https://mt2.google.com/vt/lyrs=m&hl=tr&scale=2&x=" + x + "&y=" + y + "&z=" + z
            };
        }
        for (String u : urls) {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(u).openConnection();
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 17; AetherOS)");
                if (conn.getResponseCode() == 200) {
                    try (InputStream is = conn.getInputStream()) {
                        Bitmap bm = BitmapFactory.decodeStream(is);
                        if (bm != null) return bm;
                    }
                }
            } catch (Exception ignored) {
            } finally {
                if (conn != null) conn.disconnect();
            }
        }
        return null;
    }

    private static String httpGet(String urlStr) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setConnectTimeout(5500);
            conn.setReadTimeout(5500);
            conn.setRequestProperty("User-Agent", "AetherOS/1.0 (vivo V70 FE)");
            if (conn.getResponseCode() != 200) return null;
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String weatherCodeToTurkish(int code) {
        if (code == 0) return "Açık";
        if (code == 1) return "Az Bulutlu";
        if (code == 2) return "Parçalı Bulutlu";
        if (code == 3) return "Kapalı";
        if (code == 45 || code == 48) return "Sisli";
        if (code >= 51 && code <= 57) return "Çiseleyen Yağmur";
        if (code >= 61 && code <= 67) return "Yağmurlu";
        if (code >= 71 && code <= 77) return "Kar Yağışlı";
        if (code >= 80 && code <= 82) return "Sağanak Yağışlı";
        if (code >= 85 && code <= 86) return "Kar Sağanağı";
        if (code >= 95) return "Gök Gürültülü Fırtına";
        return "Güncel";
    }
}
