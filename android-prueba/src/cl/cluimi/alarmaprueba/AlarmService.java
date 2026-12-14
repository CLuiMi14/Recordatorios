package cl.cluimi.alarmaprueba;

import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.*;
import android.net.Uri;
import android.os.*;

public class AlarmService extends Service {
  static final String STOP = "stop";
  MediaPlayer mp;
  PowerManager.WakeLock wl;
  @Override public IBinder onBind(Intent i) { return null; }

  @Override public int onStartCommand(Intent in, int flags, int id) {
    if (in != null && STOP.equals(in.getAction())) { shutdown(); return START_NOT_STICKY; }
    NotificationManager nm = getSystemService(NotificationManager.class);
    NotificationChannel ch = new NotificationChannel("alarma", "Alarma", NotificationManager.IMPORTANCE_HIGH);
    ch.setSound(null, null);
    nm.createNotificationChannel(ch);
    PendingIntent open = PendingIntent.getActivity(this, 3, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
    PendingIntent stop = PendingIntent.getService(this, 4, new Intent(this, AlarmService.class).setAction(STOP), PendingIntent.FLAG_IMMUTABLE);
    Notification n = new Notification.Builder(this, "alarma")
        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
        .setContentTitle("Alarma de prueba")
        .setContentText("Toca para abrir")
        .setCategory(Notification.CATEGORY_ALARM)
        .setFullScreenIntent(open, true)
        .setContentIntent(open)
        .addAction(new Notification.Action.Builder(null, "Apagar", stop).build())
        .setOngoing(true).build();
    if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
    else startForeground(1, n);

    PowerManager pm = getSystemService(PowerManager.class);
    wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "alarmaprueba:wl");
    wl.acquire(10 * 60 * 1000L);
    try {
      Uri u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
      if (u == null) u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
      mp = new MediaPlayer();
      mp.setAudioAttributes(new AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_ALARM)
          .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
      mp.setDataSource(this, u);
      mp.setLooping(true);
      mp.prepare();
      mp.start();
    } catch (Exception e) {
      getSharedPreferences("a", 0).edit().putString("error", String.valueOf(e)).apply();
    }
    Vibrator v = getSystemService(Vibrator.class);
    if (v != null) v.vibrate(VibrationEffect.createWaveform(new long[]{0, 600, 400}, 0));
    return START_NOT_STICKY;
  }

  void shutdown() {
    try { if (mp != null) { mp.stop(); mp.release(); mp = null; } } catch (Exception e) {}
    Vibrator v = getSystemService(Vibrator.class);
    if (v != null) v.cancel();
    if (wl != null && wl.isHeld()) wl.release();
    stopForeground(STOP_FOREGROUND_REMOVE);
    stopSelf();
  }

  @Override public void onDestroy() { shutdown(); super.onDestroy(); }
}
