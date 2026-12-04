package com.sara.athkar;

import android.app.Activity;
import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Base64;
import android.webkit.JavascriptInterface;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;

public class AdhanBridge {

    private final Activity activity;
    private final Context context;

    public AdhanBridge(Activity activity) {
        this.activity = activity;
        this.context = activity.getApplicationContext();
    }

    @JavascriptInterface
    public int schedule(String json) {
        return AlarmScheduler.schedule(context, json);
    }

    @JavascriptInterface
    public String info() {
        JSONObject o = new JSONObject();
        try {
            o.put("n", AlarmScheduler.count(context));
            o.put("next", AlarmScheduler.next(context));
            boolean exact = true;
            if (Build.VERSION.SDK_INT >= 31) {
                AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
                exact = am.canScheduleExactAlarms();
            }
            o.put("exact", exact);
            PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            o.put("battery", pm.isIgnoringBatteryOptimizations(context.getPackageName()));
        } catch (Exception ignored) {
        }
        return o.toString();
    }

    private File audioFile(String id) {
        String safe = id.replaceAll("[^a-zA-Z0-9_]", "");
        return new File(context.getFilesDir(), "adhan_" + safe + ".mp3");
    }

    @JavascriptInterface
    public boolean saveAudio(String id, String base64) {
        try {
            byte[] data = Base64.decode(base64, Base64.DEFAULT);
            File f = audioFile(id);
            FileOutputStream out = new FileOutputStream(f);
            out.write(data);
            out.close();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @JavascriptInterface
    public boolean hasAudio(String id) {
        File f = audioFile(id);
        return f.exists() && f.length() > 1000;
    }

    @JavascriptInterface
    public void requestBattery() {
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                try {
                    Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    i.setData(Uri.parse("package:" + context.getPackageName()));
                    activity.startActivity(i);
                } catch (Exception e) {
                    try {
                        activity.startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                    } catch (Exception ignored) {
                    }
                }
            }
        });
    }

    @JavascriptInterface
    public void test(String audio, String name, double volume) {
        Intent s = new Intent(context, AdhanService.class);
        s.putExtra("n", name);
        s.putExtra("c", "");
        s.putExtra("a", audio);
        s.putExtra("v", (float) volume);
        try {
            context.startForegroundService(s);
        } catch (Exception ignored) {
        }
    }

    @JavascriptInterface
    public void stop() {
        Intent s = new Intent(context, AdhanService.class);
        s.setAction(AdhanService.ACTION_STOP);
        try {
            context.startService(s);
        } catch (Exception ignored) {
        }
    }
}
