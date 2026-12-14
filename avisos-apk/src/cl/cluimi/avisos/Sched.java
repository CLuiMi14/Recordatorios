package cl.cluimi.avisos;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import org.json.JSONArray;
import org.json.JSONObject;

public class Sched {
  static SharedPreferences sp(Context c) { return c.getSharedPreferences("avisos", 0); }

  static JSONArray alarms(Context c) {
    try { return new JSONArray(sp(c).getString("alarms", "[]")); } catch (Exception e) { return new JSONArray(); }
  }

  static JSONObject find(Context c, String aid) {
    JSONArray arr = alarms(c);
    for (int i = 0; i < arr.length(); i++) { JSONObject o = arr.optJSONObject(i); if (o != null && aid.equals(o.optString("id"))) return o; }
    return null;
  }

  static PendingIntent pi(Context c, String aid, int kind, int n) {
    Intent i = new Intent(c, AlarmReceiver.class).setData(Uri.parse("avisos://a/" + aid + "/" + kind))
        .putExtra("aid", aid).putExtra("kind", kind).putExtra("n", n);
    return PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
  }

  static void set(Context c, String aid, int kind, int n, long when) {
    AlarmManager am = c.getSystemService(AlarmManager.class);
    PendingIntent show = PendingIntent.getActivity(c, 2, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
    try { am.setAlarmClock(new AlarmManager.AlarmClockInfo(when, show), pi(c, aid, kind, n)); }
    catch (SecurityException e) { sp(c).edit().putString("error", "alarma: " + e).apply(); }
  }

  static void cancel(Context c, String aid) {
    AlarmManager am = c.getSystemService(AlarmManager.class);
    am.cancel(pi(c, aid, 0, 0)); am.cancel(pi(c, aid, 1, 0));
  }

  static void sync(Context c, String json) {
    sp(c).edit().putString("alarms", json).apply();
    scheduleAll(c);
  }

  static void scheduleAll(Context c) {
    try {
      JSONArray old = new JSONArray(sp(c).getString("sched", "[]"));
      for (int i = 0; i < old.length(); i++) cancel(c, old.getString(i));
    } catch (Exception e) { }
    JSONArray ids = new JSONArray();
    JSONArray arr = alarms(c);
    long now = System.currentTimeMillis();
    for (int i = 0; i < arr.length(); i++) {
      JSONObject a = arr.optJSONObject(i); if (a == null) continue;
      String id = a.optString("id");
      ids.put(id);
      if (!a.optBoolean("on", true)) continue;
      long n = Next.next(a, now + 1000);
      if (n > 0) set(c, id, 0, 0, n);
    }
    sp(c).edit().putString("sched", ids.toString()).apply();
  }

  static String nextMap(Context c) {
    JSONObject m = new JSONObject();
    JSONArray arr = alarms(c);
    long now = System.currentTimeMillis();
    for (int i = 0; i < arr.length(); i++) {
      JSONObject a = arr.optJSONObject(i); if (a == null || !a.optBoolean("on", true)) continue;
      long n = Next.next(a, now);
      try { if (n > 0) m.put(a.optString("id"), n); } catch (Exception e) { }
    }
    return m.toString();
  }

  static synchronized void addEvent(Context c, JSONObject e) {
    try {
      JSONArray arr = new JSONArray(sp(c).getString("events", "[]"));
      arr.put(e);
      sp(c).edit().putString("events", arr.toString()).apply();
    } catch (Exception x) { }
  }

  static synchronized String drain(Context c) {
    String s = sp(c).getString("events", "[]");
    sp(c).edit().putString("events", "[]").apply();
    return s;
  }

  /** Cambia nextCheck de un aviso de kilometraje en la lista guardada. */
  static void setNextCheck(Context c, String aid, long ms) {
    try {
      JSONArray arr = alarms(c);
      for (int i = 0; i < arr.length(); i++) { JSONObject o = arr.getJSONObject(i); if (aid.equals(o.optString("id"))) o.put("nextCheck", ms); }
      sp(c).edit().putString("alarms", arr.toString()).apply();
    } catch (Exception e) { }
  }

  static JSONObject alarmFor(Context c, String aid) {
    if ("__test".equals(aid)) {
      JSONObject o = new JSONObject();
      try { o.put("id", "__test"); o.put("title", "Prueba de alarma"); o.put("where", "Probando el sonido"); o.put("type", "fixed");
            o.put("snooze", 1); o.put("times", 0); o.put("on", true); o.put("sound", ""); } catch (Exception e) { }
      return o;
    }
    return find(c, aid);
  }
}
