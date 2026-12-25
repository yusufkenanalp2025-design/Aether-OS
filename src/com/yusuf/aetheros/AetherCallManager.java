package com.yusuf.aetheros;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.telecom.Call;
import android.telecom.CallAudioState;
import android.telecom.InCallService;
import android.telecom.VideoProfile;

public class AetherCallManager {

    public interface Listener {
        void onCallStateChanged(Call call, int state);
    }

    private static InCallService serviceRef;
    private static Call currentCall;
    private static Listener listener;
    private static boolean muted = false;
    private static boolean speaker = false;

    private static final Call.Callback callCallback = new Call.Callback() {
        @Override
        public void onStateChanged(Call call, int state) {
            if (listener != null) listener.onCallStateChanged(call, state);
            if (state == Call.STATE_DISCONNECTED) {
                if (currentCall == call) currentCall = null;
            }
        }
    };

    public static void attachService(InCallService service) {
        serviceRef = service;
    }

    public static void detachService(InCallService service) {
        if (serviceRef == service) serviceRef = null;
    }

    public static void setListener(Listener l) {
        listener = l;
    }

    public static void onCallAdded(Call call) {
        if (currentCall != null && currentCall != call) {
            try { currentCall.unregisterCallback(callCallback); } catch (Exception ignored) {}
        }
        currentCall = call;
        muted = false;
        speaker = false;
        call.registerCallback(callCallback);
        if (listener != null) listener.onCallStateChanged(call, call.getState());
    }

    public static void onCallRemoved(Call call) {
        try { call.unregisterCallback(callCallback); } catch (Exception ignored) {}
        if (currentCall == call) currentCall = null;
        if (listener != null) listener.onCallStateChanged(call, Call.STATE_DISCONNECTED);
    }

    public static Call getCurrentCall() { return currentCall; }

    public static void answer() {
        if (currentCall != null) {
            try { currentCall.answer(VideoProfile.STATE_AUDIO_ONLY); } catch (Exception ignored) {}
        }
    }

    public static void rejectOrHangup() {
        if (currentCall != null) {
            try {
                if (currentCall.getState() == Call.STATE_RINGING) {
                    currentCall.reject(false, null);
                } else {
                    currentCall.disconnect();
                }
            } catch (Exception ignored) {}
        }
    }

    public static boolean toggleMute() {
        muted = !muted;
        if (serviceRef != null) {
            try { serviceRef.setMuted(muted); } catch (Exception ignored) {}
        }
        return muted;
    }

    public static boolean toggleSpeaker() {
        speaker = !speaker;
        if (serviceRef != null) {
            try {
                serviceRef.setAudioRoute(speaker ? CallAudioState.ROUTE_SPEAKER : CallAudioState.ROUTE_EARPIECE);
            } catch (Exception ignored) {}
        }
        return speaker;
    }

    public static void sendDtmf(char digit) {
        if (currentCall != null) {
            try {
                currentCall.playDtmfTone(digit);
                currentCall.stopDtmfTone();
            } catch (Exception ignored) {}
        }
    }

    public static boolean isMuted() { return muted; }
    public static boolean isSpeaker() { return speaker; }

    public static String getPhoneNumber(Call call) {
        if (call == null || call.getDetails() == null || call.getDetails().getHandle() == null) {
            return "Bilinmeyen Numara";
        }
        String s = call.getDetails().getHandle().getSchemeSpecificPart();
        return (s == null || s.isEmpty()) ? "Bilinmeyen Numara" : s;
    }

    public static String lookupContactName(Context ctx, String number) {
        if (number == null || number.trim().isEmpty()) return null;
        Cursor c = null;
        try {
            Uri uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number));
            c = ctx.getContentResolver().query(uri, new String[]{ ContactsContract.PhoneLookup.DISPLAY_NAME }, null, null, null);
            if (c != null && c.moveToFirst()) {
                return c.getString(0);
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return null;
    }
}
