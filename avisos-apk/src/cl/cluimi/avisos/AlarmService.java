package cl.cluimi.avisos;

import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.*;
import android.net.Uri;
import android.os.*;
import org.json.JSONObject;

public class AlarmService extends Service {
  static final String RING = "ring", DONE = "done", SKIP = "skip", SNOOZE = "snooze", LATER = "later", END = "cl.cluimi.avisos.END";
  static String curAid = null;
  static int curN = 0;
  MediaPlayer mp;
  PowerManager.WakeLock wl;
  Handler h = new Handler(Looper.getMainLooper());
  Runnable timeout = () -> finish("missed");

  @Override public IBinder onBind(Intent i) { return null; }

  @Override public int onStartCommand(Intent in, int flags, int startId) {
    String act = in == null ? RING : in.getAction();
    String aid = in == null ? null : in.getStringExtra("aid");
    int kind = in == null ? 0 : in.getIntExtra("kind", 0);
    int n = in == null ? 0 : in.getIntExtra("n", 0);
    if (RING.equals(act)) ring(aid, kind, n);
    else if (curAid == null) { stopSelf(); }
    else finish(act);
    return START_NOT_STICKY;
  }

  void channel() {
    NotificationChannel ch = new NotificationChannel("alarma", "Alarmas", NotificationManager.IMPORTANCE_HIGH);
    ch.setSound(null, null);
    getSystemService(NotificationManager.class).createNotificationChannel(ch);
  }

  PendingIntent svc(String act, String aid, int n, int code) {
    Intent i = new Intent(this, AlarmService.class).setAction(act).setData(Uri.parse("avisos://act/" + act + "/" + aid))
        .putExtra("aid", aid).putExtra("n", n);
    return PendingIntent.getService(this, code, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
  }

  Notification build(JSONObject a, String aid, int n) {
    boolean km = "km".equals(a.optString("type"));
    int times = a.optInt("times", 0);
    boolean canSnooze = times == 0 || n < times;
    Intent ri = new Intent(this, RingActivity.class).putExtra("aid", aid).putExtra("n", n).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    PendingIntent open = PendingIntent.getActivity(this, 3, ri, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    String body = a.optString("where", "");
    if (n > 0) body += " · pospuesto " + n + (n == 1 ? " vez" : " veces");
    Notification.Builder b = new Notification.Builder(this, "alarma")
        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
        .setContentTitle(a.optString("title", "Aviso"))
        .setContentText(body)
        .setCategory(Notification.CATEGORY_ALARM)
        .setFullScreenIntent(open, true)
        .setContentIntent(open)
        .setOngoing(true);
    b.addAction(new Notification.Action.Builder(null, km ? "Ya lo cambié" : "Hecho", svc(DONE, aid, n, 11)).build());
    if (km) b.addAction(new Notification.Action.Builder(null, "Avísame en " + a.optInt("checkMonths", 1) + " mes", svc(LATER, aid, n, 12)).build());
    else if (canSnooze) b.addAction(new Notification.Action.Builder(null, "Posponer " + a.optInt("snooze", 10) + " min", svc(SNOOZE, aid, n, 12)).build());
    b.addAction(new Notification.Action.Builder(null, km ? "Apagar" : "Omitir", svc(SKIP, aid, n, 13)).build());
    return b.build();
  }

  void ring(String aid, int kind, int n) {
    channel();
    JSONObject a = aid == null ? null : Sched.alarmFor(this, aid);
    if (a == null || (kind == 0 && !a.optBoolean("on", true))) {
      Notification s = new Notification.Builder(this, "alarma").setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("Aviso").build();
      if (Build.VERSION.SDK_INT >= 29) startForeground(1, s, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK); else startForeground(1, s);
      stopForeground(STOP_FOREGROUND_REMOVE); stopSelf();
      return;
    }
    Notification nt = build(a, aid, n);
    if (Build.VERSION.SDK_INT >= 29) startForeground(1, nt, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK); else startForeground(1, nt);
    if (curAid != null) { logEvent(curAid, curN, "missed", 0); stopSound(); }
    curAid = aid; curN = n;
    if (kind == 0 && !"__test".equals(aid)) {
      long nx = Next.next(a, System.currentTimeMillis() + 1000);
      if (nx > 0) Sched.set(this, aid, 0, 0, nx);
    }
    PowerManager pm = getSystemService(PowerManager.class);
    wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "avisos:wl");
    wl.acquire(11 * 60 * 1000L);
    startSound(a.optString("sound", ""));
    Vibrator v = getSystemService(Vibrator.class);
    if (v != null) v.vibrate(VibrationEffect.createWaveform(new long[]{0, 600, 400}, 0));
    h.removeCallbacks(timeout);
    h.postDelayed(timeout, 10 * 60 * 1000L);
    try {
      startActivity(new Intent(this, RingActivity.class).putExtra("aid", aid).putExtra("n", n).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
    } catch (Exception e) { }
  }

  void startSound(String su) {
    Uri u = null;
    if (su != null && su.length() > 0) { try { u = Uri.parse(su); } catch (Exception e) { } }
    for (int tries = 0; tries < 2; tries++) {
      try {
        if (u == null) u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (u == null) u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
        mp = new MediaPlayer();
        mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
        mp.setDataSource(this, u);
        mp.setLooping(true);
        mp.prepare();
        mp.start();
        return;
      } catch (Exception e) {
        try { if (mp != null) mp.release(); } catch (Exception x) { }
        mp = null; u = null;
      }
    }
  }

  void stopSound() {
    try { if (mp != null) { mp.stop(); mp.release(); } } catch (Exception e) { }
    mp = null;
    Vibrator v = getSystemService(Vibrator.class);
    if (v != null) v.cancel();
  }

  void logEvent(String aid, int n, String action, long next) {
    if ("__test".equals(aid)) return;
    try {
      JSONObject e = new JSONObject();
      e.put("aid", aid); e.put("t", System.currentTimeMillis()); e.put("a", action); e.put("n", n);
      if (next > 0) e.put("next", next);
      Sched.addEvent(this, e);
    } catch (Exception x) { }
  }

  void finish(String action) {
    String aid = curAid; int n = curN;
    JSONObject a = aid == null ? null : Sched.alarmFor(this, aid);
    long now = System.currentTimeMillis();
    if (a != null && !"__test".equals(aid)) {
      if (SNOOZE.equals(action)) {
        Sched.set(this, aid, 1, n + 1, now + a.optInt("snooze", 10) * 60000L);
      } else if (LATER.equals(action)) {
        long nx = Next.monthsFrom(now, a.optInt("checkMonths", 1));
        Sched.setNextCheck(this, aid, nx); Sched.set(this, aid, 0, 0, nx);
        logEvent(aid, n, "later", nx);
      } else if ("missed".equals(action) && "km".equals(a.optString("type"))) {
        long nx = now + 86400000L;
        Sched.setNextCheck(this, aid, nx); Sched.set(this, aid, 0, 0, nx);
        logEvent(aid, n, "missed", nx);
      } else {
        logEvent(aid, n, action, 0);
      }
    } else if (a != null && SNOOZE.equals(action)) {
      Sched.set(this, aid, 1, n + 1, now + 60000L);
    }
    stopRinging();
  }

  void stopRinging() {
    h.removeCallbacks(timeout);
    stopSound();
    if (wl != null && wl.isHeld()) wl.release();
    curAid = null;
    sendBroadcast(new Intent(END).setPackage(getPackageName()));
    stopForeground(STOP_FOREGROUND_REMOVE);
    stopSelf();
  }

  @Override public void onDestroy() { stopSound(); h.removeCallbacks(timeout); super.onDestroy(); }
}
