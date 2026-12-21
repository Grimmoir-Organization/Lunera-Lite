package org.grimmoir.luneralite;

import static org.grimmoir.luneralite.data.Songs.Track;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import org.grimmoir.luneralite.Library.*;
import org.grimmoir.luneralite.data.Songs;
import org.grimmoir.luneralite.lyrics.LyricLines;
import org.grimmoir.luneralite.ui.components.Glyph;

final class PlayerScreen {
  private final Library host;
  private TextView outputLabel;
  private Devices devices;
  private final AudioDeviceCallback outputs =
      new AudioDeviceCallback() {
        public void onAudioDevicesAdded(AudioDeviceInfo[] added) {
          updateOutput();
        }

        public void onAudioDevicesRemoved(AudioDeviceInfo[] removed) {
          updateOutput();
        }
      };

  private AudioManager manager() {
    return (AudioManager) host.getSystemService(Context.AUDIO_SERVICE);
  }

  private void updateOutput() {
    if (outputLabel == null) return;
    AudioDeviceInfo d = Devices.current(host, manager());
    String name = d == null ? "Automatic" : Devices.name(host, d);
    int icon = d == null ? Glyph.AIR : host.prefs.getInt(Devices.key(d) + ".icon", Devices.icon(d));
    outputLabel.setText(name);
    outputLabel.setCompoundDrawables(null, new Glyph(icon, host.FG, host.dp(21)), null, null);
  }

  PlayerScreen(Library host) {
    this.host = host;
  }

  void screen() {
    boolean keep =
        host.prefs.getBoolean("screen", false) && host.audio != null && host.audio.playing;
    host.getWindow().getDecorView().setKeepScreenOn(keep);
    if (host.full != null && host.full.isShowing())
      host.full.getWindow().getDecorView().setKeepScreenOn(keep);
  }

  void updatePlayer() {
    screen();
    host.rows.notifyDataSetChanged();
    if (host.audio == null || host.audio.current() == null) return;
    if (host.openFromCard && host.resumed) {
      host.openFromCard = false;
      openPlayer();
    }
    Track t = host.audio.current();
    host.player.setVisibility(View.VISIBLE);
    host.ticker(host.mini, t.title);
    host.ticker(host.miniArtist, t.artist);
    host.imageLoader.thumb(host.miniCover, t);
    host.icon(host.toggle, host.audio.playing ? Glyph.PAUSE : Glyph.PLAY, host.FG);
    if (host.full != null && host.full.isShowing()) {
      if (devices != null && devices.sheet.isShowing()) devices.track();
      updateOutput();
      host.imageLoader.loadCover(t);
      host.ticker(host.fullTitle, t.title);
      host.ticker(host.artist, t.artist);
      host.fullButton.setImageDrawable(
          new Glyph(host.audio.playing ? Glyph.PAUSE : Glyph.PLAY, host.FG, host.dp(60)));
      host.fullButton.setContentDescription(host.audio.playing ? "Pause" : "Play");
      boolean fav = host.prefs.getStringSet("fav", Collections.emptySet()).contains(Songs.key(t));
      host.icon(host.like, Glyph.FAV, fav ? host.PINK : host.FG);
      host.like.setContentDescription(fav ? "Remove favourite" : "Add favourite");
      modes();
      tick();
    }
  }

  void modes() {
    updateOptions();
    host.icon(host.shuffle, Glyph.SHUFFLE, host.audio.shuffle ? host.PINK : host.FG);
  }

  void queue() {
    if (host.audio == null) return;
    List<Track> tracks = new ArrayList<>(host.audio.queue);
    int selected = host.audio.index;
    LinearLayout panel = host.box(false);
    Dialog d = host.page(panel, true);
    panel.setPadding(host.dp(16), host.dp(12), host.dp(16), host.dp(8));
    panel.addView(host.header("Play queue", d));
    panel.addView(
        host.item(
            "Saved queues",
            Glyph.LIST,
            () -> {
              d.dismiss();
              host.trackActions.savedQueue(null);
            }));
    ListView q = new ListView(host);
    q.setDivider(null);
    host.fill(panel, q);
    q.setAdapter(
        new BaseAdapter() {
          public int getCount() {
            return tracks.size();
          }

          public Track getItem(int i) {
            return tracks.get(i);
          }

          public long getItemId(int i) {
            return i;
          }

          public View getView(int i, View old, ViewGroup parent) {
            LinearLayout row = (LinearLayout) old;
            if (row == null) {
              row = host.box(true);
              row.setPadding(host.dp(8), host.dp(8), host.dp(8), host.dp(8));
              ImageView tile = new ImageView(host);
              host.round(tile, 9);
              row.addView(tile, host.dp(46), host.dp(46));
              LinearLayout info = host.box(false);
              info.addView(host.label("", 16, host.FG));
              info.addView(host.label("", 13, host.MUTED));
              host.fill(row, info);
              row.addView(host.label("", 13, host.MUTED));
            }
            Track t = getItem(i);
            host.imageLoader.thumb((ImageView) row.getChildAt(0), t);
            LinearLayout info = (LinearLayout) row.getChildAt(1);
            TextView name = (TextView) info.getChildAt(0);
            name.setText(t.title);
            name.setTextColor(i == selected ? host.PINK : host.FG);
            ((TextView) info.getChildAt(1)).setText(t.artist);
            ((TextView) row.getChildAt(2)).setText(host.time(t.duration));
            row.setBackground(host.shape(i == selected ? host.GLASS : 0, 16));
            return row;
          }
        });
    q.setOnItemClickListener(
        (parent, v, i, id) -> {
          d.dismiss();
          if (host.audio != null) host.audio.select(tracks, i);
        });
    d.show();
    q.setSelection(Math.max(0, selected - 1));
  }

  void openPlayer() {
    if (host.audio == null
        || host.audio.current() == null
        || (host.full != null && host.full.isShowing())) return;
    Diagnostics.action = "Open player";
    LinearLayout l = host.box(false);
    l.setTag("player");
    host.full = host.page(l, true);
    boolean compact = host.getResources().getConfiguration().screenHeightDp < 660;
    l.setPadding(host.dp(22), host.dp(4), host.dp(22), host.dp(8));
    ScrollView scroll = new ScrollView(host);
    scroll.setFillViewport(true);
    ViewGroup parent = (ViewGroup) l.getParent();
    parent.removeView(l);
    parent.addView(scroll, -1, -1);
    scroll.addView(l, -1, -2);
    LinearLayout head = host.box(true);
    head.addView(host.tool("Collapse", Glyph.DOWN, host.full::dismiss));
    TextView heading = host.label("Now playing", 15, host.FG);
    heading.setTypeface(Typeface.create("sans-serif-medium", 0));
    heading.setGravity(Gravity.CENTER);
    host.fill(head, heading);
    head.addView(host.tool("Focus playing song", Glyph.FOCUS, host.librarySearch::focusSong));
    l.addView(head);
    FrameLayout well = new FrameLayout(host);
    well.setMinimumHeight(host.dp(140));
    host.fill(l, well);
    FrameLayout square = host.coverFrame = new FrameLayout(host);
    square.setOutlineProvider(
        new ViewOutlineProvider() {
          @Override
          public void getOutline(View v, Outline o) {
            o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), host.dp(22));
          }
        });
    square.setClipToOutline(true);
    host.cover = new ImageView(host);
    host.cover.setScaleType(ImageView.ScaleType.FIT_CENTER);
    square.addView(host.cover, -1, -1);
    well.addView(square, new FrameLayout.LayoutParams(1, 1, Gravity.CENTER));
    well.addOnLayoutChangeListener(
        (v, a, b, c, d, e, f, g, h) -> {
          int size = Math.max(1, Math.min(c - a, d - b) - host.dp(12));
          if (square.getLayoutParams().width != size)
            square.setLayoutParams(new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        });
    LinearLayout info = host.box(true);
    LinearLayout names = host.box(false);
    host.fullTitle = host.label("", 22, host.FG);
    host.artist = host.label("", 16, host.MUTED);
    host.fullTitle.setPadding(0, 0, 0, 0);
    host.artist.setPadding(0, 0, 0, 0);
    names.addView(host.fullTitle);
    names.addView(host.artist);
    host.fill(info, names);
    host.like =
        host.tool(
            "Add favourite",
            Glyph.FAV,
            () -> {
              Set<String> fav =
                  new HashSet<>(host.prefs.getStringSet("fav", Collections.emptySet()));
              String id = Songs.key(host.audio.current());
              if (!fav.remove(id)) fav.add(id);
              host.prefs.edit().putStringSet("fav", fav).apply();
              host.refresh();
            });
    info.addView(host.like);
    info.addView(
        host.tool(
            "Player options",
            Glyph.MORE,
            () -> host.trackActions.playerMenu(info, host.audio.current())));
    l.addView(info);
    host.gap(l, 2);
    host.bar = host.slider(0, x -> {}, true);
    host.bar.setContentDescription("Seek");
    host.bar.setProgressTintList(android.content.res.ColorStateList.valueOf(host.FG));
    host.bar.setThumbTintList(android.content.res.ColorStateList.valueOf(host.FG));
    host.bar.setOnSeekBarChangeListener(
        new SeekBar.OnSeekBarChangeListener() {
          public void onProgressChanged(SeekBar b, int p, boolean user) {
            if (user) {
              host.elapsed.setText(host.time(p));
              if (!b.isPressed() && host.audio != null) host.audio.seek(p);
            }
          }

          public void onStartTrackingTouch(SeekBar b) {}

          public void onStopTrackingTouch(SeekBar b) {
            if (host.audio != null) host.audio.seek(b.getProgress());
          }
        });
    l.addView(host.bar, -1, host.dp(52));
    LinearLayout times = host.box(true);
    host.elapsed = host.label("", 12, host.MUTED);
    host.end = host.label("", 12, host.MUTED);
    host.elapsed.setPadding(0, 0, 0, 0);
    host.end.setPadding(0, 0, 0, 0);
    host.fill(times, host.elapsed);
    times.addView(host.end);
    l.addView(times);
    LinearLayout controls = host.box(true);
    host.shuffle =
        host.tool(
            "Shuffle",
            Glyph.SHUFFLE,
            () -> {
              host.audio.shuffle = !host.audio.shuffle;
              host.audio.saveModes();
              modes();
            });

    controls.addView(host.shuffle, host.dp(40), host.dp(46));
    host.fill(
        controls, host.transport("Previous", Glyph.PREV, 40, () -> host.audio.step(-1, false)));
    host.fullButton = host.transport("Play", Glyph.PLAY, 60, () -> host.audio.toggle());
    controls.addView(host.fullButton, host.dp(76), host.dp(compact ? 68 : 82));
    host.fill(controls, host.transport("Next", Glyph.NEXT, 40, () -> host.audio.step(1, false)));
    controls.addView(
        host.tool("Play speed & pitch", Glyph.SORT, this::tempo), host.dp(42), host.dp(46));
    l.addView(controls);
    host.gap(l, compact ? 2 : 12);
    soundControls(l);
    host.full.setOnDismissListener(
        d -> {
          manager().unregisterAudioDeviceCallback(outputs);
          outputLabel = null;
          if (devices != null) devices.sheet.dismiss();
          host.timerText = null;
          host.bar.removeCallbacks(host.pulse);
          host.cover.setImageDrawable(null);
          host.artworkId = -1;
          host.artGeneration++;
        });
    host.full.show();
    manager().registerAudioDeviceCallback(outputs, null);
    updatePlayer();
  }

  void timer() {
    Playback service = host.audio;
    if (service == null) {
      host.toast("Player is starting");
      return;
    }
    Dialog d = new Dialog(host, android.R.style.Theme_Material_NoActionBar);
    host.dialogs.add(d);
    Window w = d.getWindow();
    w.setBackgroundDrawable(new ColorDrawable(0));
    w.setWindowAnimations(0);
    w.setGravity(Gravity.CENTER);
    w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
    w.setDimAmount(.42f);
    LinearLayout b = host.box(false);
    b.setBackground(host.shape(host.CARD, 24));
    b.setPadding(host.dp(16), host.dp(18), host.dp(16), host.dp(20));
    ScrollView scroll = new ScrollView(host);
    scroll.addView(b);
    d.setContentView(scroll);
    w.setLayout(
        Math.min(host.dp(400), host.getResources().getDisplayMetrics().widthPixels - host.dp(20)),
        -2);
    d.setCanceledOnTouchOutside(true);
    b.addView(host.label("Sleep timer", 22, host.FG));
    TextView state = host.label("", 14, host.MUTED);
    state.setMinHeight(host.dp(42));
    b.addView(state);
    int[] minutes = {service.timerMinutes};
    boolean[] finish = {service.finishSong};
    TextView duration = host.label(minutes[0] + " minutes", 16, host.FG);
    duration.setMinHeight(host.dp(48));
    duration.setCompoundDrawablePadding(host.dp(12));
    duration.setCompoundDrawables(new Glyph(Glyph.RADIO, host.PINK, host.dp(22)), null, null, null);
    b.addView(duration);
    SeekBar scale =
        host.slider(
            0,
            n -> {
              minutes[0] = (n + 1) * 5;
              duration.setText(minutes[0] + " minutes");
            });
    scale.setMax(23);
    scale.setProgress(minutes[0] / 5 - 1);
    scale.setContentDescription("Timer minutes");
    b.addView(scale, -1, host.dp(48));
    TextView check = host.label("Finish the song after the timer", 15, host.FG);
    check.setSingleLine(false);
    check.setMinHeight(host.dp(60));
    check.setCompoundDrawablePadding(host.dp(12));
    Runnable mark =
        () -> {
          check.setCompoundDrawables(
              new Glyph(
                  finish[0] ? Glyph.CHECKED : Glyph.EMPTY,
                  finish[0] ? host.PINK : host.MUTED,
                  host.dp(22)),
              null,
              null,
              null);
          check.setContentDescription(check.getText() + (finish[0] ? ", on" : ", off"));
        };
    check.setOnClickListener(
        v -> {
          finish[0] = !finish[0];
          mark.run();
        });
    mark.run();
    b.addView(check);
    TextView off =
        host.button(
            "Turn off",
            15,
            () -> {
              service.timer(0, false);
              d.dismiss();
            });
    b.addView(off);
    LinearLayout actions = host.box(true);
    actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
    actions.addView(host.button("Cancel", 15, d::dismiss), host.dp(92), host.dp(48));
    actions.addView(
        host.confirm(
            "OK",
            () -> {
              service.timer(minutes[0], finish[0]);
              d.dismiss();
            }));
    b.addView(actions);
    Runnable tick =
        new Runnable() {
          public void run() {
            long left = service.timerUntil - SystemClock.elapsedRealtime();
            state.setText(
                service.afterTrack
                    ? "Finishing current song"
                    : left > 0 ? host.time((int) left + 999) + " remaining" : "Timer off");
            off.setVisibility(service.afterTrack || left > 0 ? View.VISIBLE : View.GONE);
            if (left > 0) state.postDelayed(this, 1100);
          }
        };
    d.setOnDismissListener(x -> state.removeCallbacks(tick));
    d.show();
    tick.run();
  }

  TextView option(String name, int type, Runnable action) {
    TextView v = host.button(name, 11, action);
    v.setTextColor(host.FG);
    v.setPadding(0, host.dp(9), 0, host.dp(6));
    v.setCompoundDrawablePadding(host.dp(8));
    v.setCompoundDrawables(null, new Glyph(type, host.FG, host.dp(22)), null, null);
    v.setContentDescription(name);
    return v;
  }

  void updateOptions() {
    if (host.timerText == null || host.audio == null) return;
    long remaining = host.audio.timerUntil - SystemClock.elapsedRealtime();
    host.timerText.setText(
        host.audio.afterTrack
            ? "End of song"
            : remaining > 0 ? host.time((int) remaining) : "Sleep timer");
    String r = new String[] {"Repeat off", "Repeat all", "Repeat one"}[host.audio.repeat];
    host.repeat.setText(r);
    host.repeat.setContentDescription(r);
    host.repeat.setCompoundDrawables(
        null,
        new Glyph(
            host.audio.repeat == 2 ? Glyph.ONE : Glyph.REPEAT,
            host.audio.repeat == 0 ? host.FG : host.PINK,
            host.dp(22)),
        null,
        null);
  }

  void soundControls(LinearLayout l) {
    LinearLayout actions = host.box(true);
    host.timerText = option("Sleep timer", Glyph.MOON, this::timer);
    host.fill(actions, host.timerText);
    host.fill(
        actions,
        option("Details", Glyph.INFO, () -> host.trackActions.details(host.audio.current())));
    host.repeat =
        option(
            "Repeat off",
            Glyph.REPEAT,
            () -> {
              host.audio.repeat = (host.audio.repeat + 1) % 3;
              host.audio.saveModes();
              updateOptions();
            });
    host.fill(actions, host.repeat);
    host.fill(actions, option("Equalizer", Glyph.EQ, this::equalizer));
    if (host.prefs.getBoolean("showOptions", true)) l.addView(actions);
    LinearLayout footer = host.box(true);
    host.fill(footer, host.transport("Lyrics", Glyph.QUOTE, 22, this::lyrics));
    outputLabel = host.label("", 11, host.FG);
    outputLabel.setGravity(Gravity.CENTER);
    outputLabel.setPadding(0, host.dp(3), 0, host.dp(3));
    outputLabel.setMinHeight(host.dp(48));
    outputLabel.setCompoundDrawablePadding(host.dp(3));
    outputLabel.setContentDescription("Audio output");
    outputLabel.setOnClickListener(v -> output());
    host.fill(footer, outputLabel);
    host.fill(footer, host.transport("Queue", Glyph.LIST, 22, this::queue));
    l.addView(footer);
    updateOptions();
  }

  void output() {
    devices = new Devices(host, this::updateOutput);
    devices.show();
  }

  void tempo() {
    if (host.audio == null) return;
    LinearLayout b = host.box(false);
    Dialog d = host.sheet("Play speed & pitch", b);
    int[] values = {
      Math.round(100 * host.prefs.getFloat("speed", 1)),
      Math.round(100 * host.prefs.getFloat("pitch", 1))
    };
    SeekBar[] sliders = new SeekBar[2];
    for (int i = 0; i < 2; i++) {
      int n = i;
      String name = i == 0 ? "Speed" : "Pitch";
      TextView title = host.label("", 16, host.FG);
      b.addView(title);
      Runnable render =
          () -> title.setText(String.format(Locale.ROOT, "%s     %.2f×", name, values[n] / 100f));
      SeekBar s =
          host.slider(
              0,
              x -> {
                values[n] = x + 50;
                render.run();
              });
      sliders[i] = s;
      s.setContentDescription(name);
      s.setMax(150);
      s.setProgress(values[i] - 50);
      b.addView(s, -1, host.dp(52));
      render.run();
    }
    LinearLayout buttons = host.box(true);
    host.fill(
        buttons,
        host.button(
            "Reset",
            16,
            () -> {
              for (int i = 0; i < 2; i++) {
                values[i] = 100;
                sliders[i].setProgress(50);
                ((TextView) b.getChildAt(i * 2))
                    .setText((i == 0 ? "Speed" : "Pitch") + "     1.00×");
              }
            }));
    host.fill(
        buttons,
        host.button(
            "Apply",
            16,
            () -> {
              if (host.audio != null) host.audio.tempo(values[0] / 100f, values[1] / 100f);
              d.dismiss();
            }));
    b.addView(buttons);
    d.show();
  }

  void equalizer() {
    if (host.audio == null || !host.audio.ready) {
      host.toast("Play a song first");
      return;
    }
    if (!host.audio.attachEq()) {
      LinearLayout body = host.box(false);
      Dialog d = host.sheet("Equalizer", body);
      host.note(
          body,
          "This audio driver has no adjustable bands. You can check the Android sound panel.");
      body.addView(
          host.item(
              "Sound settings",
              Glyph.VOLUME,
              () -> {
                d.dismiss();
                host.launch(new Intent(android.provider.Settings.ACTION_SOUND_SETTINGS));
              }));
      d.show();
      return;
    }
    try {
      new TonePanel(host, host.audio.eq);
    } catch (RuntimeException e) {
      host.toast("Equalizer unavailable for this track");
    }
  }

  void lyrics() {
    if (host.audio == null || host.audio.current() == null) return;
    Track track = host.audio.current();
    host.lyricKey = "lyrics:" + track.id;
    Page page = host.new Page("Lyrics");
    LinearLayout b = page.body;
    Dialog d = page.dialog;
    String value = host.prefs.getString(host.lyricKey, "");
    TextView song = host.label(track.title, 18, host.FG);
    b.addView(song);
    host.note(b, track.artist);
    b.addView(
        host.item(
            "Import LRC or TXT",
            Glyph.QUOTE,
            () -> {
              d.dismiss();
              host.backupScreen.document(
                  new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*"), 54);
            }));
    if (!value.isEmpty())
      b.addView(
          host.button(
              "Remove lyrics",
              16,
              () -> {
                host.prefs.edit().remove(host.lyricKey).apply();
                d.dismiss();
              }));
    LyricLines parsed = new LyricLines(value);
    TextView lines =
        host.label(
            value.isEmpty() ? "Choose local lyrics for this song" : parsed.text,
            22,
            parsed.offsets.isEmpty() ? host.FG : host.MUTED);
    lines.setSingleLine(false);
    lines.setLineSpacing(host.dp(9), 1);
    b.addView(lines);
    d.show();
    if (parsed.offsets.isEmpty()) return;
    lines.setText(parsed.text, TextView.BufferType.SPANNABLE);
    android.text.Spannable text = (android.text.Spannable) lines.getText();
    android.text.style.ForegroundColorSpan accent =
        new android.text.style.ForegroundColorSpan(host.FG);
    long[] manual = {0};
    page.sc.setOnTouchListener(
        (v, event) -> {
          manual[0] = SystemClock.uptimeMillis() + 6000;
          return false;
        });
    Runnable follow =
        new Runnable() {
          int previous = -2;

          public void run() {
            if (!d.isShowing() || host.isDestroyed()) return;
            if (host.audio == null
                || host.audio.current() == null
                || host.audio.current().id != track.id) {
              d.dismiss();
              return;
            }
            if (host.resumed && lines.getLayout() != null) {
              int offset = parsed.lineAt(host.audio.position());
              if (offset != previous) {
                text.removeSpan(accent);
                previous = offset;
                if (offset >= 0) {
                  text.setSpan(
                      accent,
                      offset,
                      parsed.text.indexOf('\n', offset),
                      android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                  if (SystemClock.uptimeMillis() > manual[0]) {
                    int y =
                        lines.getLayout().getLineTop(lines.getLayout().getLineForOffset(offset));
                    page.sc.scrollTo(0, Math.max(0, lines.getTop() + y - page.sc.getHeight() / 3));
                  }
                }
              }
            }
            if (host.resumed) lines.postDelayed(this, host.audio.playing ? 350 : 1000);
          }
        };
    host.lyricView = lines;
    host.lyricFollow = follow;
    d.setOnDismissListener(
        x -> {
          lines.removeCallbacks(follow);
          if (host.lyricView == lines) {
            host.lyricView = null;
            host.lyricFollow = null;
          }
        });
    lines.post(follow);
  }

  void tick() {
    if (host.bar == null) return;
    host.bar.removeCallbacks(host.pulse);
    if (!host.resumed || host.full == null || !host.full.isShowing() || host.audio == null) return;
    updateOptions();
    int length = host.audio.duration(), pos = host.audio.position();
    if (!host.bar.isPressed()) {
      host.bar.setMax(length);
      host.bar.setProgress(pos);
    }
    if (!host.bar.isPressed()) host.elapsed.setText(host.time(pos));
    host.end.setText(host.time(length));
    if (host.audio.playing) host.bar.postDelayed(host.pulse, 1000);
  }
}
