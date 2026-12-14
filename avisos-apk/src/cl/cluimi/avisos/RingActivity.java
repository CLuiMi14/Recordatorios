package cl.cluimi.avisos;

import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.*;
import org.json.JSONObject;

public class RingActivity extends Activity {
  static class EndReceiver extends BroadcastReceiver {
    Activity act;
    EndReceiver(Activity a) { act = a; }
    @Override public void onReceive(Context c, Intent i) { act.finish(); }
  }
  EndReceiver rec;
  String aid; int n;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    setShowWhenLocked(true); setTurnScreenOn(true);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    aid = getIntent().getStringExtra("aid"); n = getIntent().getIntExtra("n", 0);
    JSONObject a = aid == null ? null : Sched.alarmFor(this, aid);
    if (a == null || AlarmService.curAid == null) { finish(); return; }
    boolean km = "km".equals(a.optString("type"));
    int times = a.optInt("times", 0);
    boolean canSnooze = times == 0 || n < times;
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL); l.setGravity(Gravity.CENTER); l.setPadding(48, 48, 48, 48);
    l.setBackgroundColor(Color.parseColor("#3A2A20"));
    l.addView(tv("⏰", 64, false));
    l.addView(tv(a.optString("title", "Aviso"), 28, true));
    l.addView(tv(a.optString("where", ""), 16, false));
    if (n > 0) l.addView(tv("Pospuesto " + n + (n == 1 ? " vez" : " veces"), 15, false));
    l.addView(btn(km ? "✔ Ya lo cambié" : "✔ Hecho", "#4C9A6A", "#FFFFFF", AlarmService.DONE));
    if (km) l.addView(btn("⏱ Avísame en " + a.optInt("checkMonths", 1) + " mes", "#FFFFFF", "#2B2622", AlarmService.LATER));
    else if (canSnooze) l.addView(btn("⏱ Posponer " + a.optInt("snooze", 10) + " min", "#FFFFFF", "#2B2622", AlarmService.SNOOZE));
    l.addView(btn(km ? "Apagar" : "✖ Omitir", "#6B5A4B", "#FFFFFF", AlarmService.SKIP));
    setContentView(l);
    rec = new EndReceiver(this);
    IntentFilter f = new IntentFilter(AlarmService.END);
    if (Build.VERSION.SDK_INT >= 33) registerReceiver(rec, f, Context.RECEIVER_NOT_EXPORTED); else registerReceiver(rec, f);
  }

  TextView tv(String t, int sp, boolean bold) {
    TextView v = new TextView(this);
    v.setText(t); v.setTextSize(sp); v.setTextColor(Color.WHITE); v.setGravity(Gravity.CENTER); v.setPadding(0, 12, 0, 12);
    if (bold) v.setTypeface(null, android.graphics.Typeface.BOLD);
    return v;
  }

  Button btn(String t, String bg, String fg, String action) {
    Button x = new Button(this);
    x.setText(t); x.setTextSize(18); x.setAllCaps(false);
    x.setBackgroundColor(Color.parseColor(bg)); x.setTextColor(Color.parseColor(fg));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 150);
    p.setMargins(0, 16, 0, 0);
    x.setLayoutParams(p);
    x.setOnClickListener(v -> startService(new Intent(this, AlarmService.class).setAction(action).putExtra("aid", aid).putExtra("n", n)));
    return x;
  }

  @Override protected void onDestroy() {
    try { if (rec != null) unregisterReceiver(rec); } catch (Exception e) { }
    super.onDestroy();
  }
}
