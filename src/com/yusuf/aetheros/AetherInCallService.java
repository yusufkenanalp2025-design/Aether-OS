package com.yusuf.aetheros;

import android.content.Intent;
import android.telecom.Call;
import android.telecom.InCallService;

public class AetherInCallService extends InCallService {

    @Override
    public void onCreate() {
        super.onCreate();
        AetherCallManager.attachService(this);
    }

    @Override
    public void onCallAdded(Call call) {
        super.onCallAdded(call);
        AetherCallManager.attachService(this);
        AetherCallManager.onCallAdded(call);
        AetherLockHudActivity.dismissIfShowing();

        Intent i = new Intent(this, AetherInCallActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(i);
    }

    @Override
    public void onCallRemoved(Call call) {
        super.onCallRemoved(call);
        AetherCallManager.onCallRemoved(call);
    }

    @Override
    public void onDestroy() {
        AetherCallManager.detachService(this);
        super.onDestroy();
    }
}
