package cl.cluimi.alarmaprueba;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.os.*;
import android.text.InputType;
import android.view.Gravity;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity implements Runnable {
  EditText min; TextView info;
  Handler h = new Handler(Looper.getMainLooper());
  SharedPreferences p;
  @Override public void run() { render(); h.postDelayed(this, 1000); }

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    p = getSharedPreferences("a", 0);
    final Thread.UncaughtExceptionHandler old = Thread.getDefaultUncaughtExceptionHandler();
    Thread.setDefaultUncaughtExceptionHandler((th, e) -> {
      java.io.StringWriter sw = new java.io.StringWriter();
      e.printStackTrace(new java.io.PrintWriter(sw));
      p.edit().putString("crash", sw.toString()).commit();
      if (old != null) old.uncaughtException(th, e);
    });
    try { setShowWhenLocked(true); setTurnScreenOn(true); } catch (Throwable e) { p.edit().putString("error", "pantalla: " + e).apply(); }
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL); l.setPadding(40, 60, 40, 40);
    TextView t = new TextView(this); t.setText("⏰ Alarma de prueba (APK)"); t.setTextSize(22); l.addView(t);
    min = new EditText(this); min.setText("10"); min.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
    min.setHint("Minutos"); l.addView(min);
    Button go = new Button(this); go.setText("Activar alarma"); l.addView(go);
    Button off = new Button(this); off.setText("Apagar alarma que suena"); l.addView(off);
    Button cancel = new Button(this); cancel.setText("Cancelar alarma programada"); l.addView(cancel);
    info = new TextView(this); info.setTextSize(18); info.setPadding(0, 30, 0, 0); l.addView(info);
    setContentView(l);
    go.setOnClickListener(v -> schedule());
    off.setOnClickListener(v -> startService(new Intent(this, AlarmService.class).setAction(AlarmService.STOP)));
    cancel.setOnClickListener(v -> { am().cancel(pi()); p.edit().clear().apply(); });
  }

  AlarmManager am() { return getSystemService(AlarmManager.class); }
  PendingIntent pi() { return PendingIntent.getBroadcast(this, 1, new Intent(this, AlarmReceiver.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT); }

  void schedule() {
    try {
      if (Build.VERSION.SDK_INT >= 31 && !am().canScheduleExactAlarms()) {
        p.edit().clear().putString("error", "Falta el permiso 'Alarmas y recordatorios'. Actívalo en la pantalla que se abrió y vuelve a tocar Activar.").commit();
        startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:" + getPackageName())));
        render();
        return;
      }
      double m = 10; try { m = Double.parseDouble(min.getText().toString().replace(',', '.')); } catch (Exception e) {}
      if (m < 0.5) m = 0.5;
      long t = System.currentTimeMillis() + (long) (m * 60000);
      PendingIntent show = PendingIntent.getActivity(this, 2, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
      am().setAlarmClock(new AlarmManager.AlarmClockInfo(t, show), pi());
      p.edit().clear().putLong("target", t).commit();
      render();
    } catch (Throwable e) {
      p.edit().putString("error", "programar: " + e).commit();
      render();
      return;
    }
    try {
      if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
    } catch (Throwable e) { p.edit().putString("error", "permiso: " + e).commit(); render(); }
  }

  String hora(long ms) { return new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date(ms)); }

  void render() {
    long t = p.getLong("target", 0), f = p.getLong("fired", 0);
    String s;
    if (t == 0) s = "Sin alarma programada";
    else if (f == 0) { long left = Math.max(0, t - System.currentTimeMillis()) / 1000; s = "Debe sonar a las " + hora(t) + "\nFalta " + left / 60 + " min " + left % 60 + " s"; }
    else { long d = (f - t) / 1000; s = "Debía sonar: " + hora(t) + "\nEl sistema la disparó: " + hora(f) + "\nDiferencia: " + d + " s"; }
    String err = p.getString("error", null);
    if (err != null) s += "\nError: " + err;
    String crash = p.getString("crash", null);
    if (crash != null) s += "\n\nCIERRE ANTERIOR:\n" + crash.substring(0, Math.min(700, crash.length()));
    info.setText(s);
  }

  @Override protected void onResume() { super.onResume(); h.post(this); }
  @Override protected void onPause() { super.onPause(); h.removeCallbacks(this); }
}
