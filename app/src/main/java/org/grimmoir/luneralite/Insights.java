package org.grimmoir.luneralite;

import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;
import org.grimmoir.luneralite.analytics.Listening;
import org.grimmoir.luneralite.data.Songs.Track;
import org.grimmoir.luneralite.ui.components.Glyph;

/** A snapshot of existing counters. No additional playback logging or periodic redraws. */
final class Insights {
  private final Library a;
  private final Library.Page page;
  private final long[] week = new long[7];
  private final String[] dates = new String[7], days = new String[7];
  private final TextView[] columns = new TextView[7];
  private final List<Track> recent = new ArrayList<>();
  private final long audio, open;
  private long total;
  private int active, peak = 6, range = 1;
  private final int tint, quiet;
  private LinearLayout pulse, rotation;
  private TextView dayName, dayTime;
  private static final String[] PERIODS = {"Today", "7 days", "All time"};

  Insights(Library owner) {
    a = owner;
    tint = (a.PINK & 0xffffff) | (a.light ? 0x16000000 : 0x30000000);
    quiet = a.light ? 0xfff3f2f5 : 0xff302e36;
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
    for (int i = 0; i < 7; i++) {
      total += week[i];
      if (week[i] > 0) active++;
      if (week[i] > week[peak]) peak = i;
    }
    audio = a.audio == null ? a.prefs.getLong("listenMs", 0) : a.audio.listened();
    open =
        a.prefs.getLong("openMs", 0)
            + (a.opened == 0 ? 0 : SystemClock.elapsedRealtime() - a.opened);
    for (String id : a.prefs.getString("history", "").split(",")) {
      Track t = a.lookup.get(id);
      if (t != null) recent.add(t);
    }
    page = a.new Page("Listening Insights");
    LinearLayout header = (LinearLayout) page.host.getChildAt(0);
    header.removeViewAt(1);
    LinearLayout heading = a.box(false);
    heading.addView(text("Listening Insights", 18, a.FG));
    heading.addView(text("Offline  ·  Local history", 12, a.MUTED));
    a.fill(header, heading);
    header.addView(a.tool("Share listening time", Glyph.SHARE, this::share));
    a.gap(page.body, 8);
    LinearLayout periods = tabs(PERIODS, 1, this::showPulse);
    page.body.addView(periods);
    pulse = card();
    showPulse(range);
    activity();
    LinearLayout block = card();
    block.addView(section("Recent rotation"));
    a.gap(block, 5);
    block.addView(tabs(new String[] {"Songs", "Folders", "Artists"}, 0, this::showRotation));
    rotation = a.box(false);
    block.addView(rotation);
    showRotation(0);
    library();
    page.show();
  }

  private TextView text(String s, int size, int color) {
    TextView t = a.label(s, size, color);
    t.setPadding(0, 0, 0, 0);
    return t;
  }

  private TextView section(String title) {
    TextView t = text(title.toUpperCase(Locale.ROOT), 12, a.MUTED);
    t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    t.setLetterSpacing(.045f);
    return t;
  }

  private LinearLayout card() {
    a.gap(page.body, 10);
    LinearLayout b = a.box(false);
    GradientDrawable g = a.shape(a.CARD, 18);
    g.setStroke(1, a.light ? 0x191b1318 : 0x26ffffff);
    b.setBackground(g);
    b.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(12));
    page.body.addView(b);
    return b;
  }

  private String time(long ms) {
    long s = ms / 1000;
    if (s < 60) return s + "s";
    if (s < 3600) return s / 60 + "m " + s % 60 + "s";
    return s / 3600 + "h " + s / 60 % 60 + "m";
  }

  private LinearLayout tabs(String[] names, int initial, Library.Pick pick) {
    LinearLayout bar = a.box(true);
    bar.setBackground(a.shape(quiet, 24));
    bar.setPadding(a.dp(3), a.dp(3), a.dp(3), a.dp(3));
    for (int i = 0; i < names.length; i++) {
      int n = i;
      TextView t = text(names[i], 14, a.FG);
      t.setMinHeight(a.dp(40));
      t.setGravity(Gravity.CENTER);
      t.setOnClickListener(
          v -> {
            select(bar, n);
            pick.accept(n);
          });
      a.fill(bar, t);
    }
    select(bar, initial);
    return bar;
  }

  private void select(LinearLayout bar, int index) {
    for (int i = 0; i < bar.getChildCount(); i++) {
      TextView t = (TextView) bar.getChildAt(i);
      boolean on = i == index;
      t.setSelected(on);
      t.setTextColor(on ? a.PINK : a.MUTED);
      t.setTypeface(on ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
      t.setBackground(on ? a.shape(tint, 22) : null);
    }
  }

  private long value() {
    return range == 0 ? week[6] : range == 1 ? total : audio;
  }

  private void share() {
    String summary = "Lunera Lite · " + PERIODS[range] + "\nListening time · " + time(value());
    Intent send =
        new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, summary);
    try {
      a.startActivity(Intent.createChooser(send, "Share listening time"));
    } catch (ActivityNotFoundException e) {
      a.toast("No sharing app available");
    }
  }

  private void showPulse(int n) {
    range = n;
    pulse.removeAllViews();
    LinearLayout line = a.box(true);
    a.fill(line, section("Listening pulse"));
    TextView badge =
        text(
            n == 1 ? active + " active " + (active == 1 ? "day" : "days") : PERIODS[n], 12, a.PINK);
    badge.setBackground(a.shape(tint, 14));
    badge.setPadding(a.dp(9), a.dp(4), a.dp(9), a.dp(4));
    line.addView(badge);
    pulse.addView(line);
    pulse.addView(text(time(value()), 31, a.FG));
    long second = n == 2 ? open : n == 1 ? week[6] : total - week[6];
    long first = n == 2 ? audio : n == 1 ? total - week[6] : week[6];
    int other = a.light ? 0xffb26211 : 0xffffb65d;
    LinearLayout rail = a.box(true);
    rail.setBackground(a.shape(quiet, 5));
    a.gap(pulse, 6);
    pulse.addView(rail, -1, a.dp(8));
    for (int i = 0; i < 2; i++) {
      long ms = i == 0 ? first : second;
      if (ms == 0) continue;
      View segment = new View(a);
      segment.setBackground(a.shape(i == 0 ? a.PINK : other, 5));
      rail.addView(segment, new LinearLayout.LayoutParams(0, -1, (float) ms / (first + second)));
    }
    a.gap(pulse, 7);
    LinearLayout legend = a.box(true);
    a.fill(
        legend,
        text(
            (n == 2 ? "Playback" : n == 1 ? "Prior 6 days" : "Today") + " · " + time(first),
            12,
            a.PINK));
    legend.addView(
        text(
            (n == 2 ? "App open" : n == 1 ? "Today" : "Prior 6 days") + " · " + time(second),
            12,
            other));
    pulse.addView(legend);
  }

  private void activity() {
    LinearLayout b = card(), heading = a.box(true);
    a.fill(heading, section("Daily activity"));
    heading.addView(text("Last 7 days", 12, a.MUTED));
    b.addView(heading);
    a.gap(b, 6);
    LinearLayout chart = a.box(true);
    b.addView(chart);
    for (int i = 0; i < 7; i++) {
      int index = i;
      TextView t = columns[i] = text(days[i], 12, a.MUTED);
      t.setGravity(Gravity.CENTER);
      t.setCompoundDrawablePadding(a.dp(6));
      t.setContentDescription(dates[i] + " · " + time(week[i]));
      t.setOnClickListener(v -> highlight(index));
      a.fill(chart, t);
    }
    a.gap(b, 9);
    LinearLayout detail = a.box(true);
    detail.setBackground(a.shape(quiet, 11));
    detail.setPadding(a.dp(10), a.dp(8), a.dp(10), a.dp(8));
    dayName = text("", 14, a.FG);
    dayTime = text("", 14, a.PINK);
    dayTime.setTypeface(Typeface.DEFAULT_BOLD);
    a.fill(detail, dayName);
    detail.addView(dayTime);
    b.addView(detail);
    highlight(peak);
    a.gap(b, 7);
    LinearLayout footer = a.box(true);
    a.fill(footer, text("Daily avg · " + time(total / 7), 12, a.MUTED));
    footer.addView(text(total == 0 ? "No plays yet" : "Busiest · " + days[peak], 12, a.MUTED));
    b.addView(footer);
  }

  private void highlight(int index) {
    for (int i = 0; i < 7; i++) {
      if (columns[i].isSelected() == (i == index) && columns[i].getCompoundDrawables()[3] != null)
        continue;
      columns[i].setSelected(i == index);
      columns[i].setTextColor(i == index ? a.PINK : a.MUTED);
      columns[i].setCompoundDrawables(null, null, null, new Levels(i, index == i));
    }
    dayName.setText(index == 6 ? "Today · " + dates[index] : dates[index]);
    dayTime.setText(time(week[index]));
  }

  /** Four stacked levels scaled to the busiest day, drawn without a chart library. */
  private final class Levels extends android.graphics.drawable.Drawable {
    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    final int level;
    final boolean picked;

    Levels(int day, boolean selected) {
      picked = selected;
      level = week[peak] == 0 ? 0 : (int) Math.ceil(4.0 * week[day] / week[peak]);
      setBounds(
          0,
          0,
          Math.min(
              a.dp(36),
              Math.max(
                  a.dp(18), (a.getResources().getDisplayMetrics().widthPixels - a.dp(90)) / 7)),
          a.dp(80));
    }

    public void draw(Canvas c) {
      int w = getBounds().width(), h = a.dp(16), r = a.dp(5);
      for (int i = 0; i < 4; i++) {
        int y = a.dp(20) * (3 - i) + a.dp(2);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(i < level ? a.PINK : quiet);
        if (i < level) paint.setAlpha(255 - i * 25);
        c.drawRoundRect(1, y, w - 1, y + h, r, r, paint);
        if (picked) {
          paint.setColor(a.PINK);
          paint.setStyle(Paint.Style.STROKE);
          paint.setStrokeWidth(a.dp(1));
          c.drawRoundRect(1, y, w - 1, y + h, r, r, paint);
        }
      }
    }

    public void setAlpha(int value) {}

    public void setColorFilter(ColorFilter f) {}

    public int getOpacity() {
      return PixelFormat.TRANSLUCENT;
    }
  }

  private void showRotation(int mode) {
    rotation.removeAllViews();
    if (recent.isEmpty()) {
      a.note(rotation, "Play a song to start your recent list.");
      return;
    }
    Map<String, Integer> counts = new LinkedHashMap<>();
    for (Track t : recent) {
      String key = mode == 0 ? Long.toString(t.id) : mode == 1 ? t.folder : t.artist;
      Integer previous = counts.get(key);
      counts.put(key, previous == null ? 1 : previous + 1);
    }
    int rank = 0;
    for (Map.Entry<String, Integer> e : counts.entrySet()) {
      if (rank == 3) break;
      String key = e.getKey();
      int count = e.getValue();
      Track song = mode == 0 ? a.lookup.get(key) : null;
      String name = song != null ? song.title : mode == 1 ? a.shortPath(key) : key;
      String detail =
          song != null ? song.artist : count + (count == 1 ? " recent song" : " recent songs");
      LinearLayout row = a.box(true);
      row.setPadding(a.dp(8), a.dp(7), a.dp(10), a.dp(7));
      row.setBackground(a.shape(quiet, 12));
      a.gap(rotation, 6);
      rotation.addView(row);
      TextView number = text(String.valueOf(++rank), 14, a.PINK);
      number.setGravity(Gravity.CENTER);
      number.setTypeface(Typeface.DEFAULT_BOLD);
      number.setBackground(a.shape(tint, 9));
      row.addView(number, a.dp(31), a.dp(31));
      LinearLayout info = a.box(false);
      info.setPadding(a.dp(9), 0, a.dp(5), 0);
      TextView title = text(name, 15, a.FG);
      title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
      info.addView(title);
      info.addView(text(detail, 12, a.MUTED));
      a.fill(row, info);
      if (song != null) row.addView(text(a.time(song.duration), 13, a.MUTED));
      else {
        LinearLayout share = a.box(false);
        int percent = Math.round(100f * count / recent.size());
        TextView label = text(percent + "%", 13, a.FG);
        label.setGravity(Gravity.END);
        share.addView(label);
        a.gap(share, 4);
        FrameLayout line = new FrameLayout(a);
        line.setBackground(a.shape(a.SOFT, 4));
        View part = new View(a);
        part.setBackground(a.shape(a.PINK, 4));
        line.addView(part, Math.max(1, a.dp(50) * percent / 100), -1);
        share.addView(line, a.dp(50), a.dp(4));
        row.addView(share);
      }
    }
  }

  private void library() {
    LinearLayout b = card();
    b.addView(section("Your library"));
    a.gap(b, 6);
    LinearLayout metrics = a.box(true);
    b.addView(metrics);
    String[] names = {"Songs", "Favourites", "Recent"};
    int[] values = {
      a.songs.size(), a.prefs.getStringSet("fav", Collections.emptySet()).size(), recent.size()
    };
    for (int i = 0; i < 3; i++) {
      LinearLayout stat = a.box(false);
      stat.addView(text(String.valueOf(values[i]), 19, a.FG));
      stat.addView(text(names[i], 12, a.MUTED));
      a.fill(metrics, stat);
    }
    LinearLayout backdrop = card();
    backdrop.addView(section("Current backdrop"));
    a.gap(backdrop, 8);
    TextView name =
        text(
            a.frame.source != null ? "Custom image" : a.light ? "Light theme" : "Dark theme",
            15,
            a.FG);
    name.setCompoundDrawables(new Glyph(Glyph.IMAGE, a.PINK, a.dp(23)), null, null, null);
    name.setCompoundDrawablePadding(a.dp(10));
    backdrop.addView(name);
  }
}
