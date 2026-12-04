package com.sara.athkar;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

public class AlarmScheduler {

    private static final String PREFS = "adhan";
    private static final String KEY_ITEMS = "items";
    private static final String KEY_COUNT = "n";
    private static final String KEY_NEXT = "next";
    private static final int MAX = 80;

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static int count(Context c) {
        return prefs(c).getInt(KEY_COUNT, 0);
    }

    public static long next(Context c) {
        return prefs(c).getLong(KEY_NEXT, 0L);
    }

    public static int schedule(Context c, String json) {
        cancelAll(c);
        prefs(c).edit().putString(KEY_ITEMS, json == null ? "[]" : json).apply();
        return scheduleStored(c);
    }

    public static int reschedule(Context c) {
        cancelAll(c);
        return scheduleStored(c);
    }

    private static Intent baseIntent(Context c) {
        return new Intent(c, AdhanReceiver.class);
    }

    private static void cancelAll(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        for (int i = 0; i < MAX; i++) {
            PendingIntent pi = PendingIntent.getBroadcast(c, i, baseIntent(c),
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (pi != null) {
                am.cancel(pi);
                pi.cancel();
            }
        }
        prefs(c).edit().putInt(KEY_COUNT, 0).putLong(KEY_NEXT, 0L).apply();
    }

    private static int scheduleStored(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        int idx = 0;
        long next = 0L;
        try {
            JSONArray arr = new JSONArray(prefs(c).getString(KEY_ITEMS, "[]"));
            long now = System.currentTimeMillis();
            for (int i = 0; i < arr.length() && idx < MAX; i++) {
                JSONObject o = arr.getJSONObject(i);
                long t = o.getLong("t");
                if (t <= now) {
                    continue;
                }
                Intent in = baseIntent(c);
                in.putExtra("n", o.optString("n"));
                in.putExtra("c", o.optString("c"));
                in.putExtra("a", o.optString("a"));
                in.putExtra("v", (float) o.optDouble("v", 0.8));
                PendingIntent pi = PendingIntent.getBroadcast(c, idx, in,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                setAlarm(c, am, t, pi);
                if (next == 0L) {
                    next = t;
                }
                idx++;
            }
        } catch (Exception ignored) {
        }
        prefs(c).edit().putInt(KEY_COUNT, idx).putLong(KEY_NEXT, next).apply();
        return idx;
    }

    private static void setAlarm(Context c, AlarmManager am, long t, PendingIntent pi) {
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi);
                return;
            }
            Intent show = new Intent(c, MainActivity.class);
            PendingIntent showPi = PendingIntent.getActivity(c, 999, show, PendingIntent.FLAG_IMMUTABLE);
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(t, showPi), pi);
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi);
        }
    }
}
