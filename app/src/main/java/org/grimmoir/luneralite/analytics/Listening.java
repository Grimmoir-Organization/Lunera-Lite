package org.grimmoir.luneralite.analytics;

import android.content.SharedPreferences;
import java.util.Calendar;

// Seven bounded slots. Split playback at local midnight, including DST changes.
public final class Listening {
  static int day(Calendar c) {
    return c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR);
  }

  static String slot(Calendar c) {
    return "week." + c.get(Calendar.DAY_OF_WEEK);
  }

  public static long read(SharedPreferences p, Calendar c) {
    String k = slot(c);
    return p.getInt(k, -1) == day(c) ? p.getLong(k + ".ms", 0) : 0;
  }

  public static void split(
      SharedPreferences p, SharedPreferences.Editor editor, long ms, long[] week) {
    Calendar c = Calendar.getInstance();
    for (int i = 6; i >= 0 && ms > 0; i--) {
      long end = c.getTimeInMillis();
      c.set(Calendar.HOUR_OF_DAY, 0);
      c.set(Calendar.MINUTE, 0);
      c.set(Calendar.SECOND, 0);
      c.set(Calendar.MILLISECOND, 0);
      long part = Math.min(ms, Math.max(0, end - c.getTimeInMillis()));
      if (editor != null)
        editor.putInt(slot(c), day(c)).putLong(slot(c) + ".ms", read(p, c) + part);
      if (week != null) week[i] += part;
      ms -= part;
      c.setTimeInMillis(c.getTimeInMillis() - 1);
    }
  }
}
