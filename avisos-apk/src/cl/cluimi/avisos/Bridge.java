package cl.cluimi.avisos;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;
import android.database.Cursor;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import org.json.JSONArray;
import org.json.JSONObject;

public class Bridge {
  Activity ctx;
  Bridge(Activity a) { ctx = a; }

  @JavascriptInterface public void sync(String json) { Sched.sync(ctx, json); }
  @JavascriptInterface public String getNext() { return Sched.nextMap(ctx); }
  @JavascriptInterface public String drainEvents() { return Sched.drain(ctx); }
  @JavascriptInterface public String version() { return "1.0"; }

  @JavascriptInterface public String listSounds() {
    JSONArray out = new JSONArray();
    try {
      RingtoneManager rm = new RingtoneManager(ctx);
      rm.setType(RingtoneManager.TYPE_ALARM);
      Cursor cur = rm.getCursor();
      while (cur.moveToNext() && out.length() < 40) {
        JSONObject o = new JSONObject();
        o.put("title", cur.getString(RingtoneManager.TITLE_COLUMN_INDEX));
        o.put("uri", rm.getRingtoneUri(cur.getPosition()).toString());
        out.put(o);
      }
    } catch (Exception e) { }
    return out.toString();
  }

  @JavascriptInterface public void test() { Sched.set(ctx, "__test", 0, 0, System.currentTimeMillis() + 10000); }

  @JavascriptInterface public String perm() {
    JSONObject o = new JSONObject();
    try {
      NotificationManager nm = ctx.getSystemService(NotificationManager.class);
      o.put("notif", nm.areNotificationsEnabled());
      o.put("fsi", Build.VERSION.SDK_INT < 34 || nm.canUseFullScreenIntent());
    } catch (Exception e) { }
    return o.toString();
  }

  @JavascriptInterface public void openFsi() {
    try {
      if (Build.VERSION.SDK_INT >= 34)
        ctx.startActivity(new Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT", Uri.parse("package:" + ctx.getPackageName())));
    } catch (Exception e) { }
  }

  @JavascriptInterface public void openNotif() {
    try { ctx.startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.getPackageName())); }
    catch (Exception e) { }
  }
}
