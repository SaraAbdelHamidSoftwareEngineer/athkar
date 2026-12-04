package com.sara.athkar;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AdhanReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Intent s = new Intent(context, AdhanService.class);
        if (intent.getExtras() != null) {
            s.putExtras(intent.getExtras());
        }
        try {
            context.startForegroundService(s);
        } catch (Exception ignored) {
        }
    }
}
