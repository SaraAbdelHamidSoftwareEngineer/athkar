package com.sara.athkar;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.content.res.AssetFileDescriptor;
import android.graphics.drawable.Icon;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

import java.io.File;

public class AdhanService extends Service {

    public static final String ACTION_STOP = "com.sara.athkar.STOP";
    private static final String CHANNEL_ID = "adhan_channel";
    private static final int NOTIF_ID = 7;
    private static final String FALLBACK_AUDIO = "audio/madina1.mp3";

    private MediaPlayer player;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopAll();
            return START_NOT_STICKY;
        }

        String name = intent == null ? null : intent.getStringExtra("n");
        String city = intent == null ? null : intent.getStringExtra("c");
        String audio = intent == null ? null : intent.getStringExtra("a");
        float vol = intent == null ? 0.8f : intent.getFloatExtra("v", 0.8f);
        if (name == null) {
            name = "";
        }
        if (audio == null || audio.length() == 0) {
            audio = FALLBACK_AUDIO;
        }

        createChannel();

        Intent stop = new Intent(this, AdhanService.class);
        stop.setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(this, 1, stop,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent openPi = PendingIntent.getActivity(this, 2, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Notification.Action stopAction = new Notification.Action.Builder(
                Icon.createWithResource(this, R.drawable.ic_notify), "إيقاف الأذان", stopPi).build();

        Notification n = new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notify)
                .setContentTitle("حان الآن موعد أذان " + name)
                .setContentText(city == null ? "" : city)
                .setContentIntent(openPi)
                .setCategory(Notification.CATEGORY_ALARM)
                .setOngoing(true)
                .addAction(stopAction)
                .build();

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(NOTIF_ID, n);
        }

        play(audio, vol);
        return START_NOT_STICKY;
    }

    private void createChannel() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "الأذان", NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(null, null);
        ch.setDescription("إشعار وقت الأذان");
        nm.createNotificationChannel(ch);
    }

    private void openSource(MediaPlayer mp, String audio) throws Exception {
        if (audio.startsWith("user:")) {
            String id = audio.substring(5).replaceAll("[^a-zA-Z0-9_]", "");
            File f = new File(getFilesDir(), "adhan_" + id + ".mp3");
            if (!f.exists()) {
                throw new Exception("missing");
            }
            mp.setDataSource(f.getAbsolutePath());
        } else {
            AssetFileDescriptor afd = getAssets().openFd(audio);
            mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
        }
    }

    private MediaPlayer prepare(String audio, float vol) throws Exception {
        MediaPlayer mp = new MediaPlayer();
        try {
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            openSource(mp, audio);
            mp.setVolume(vol, vol);
            mp.setWakeMode(getApplicationContext(), PowerManager.PARTIAL_WAKE_LOCK);
            mp.prepare();
            return mp;
        } catch (Exception e) {
            mp.release();
            throw e;
        }
    }

    private void play(String audio, float vol) {
        release();
        MediaPlayer mp;
        try {
            mp = prepare(audio, vol);
        } catch (Exception e) {
            try {
                mp = prepare(FALLBACK_AUDIO, vol);
            } catch (Exception e2) {
                stopAll();
                return;
            }
        }
        player = mp;
        mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
            @Override
            public void onCompletion(MediaPlayer m) {
                stopAll();
            }
        });
        mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            @Override
            public boolean onError(MediaPlayer m, int what, int extra) {
                stopAll();
                return true;
            }
        });
        mp.start();
    }

    private void release() {
        if (player != null) {
            try {
                player.stop();
            } catch (Exception ignored) {
            }
            player.release();
            player = null;
        }
    }

    private void stopAll() {
        release();
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        release();
        super.onDestroy();
    }
}
