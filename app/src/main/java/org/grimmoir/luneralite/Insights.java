package org.grimmoir.luneralite;

import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;
import org.grimmoir.luneralite.analytics.Listening;
import org.grimmoir.luneralite.ui.components.Glyph;

final class Insights {
  final Library a;
  final long[] week = new long[7];
  final String[] days = new String[7], dates = new String[7];
  final View[] bars = new View[7];
  final TextView[] captions = new TextView[7];
  final TextView date, value;

  String duration(long ms) {
    long seconds = ms / 1000;
    if (seconds < 60) return seconds + " sec";
    if (seconds < 3600) return seconds / 60 + " min " + seconds % 60 + " sec";
    return seconds / 3600 + " hr " + seconds / 60 % 60 + " min";
  }

  Insights(Library owner) {
    a = owner;
    Library.Page page = a.new Page("Listening activity");
    Calendar c = Calendar.getInstance();
    SimpleDateFormat fmt = new SimpleDateFormat("EEE, d MMM", Locale.getDefault());
    for (int i = 6; i >= 0; i--) {
      week[i] = Listening.read(a.prefs, c);
      days[i] = c.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, Locale.getDefault());
      dates[i] = fmt.format(c.getTime());
      c.add(Calendar.DATE, -1);
    }
    if (a.audio != null && a.audio.startedAt != 0)
      Listening.split(a.prefs, null, SystemClock.elapsedRealtime() - a.audio.startedAt, week);
    long total = 0;
    int peak = 6, count = 0;
    for (int i = 0; i < 7; i++) {
      total += week[i];
      if (week[i] > week[peak]) peak = i;
      if (week[i] > 0) count++;
    }
    LinearLayout card = page.block();
    card.setPadding(a.dp(8), a.dp(12), a.dp(8), a.dp(6));
    LinearLayout summary = a.box(true);
    a.fill(summary, a.label("Last 7 days", 14, a.MUTED));
    TextView badge = a.label(count + " active " + (count == 1 ? "day" : "days"), 12, a.PINK);
    badge.setBackground(a.shape((a.PINK & 0xffffff) | 0x22000000, 14));
    summary.addView(badge);
    card.addView(summary);
    TextView big = a.label(duration(total), 26, a.FG);
    big.setTypeface(Typeface.DEFAULT_BOLD);
    card.addView(big);
    LinearLayout chart = a.box(true);
    chart.setGravity(Gravity.BOTTOM);
    card.addView(chart);
    for (int i = 0; i < 7; i++) {
      int n = i;
      LinearLayout col = a.box(false);
      col.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
      int h =
          week[i] == 0
              ? 0
              : Math.max(a.dp(3), Math.round(a.dp(95) * (week[i] / (float) week[peak])));
      FrameLayout rail = new FrameLayout(a);
      rail.setBackground(a.shape(a.SOFT, 8));
      bars[i] = new View(a);
      rail.addView(bars[i], new FrameLayout.LayoutParams(-1, h, Gravity.BOTTOM));
      col.addView(rail, a.dp(17), a.dp(95));
      captions[i] = a.label(days[i], 11, a.MUTED);
      captions[i].setGravity(Gravity.CENTER);
      captions[i].setPadding(0, 0, 0, 0);
      col.addView(captions[i], -1, a.dp(30));
      col.setContentDescription(dates[i] + " " + duration(week[i]));
      col.setOnClickListener(v -> select(n));
      a.fill(chart, col);
    }
    LinearLayout picker = a.box(true);
    picker.setBackground(a.shape(a.INK, 14));
    date = a.label("", 13, a.MUTED);
    value = a.label("", 14, a.FG);
    picker.setMinimumHeight(a.dp(46));
    a.fill(picker, date);
    picker.addView(value);
    card.addView(picker);
    select(6);
    LinearLayout pair = a.box(true);
    a.gap(page.body, 12);
    page.body.addView(pair);
    tile(pair, "Daily average", duration(total / 7), Glyph.CLOCK);
    pair.addView(new Space(a), a.dp(10), 1);
    tile(pair, "Busiest day", total == 0 ? "No plays" : dates[peak], Glyph.SONG);
    LinearLayout b = page.block();
    a.heading(b, "All time");
    a.metric(
        b,
        "Listening",
        duration(a.audio == null ? a.prefs.getLong("listenMs", 0) : a.audio.listened()));
    a.metric(
        b,
        "App open",
        duration(
            a.prefs.getLong("openMs", 0)
                + (a.opened == 0 ? 0 : SystemClock.elapsedRealtime() - a.opened)));
    b = page.block();
    a.heading(b, "Library");
    a.metric(b, "Songs", String.valueOf(a.songs.size()));
    a.metric(
        b,
        "Favourites",
        String.valueOf(a.prefs.getStringSet("fav", Collections.emptySet()).size()));
    String history = a.prefs.getString("history", "");
    a.metric(
        b, "Recently played", String.valueOf(history.isEmpty() ? 0 : history.split(",").length));
    a.note(
        b,
        "Tap a day for its total. The average includes all seven days. Listening data stays on this"
            + " device.");
    page.show();
  }

  void tile(LinearLayout parent, String name, String text, int glyph) {
    LinearLayout box = a.box(false);
    box.setBackground(a.shape(a.CARD, 17));
    box.setPadding(a.dp(4), a.dp(10), a.dp(4), a.dp(10));
    TextView label = a.label(name, 12, a.MUTED);
    label.setCompoundDrawables(new Glyph(glyph, a.PINK, a.dp(15)), null, null, null);
    label.setCompoundDrawablePadding(a.dp(5));
    box.addView(label);
    TextView score = a.label(text, 16, a.FG);
    score.setTypeface(Typeface.DEFAULT_BOLD);
    box.addView(score);
    a.fill(parent, box);
  }

  void select(int day) {
    for (int i = 0; i < 7; i++) {
      bars[i].setBackground(a.shape(day == i ? a.PINK : 0xff9087df, 8));
      captions[i].setTextColor(i == day ? a.PINK : a.MUTED);
    }
    date.setText(day == 6 ? "Today" : dates[day]);
    value.setText(duration(week[day]));
  }
}
