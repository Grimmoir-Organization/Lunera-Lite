package org.grimmoir.luneralite;

import android.app.Dialog;
import android.content.*;
import android.database.ContentObserver;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.grimmoir.luneralite.ui.components.Glyph;

final class Devices {
  final Library a;
  final AudioManager manager;
  final Handler main = new Handler(Looper.getMainLooper());
  final LinearLayout routes;
  LinearLayout quality;
  final TextView percent;
  final SeekBar volume;
  final Dialog sheet;

  int last = 1;
  final AudioDeviceCallback callback =
      new AudioDeviceCallback() {
        public void onAudioDevicesAdded(AudioDeviceInfo[] devices) {
          refresh();
        }

        public void onAudioDevicesRemoved(AudioDeviceInfo[] devices) {
          refresh();
        }
      };
  final ContentObserver observer =
      new ContentObserver(main) {
        public void onChange(boolean self) {
          sync();
        }
      };

  Dialog surface(LinearLayout body) {
    Dialog d = new Dialog(a, android.R.style.Theme_Material_NoActionBar);
    a.dialogs.add(d);
    Window w = d.getWindow();
    w.setBackgroundDrawable(new ColorDrawable(0));
    w.setWindowAnimations(0);
    w.setGravity(Gravity.CENTER);
    w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
    w.setDimAmount(.46f);
    body.setPadding(a.dp(20), a.dp(14), a.dp(20), a.dp(20));
    ScrollView scroll = new ScrollView(a);
    scroll.setBackground(a.shape(a.CARD, 30));
    scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
    scroll.addView(body);
    d.setContentView(scroll);
    d.setCanceledOnTouchOutside(true);
    w.setLayout(
        Math.min(a.dp(520), a.getResources().getDisplayMetrics().widthPixels - a.dp(24)), -2);
    return d;
  }

  void heading(LinearLayout b, Runnable close) {
    LinearLayout row = a.box(true);
    TextView text = a.label("Audio devices", 21, a.FG);
    text.setTypeface(Typeface.DEFAULT_BOLD);
    text.setPadding(0, 0, 0, 0);
    a.fill(row, text);
    row.addView(a.button("Done", 15, close));
    b.addView(row);
    a.gap(b, 12);
  }

  private final TextView title, artist;
  private final ImageView art;
  private ClipDrawable fill;
  private long songId = -1;
  private static final int WHITE = 0xffffffff, SUB = 0xffc8c7cc, BASE = 0xff1d1c20;
  private final Runnable changed;

  Devices(Library activity, Runnable changed) {
    a = activity;
    this.changed = changed;
    manager = (AudioManager) a.getSystemService(Context.AUDIO_SERVICE);
    LinearLayout body = a.box(false);
    sheet = surface(body);
    sheet.setTitle("Audio devices");
    sheet.setVolumeControlStream(AudioManager.STREAM_MUSIC);
    Window w = sheet.getWindow();
    w.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
    w.setDimAmount(.12f);
    Rect bounds = new Rect();
    a.full.getWindow().getDecorView().getWindowVisibleDisplayFrame(bounds);
    WindowManager.LayoutParams lp = w.getAttributes();
    lp.width = Math.min(a.dp(310), Math.round(bounds.width() * .82f));
    lp.y = a.dp(57);
    w.setAttributes(lp);
    ScrollView sc = (ScrollView) body.getParent();
    GradientDrawable panel = a.shape(BASE, 30);
    panel.setStroke(1, 0x42ffffff);
    sc.setBackground(panel);
    sc.setClipToOutline(true);
    body.setPadding(a.dp(14), a.dp(14), a.dp(14), a.dp(5));
    LinearLayout header = a.box(true);
    art = new ImageView(a);
    a.round(art, 9);
    header.addView(art, a.dp(48), a.dp(48));
    LinearLayout labels = a.box(false);
    title = a.label("", 17, WHITE);
    title.setTypeface(Typeface.create("sans-serif-medium", 0));
    artist = a.label("", 15, SUB);
    for (TextView t : new TextView[] {title, artist}) {
      t.setPadding(a.dp(10), 0, 0, 0);
      labels.addView(t);
    }
    a.fill(header, labels);
    body.addView(header);
    a.gap(body, 6);
    routes = a.box(false);
    body.addView(routes);
    a.gap(body, 8);
    LinearLayout controls = a.box(false);
    controls.setBackground(a.shape(0xff29282e, 22));
    controls.setPadding(a.dp(12), 0, a.dp(12), a.dp(6));
    LinearLayout label = a.box(true);
    TextView mute = a.label("Volume", 14, WHITE);
    mute.setCompoundDrawables(new Glyph(Glyph.VOLUME, WHITE, a.dp(20)), null, null, null);
    mute.setCompoundDrawablePadding(a.dp(7));
    mute.setContentDescription("Mute or restore");
    mute.setPadding(a.dp(3), 0, 0, 0);
    mute.setOnClickListener(v -> set(a.level() > 0 ? 0 : last));
    a.fill(label, mute);
    percent = a.label("", 14, WHITE);
    percent.setTypeface(Typeface.DEFAULT_BOLD);
    percent.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
    percent.setMinWidth(a.dp(55));
    percent.setContentDescription("Volume up");
    percent.setOnClickListener(v -> set(a.level() + 1));
    label.addView(percent, -2, a.dp(44));
    controls.addView(label);
    volume = a.slider(0, this::set, true, WHITE);
    volume.setContentDescription("Media volume");
    volume.setMax(Math.max(1, manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)));
    controls.addView(volume);
    body.addView(controls);
    TextView more = a.label("Audio options…", 15, SUB);
    more.setPadding(a.dp(15), 0, 0, 0);
    more.setMinHeight(a.dp(46));
    more.setOnClickListener(v -> more());
    body.addView(more);
  }

  private void more() {
    LinearLayout body = a.box(false);
    Dialog dialog = surface(body);
    heading(body, dialog::dismiss);
    body.addView(a.label("Audio quality", 16, a.FG));
    quality = a.box(true);
    quality.setBackground(a.shape(a.SOFT, 24));
    quality.setClipToOutline(true);
    body.addView(quality);
    options();
    a.gap(body, 12);
    body.addView(
        a.item(
            "Bluetooth settings",
            Glyph.AIR,
            () -> a.launch(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS))));
    body.addView(
        a.item(
            "Sound settings",
            Glyph.VOLUME,
            () -> a.launch(new Intent(Settings.ACTION_SOUND_SETTINGS))));
    dialog.show();
  }

  void track() {
    org.grimmoir.luneralite.data.Songs.Track t = a.audio == null ? null : a.audio.current();
    if (t == null) {
      sheet.dismiss();
      return;
    }
    title.setText(t.title);
    artist.setText(t.artist);
    if (songId != t.id) {
      songId = t.id;
      a.imageLoader.thumb(art, t);
    }
  }

  void show() {
    sheet.setOnDismissListener(
        d -> {
          manager.unregisterAudioDeviceCallback(callback);
          a.getContentResolver().unregisterContentObserver(observer);
          main.removeCallbacksAndMessages(null);
        });
    sheet.show();
    track();
    sync();
    refresh();
    manager.registerAudioDeviceCallback(callback, main);
    a.getContentResolver().registerContentObserver(Settings.System.CONTENT_URI, true, observer);
  }

  void set(int v) {
    try {
      manager.setStreamVolume(AudioManager.STREAM_MUSIC, Math.min(v, volume.getMax()), 0);
    } catch (SecurityException e) {
      a.toast("Android controls this volume");
    }
    sync();
  }

  void sync() {
    int level = a.level();
    if (level > 0) last = level;
    if (!volume.isPressed()) volume.setProgress(level);
    percent.setText((100 * level / volume.getMax()) + "%");
    if (fill != null) fill.setLevel(10000 * level / volume.getMax());
  }

  void options() {
    quality.removeAllViews();
    for (String name : new String[] {"Auto", "High", "Low"}) {
      TextView v =
          a.button(
              name,
              14,
              () -> {
                a.prefs.edit().putString("quality", name).apply();
                options();
              });
      v.setTextColor(a.FG);
      v.setMinHeight(a.dp(44));
      if (quality.getChildCount() > 0) {
        View divider = new View(a);
        divider.setBackgroundColor(a.MUTED);
        quality.addView(divider, a.dp(1), a.dp(44));
      }
      boolean selected = name.equals(a.prefs.getString("quality", "Auto"));
      if (selected) {
        v.setBackgroundColor((a.PINK & 0xffffff) | 0x45000000);
        v.setCompoundDrawables(new Glyph(Glyph.CHECK, a.FG, a.dp(16)), null, null, null);
        v.setCompoundDrawablePadding(a.dp(4));
        v.setSelected(true);
      }
      v.setPadding(a.dp(6), 0, a.dp(6), 0);
      a.fill(quality, v);
    }
  }

  static String key(AudioDeviceInfo d) {
    return "device." + d.getType() + "." + d.getProductName();
  }

  static String name(Library a, AudioDeviceInfo d) {
    String value;
    switch (d.getType()) {
      case 2:
        value = "Phone speaker";
        break;
      case 3:
      case 4:
        value = "Wired headphones";
        break;
      case 9:
        value = "HDMI";
        break;
      default:
        value = String.valueOf(d.getProductName());
        if (value.isEmpty()) value = "External audio";
    }
    return a.prefs.getString(key(d), value);
  }

  static int icon(AudioDeviceInfo device) {
    switch (device.getType()) {
      case 2:
        return Glyph.SPEAKER;
      case 3:
      case 4:
      case 22:
        return Glyph.HEADSET;
      case 8:
      case 26:
        return Glyph.BUDS;
      default:
        return Glyph.AIR;
    }
  }

  static List<AudioDeviceInfo> outputs(AudioManager manager) {
    List<AudioDeviceInfo> list = new ArrayList<>();
    for (AudioDeviceInfo d : manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
      switch (d.getType()) {
        case 2:
          list.add(0, d);
          break;
        case 3:
        case 4:
        case 8:
        case 9:
        case 11:
        case 12:
        case 22:
        case 23:
        case 26:
        case 27:
        case 29:
        case 30:
          list.add(d);
          break;
      }
    }
    return list;
  }

  static AudioDeviceInfo current(Library a, AudioManager manager) {
    Playback p = a.audio;
    if (Build.VERSION.SDK_INT >= 28 && p != null && p.player != null) {
      try {
        AudioDeviceInfo actual = p.player.getRoutedDevice();
        if (actual != null) return actual;
      } catch (RuntimeException ignored) {
      }
    }
    List<AudioDeviceInfo> list = outputs(manager);
    if (p != null && p.preferred != null)
      for (AudioDeviceInfo d : list) if (d.getId() == p.preferred.getId()) return d;
    if (list.size() == 1) return list.get(0);
    for (AudioDeviceInfo d : list) {
      int type = d.getType();
      if (type == 8 && manager.isBluetoothA2dpOn()
          || (type == 3 || type == 4) && manager.isWiredHeadsetOn()) return d;
    }
    return null;
  }

  private void choose(AudioDeviceInfo device) {
    if (Build.VERSION.SDK_INT >= 28 && a.audio != null && a.audio.route(device)) {
      refresh();
      main.postDelayed(changed, 400);
      return;
    }
    if (device == null) {
      a.toast("Android selects the output automatically");
      return;
    }
    int type = device.getType();
    boolean wireless = type == 8 || type == 23 || type == 26 || type == 27 || type == 30;
    a.launch(
        new Intent(wireless ? Settings.ACTION_BLUETOOTH_SETTINGS : Settings.ACTION_SOUND_SETTINGS));
  }

  private void route(AudioDeviceInfo device, boolean selected) {
    int color = selected ? 0xff121115 : WHITE;
    int glyph = device == null ? Glyph.VOLUME : a.prefs.getInt(key(device) + ".icon", icon(device));
    TextView row = a.label(device == null ? "Automatic" : name(a, device), 17, color);
    row.setTypeface(Typeface.create("sans-serif-medium", 0));
    row.setSelected(selected);
    row.setCompoundDrawables(
        new Glyph(glyph, color, a.dp(21)),
        null,
        selected ? new Glyph(Glyph.CHECK, color, a.dp(20)) : null,
        null);
    row.setCompoundDrawablePadding(a.dp(9));
    row.setPadding(a.dp(15), 0, a.dp(15), 0);
    row.setMinHeight(a.dp(48));
    if (selected) {
      fill = new ClipDrawable(new ColorDrawable(WHITE), Gravity.LEFT, ClipDrawable.HORIZONTAL);
      row.setBackground(new LayerDrawable(new Drawable[] {a.shape(0xffaaa9ae, 28), fill}));
      row.setOutlineProvider(
          new ViewOutlineProvider() {
            public void getOutline(View v, Outline o) {
              o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), a.dp(28));
            }
          });
      row.setClipToOutline(true);
    } else row.setBackground(a.shape(0xff39383d, 28));
    row.setOnClickListener(v -> choose(device));
    if (device != null)
      row.setOnLongClickListener(
          v -> {
            edit(device);
            return true;
          });
    a.gap(routes, 8);
    routes.addView(row);
  }

  void refresh() {
    if (!sheet.isShowing()) return;
    routes.removeAllViews();
    List<AudioDeviceInfo> devices = outputs(manager);
    AudioDeviceInfo preferred = a.audio == null ? null : a.audio.preferred;
    boolean found = false;
    for (AudioDeviceInfo d : devices)
      if (preferred != null && d.getId() == preferred.getId()) found = true;
    if (preferred != null && !found) a.audio.route(null);
    route(null, !found);
    for (AudioDeviceInfo d : devices) route(d, found && d.getId() == preferred.getId());
    sync();
    changed.run();
  }

  void edit(AudioDeviceInfo d) {
    LinearLayout b = a.box(false);
    Dialog dialog = surface(b);
    TextView h = a.label("Edit device", 20, a.FG);
    h.setTypeface(Typeface.DEFAULT_BOLD);
    b.addView(h);
    EditText field = new EditText(a);
    field.setSingleLine(true);
    field.setTextColor(a.FG);
    field.setText(name(a, d));
    b.addView(field);
    EditText search = new EditText(a);
    search.setHint("Search");
    search.setHintTextColor(a.MUTED);
    search.setTextColor(a.FG);
    search.setSingleLine(true);
    b.addView(search);
    int[] icons = {
      Glyph.PHONE,
      Glyph.HEADSET,
      Glyph.AIR,
      Glyph.VOLUME,
      Glyph.PLAY,
      Glyph.SONG,
      Glyph.FAV,
      Glyph.MOON,
      Glyph.EQ
    };
    String[] names = {
      "Phone", "Headset", "Wireless", "Speaker", "Play", "Music", "Heart", "Moon", "Studio"
    };
    int[] picked = {a.prefs.getInt(key(d) + ".icon", icon(d))};
    LinearLayout grid = a.box(false);
    b.addView(grid);
    Runnable render =
        () -> {
          grid.removeAllViews();
          LinearLayout row = null;
          for (int i = 0; i < icons.length; i++) {
            if (!names[i]
                .toLowerCase(Locale.ROOT)
                .contains(search.getText().toString().toLowerCase(Locale.ROOT))) continue;
            int icon = icons[i];
            TextView v =
                a.playerScreen.option(
                    names[i],
                    icon,
                    () -> {
                      picked[0] = icon;
                      for (int k = 0; k < grid.getChildCount(); k++) {
                        LinearLayout group = (LinearLayout) grid.getChildAt(k);
                        for (int j = 0; j < group.getChildCount(); j++) {
                          View tile = group.getChildAt(j);
                          tile.setBackground(
                              (int) tile.getTag() == icon ? a.shape(a.SOFT, 18) : null);
                        }
                      }
                    });
            v.setTag(icon);
            if (picked[0] == icon) v.setBackground(a.shape(a.SOFT, 18));
            if (row == null || row.getChildCount() == 3) {
              row = a.box(true);
              grid.addView(row);
            }
            a.fill(row, v);
          }
        };
    search.addTextChangedListener(
        new android.text.TextWatcher() {
          public void afterTextChanged(android.text.Editable s) {
            render.run();
          }

          public void beforeTextChanged(CharSequence s, int i, int j, int k) {}

          public void onTextChanged(CharSequence s, int i, int j, int k) {}
        });
    render.run();
    b.addView(
        a.confirm(
            "Done",
            () -> {
              String value = field.getText().toString().trim();
              a.prefs
                  .edit()
                  .putString(key(d), value.isEmpty() ? null : value)
                  .putInt(key(d) + ".icon", picked[0])
                  .apply();
              dialog.dismiss();
              refresh();
            }));
    b.setFocusableInTouchMode(true);
    b.requestFocus();
    dialog
        .getWindow()
        .setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    dialog.show();
  }
}
