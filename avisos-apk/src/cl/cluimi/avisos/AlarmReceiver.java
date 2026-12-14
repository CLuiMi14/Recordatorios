package cl.cluimi.avisos;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
  @Override public void onReceive(Context c, Intent i) {
    Intent s = new Intent(c, AlarmService.class).setAction(AlarmService.RING)
        .putExtra("aid", i.getStringExtra("aid")).putExtra("kind", i.getIntExtra("kind", 0)).putExtra("n", i.getIntExtra("n", 0));
    c.startForegroundService(s);
  }
}
