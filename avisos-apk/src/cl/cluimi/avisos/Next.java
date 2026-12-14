package cl.cluimi.avisos;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.*;

/** Cálculo puro del próximo disparo de un aviso (sin dependencias de Android). */
public class Next {
  public static long next(JSONObject a, long after) {
    try {
      String type = a.optString("type", "fixed");
      if (type.equals("fixed")) return fixed(a, after);
      if (type.equals("every")) return every(a, after);
      if (type.equals("due")) return due(a, after);
      if (type.equals("km")) { long n = a.optLong("nextCheck", 0); return n > after ? n : -1; }
    } catch (Exception e) { }
    return -1;
  }

  static int[] hm(String s, int dh, int dm) {
    try { String[] p = s.split(":"); return new int[]{Integer.parseInt(p[0].trim()), Integer.parseInt(p[1].trim())}; }
    catch (Exception e) { return new int[]{dh, dm}; }
  }

  static long fixed(JSONObject a, long after) {
    int[] t = hm(a.optString("time", "08:00"), 8, 0);
    boolean[] on = new boolean[7];
    JSONArray ds = a.optJSONArray("days");
    if (ds == null) Arrays.fill(on, true);
    else for (int i = 0; i < ds.length(); i++) { int d = ds.optInt(i, -1); if (d >= 0 && d < 7) on[d] = true; }
    Calendar c = Calendar.getInstance(); c.setTimeInMillis(after);
    for (int k = 0; k < 9; k++) {
      Calendar x = (Calendar) c.clone();
      x.add(Calendar.DAY_OF_MONTH, k);
      x.set(Calendar.HOUR_OF_DAY, t[0]); x.set(Calendar.MINUTE, t[1]); x.set(Calendar.SECOND, 0); x.set(Calendar.MILLISECOND, 0);
      int idx = (x.get(Calendar.DAY_OF_WEEK) + 5) % 7; // lunes = 0
      if (on[idx] && x.getTimeInMillis() > after) return x.getTimeInMillis();
    }
    return -1;
  }

  static long every(JSONObject a, long after) {
    int[] t = hm(a.optString("start", "08:00"), 8, 0);
    double hrs = a.optDouble("every", 8);
    if (hrs <= 0) return -1;
    long period = (long) (hrs * 3600000L);
    long created = a.optLong("created", after);
    Calendar c = Calendar.getInstance(); c.setTimeInMillis(created);
    c.set(Calendar.HOUR_OF_DAY, t[0]); c.set(Calendar.MINUTE, t[1]); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
    long anchor = c.getTimeInMillis();
    long k = after < anchor ? 0 : (after - anchor) / period + 1;
    long slot = anchor + k * period;
    int dur = a.optInt("durDays", 0);
    if (dur > 0 && slot >= anchor + dur * 86400000L) return -1;
    return slot;
  }

  static long due(JSONObject a, long after) {
    String ds = a.optString("date", "");
    if (ds.length() < 10) return -1;
    String[] p = ds.split("-");
    Calendar base = Calendar.getInstance();
    base.clear();
    base.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]), 9, 0, 0);
    List<Integer> leads = new ArrayList<Integer>();
    leads.add(0);
    for (String s : a.optString("lead", "").split("[ ,;]+")) {
      try { if (s.length() > 0) leads.add(Integer.parseInt(s)); } catch (Exception e) { }
    }
    long best = -1;
    for (int l : leads) {
      Calendar x = (Calendar) base.clone();
      x.add(Calendar.DAY_OF_MONTH, -l);
      long ms = x.getTimeInMillis();
      if (ms > after && (best < 0 || ms < best)) best = ms;
    }
    return best;
  }

  /** Dentro de n meses, a las 9:00. */
  public static long monthsFrom(long now, int n) {
    Calendar c = Calendar.getInstance(); c.setTimeInMillis(now);
    c.add(Calendar.MONTH, Math.max(1, n));
    c.set(Calendar.HOUR_OF_DAY, 9); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
    return c.getTimeInMillis();
  }
}
