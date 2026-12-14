package cl.cluimi.alarmaprueba;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
  @Override public void onReceive(Context c, Intent i) {
    c.getSharedPreferences("a", 0).edit().putLong("fired", System.currentTimeMillis()).apply();
    c.startForegroundService(new Intent(c, AlarmService.class));
  }
}
