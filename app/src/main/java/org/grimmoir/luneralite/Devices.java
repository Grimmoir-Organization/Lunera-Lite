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
  final LinearLayout routes, quality;
  final LinearLayout line;
  final TextView percent;
  final SeekBar volume;
  final Dialog sheet;
  boolean expanded;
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

  final class Badge extends View {
    final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path edge = new Path();
    final Glyph symbol;

    Badge(int glyph) {
      super(a);
      ink.setColor((a.PINK & 0xffffff) | 0x38000000);
      symbol = new Glyph(glyph, a.FG, a.dp(24));
    }

    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
      edge.reset();
      for (int i = 0; i < 96; i++) {
        double t = i * Math.PI / 48, radius = w * (.463 + .035 * Math.cos(8 * t));
        float x = w / 2f + (float) (radius * Math.cos(t)),
            y = h / 2f + (float) (radius * Math.sin(t));
        if (i == 0) edge.moveTo(x, y);
        else edge.lineTo(x, y);
      }
      edge.close();
      int half = a.dp(12);
      symbol.setBounds(w / 2 - half, h / 2 - half, w / 2 + half, h / 2 + half);
    }

    protected void onDraw(Canvas canvas) {
      canvas.drawPath(edge, ink);
      symbol.draw(canvas);
    }
  }

  Devices(Library activity) {
    a = activity;
    manager = (AudioManager) a.getSystemService(Context.AUDIO_SERVICE);
    LinearLayout b = a.box(false);
    sheet = surface(b);
    heading(b, sheet::dismiss);
    sheet.setVolumeControlStream(AudioManager.STREAM_MUSIC);
    routes = a.box(false);
    b.addView(routes);
    line = a.box(true);
    line.setVisibility(View.GONE);
    line.addView(a.tool("Mute or restore", Glyph.QUIET, () -> set(a.level() > 0 ? 0 : last)));
    volume = a.slider(0, this::set);
    volume.setContentDescription("Media volume");
    volume.setMax(Math.max(1, manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)));
    a.fill(line, volume);
    line.addView(a.tool("Volume up", Glyph.VOLUME, () -> set(a.level() + 1)));
    b.addView(line);
    percent = a.label("", 13, a.FG);
    percent.setGravity(Gravity.CENTER);
    percent.setPadding(0, 0, a.dp(5), 0);
    percent.setMinHeight(a.dp(48));
    percent.setCompoundDrawables(new Glyph(Glyph.VOLUME, a.FG, a.dp(15)), null, null, null);
    percent.setCompoundDrawablePadding(a.dp(4));
    percent.setOnClickListener(
        v -> line.setVisibility(line.getVisibility() == View.GONE ? View.VISIBLE : View.GONE));
    a.gap(b, 22);
    TextView q = a.label("Audio quality", 16, a.FG);
    q.setPadding(0, 0, 0, 0);
    q.setTypeface(Typeface.DEFAULT_BOLD);
    b.addView(q);
    a.gap(b, 16);
    quality = a.box(true);
    GradientDrawable border = a.shape(a.CARD, 24);
    border.setStroke(a.dp(1), a.MUTED);
    quality.setBackground(border);
    quality.setClipToOutline(true);
    b.addView(quality);
    options();
    a.gap(b, 24);
    LinearLayout actions = a.box(true);
    actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
    actions.addView(a.confirm("Done", sheet::dismiss));
    b.addView(actions);
  }

  void show() {
    sheet.setOnDismissListener(
        d -> {
          manager.unregisterAudioDeviceCallback(callback);
          a.getContentResolver().unregisterContentObserver(observer);
          main.removeCallbacksAndMessages(null);
        });
    sheet.show();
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
    percent.setContentDescription("Volume level");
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

  String key(AudioDeviceInfo d) {
    return "device." + d.getType() + "." + d.getProductName();
  }

  String name(AudioDeviceInfo d) {
    String value;
    switch (d.getType()) {
      case 2:
        value = "This phone";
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

  void refresh() {
    if (!sheet.isShowing()) return;
    routes.removeAllViews();
    sync();
    ArrayList<AudioDeviceInfo> list = new ArrayList<>();
    AudioDeviceInfo active = null;
    Playback p = a.audio;
    if (Build.VERSION.SDK_INT >= 28 && p != null) {
      try {
        if (p.player != null) active = p.player.getRoutedDevice();
      } catch (IllegalStateException ignored) {
      }
      if (active == null) active = p.preferred;
    }
    for (AudioDeviceInfo device : manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
      int type = device.getType();
      if (type == 2) list.add(0, device);
      else if (type == 3 || type == 4 || type == 8 || type == 9 || type == 11 || type == 12
          || type == 22 || type == 23 || type == 26 || type == 27) list.add(device);
    }
    if (list.isEmpty()) {
      routes.addView(a.button("Retry", 15, this::refresh));
      return;
    }
    AudioDeviceInfo current = list.get(0);
    for (AudioDeviceInfo d : list) {
      if (active != null && active.getId() == d.getId()) {
        current = d;
        break;
      }
      if (active == null && d.getType() != 2) {
        current = d;
        if (d.getType() == 8 && manager.isBluetoothA2dpOn()) break;
      }
    }
    final AudioDeviceInfo selected = current;
    LinearLayout row = a.box(true), pill = a.box(true);
    pill.setBackground(a.shape((a.PINK & 0xffffff) | 0x32000000, 60));
    pill.setPadding(a.dp(10), a.dp(12), a.dp(8), a.dp(12));
    boolean tight = a.getResources().getConfiguration().screenWidthDp < 360 || list.size() > 1;
    int size = a.dp(tight ? 40 : 52);
    pill.addView(
        new Badge(
            a.prefs.getInt(
                key(selected) + ".icon", selected.getType() == 2 ? Glyph.PHONE : Glyph.AIR)),
        size,
        size);
    LinearLayout info = a.box(false);
    info.setPadding(a.dp(tight ? 6 : 12), 0, 0, 0);
    TextView title = a.label(name(selected), tight ? 14 : 16, a.FG);
    title.setPadding(0, 0, 0, 0);
    title.setTypeface(Typeface.DEFAULT_BOLD);
    info.addView(title);
    a.gap(info, 4);
    TextView status = a.label("Connected", 11, a.FG);
    status.setBackground(a.shape(a.SOFT, 16));
    status.setPadding(a.dp(8), a.dp(4), a.dp(8), a.dp(4));
    info.addView(status, -2, -2);
    a.fill(pill, info);
    pill.setOnLongClickListener(
        v -> {
          edit(selected);
          return true;
        });
    if (percent.getParent() != null) ((ViewGroup) percent.getParent()).removeView(percent);
    pill.setOnClickListener(v -> percent.performClick());
    pill.addView(percent);
    a.fill(row, pill);
    if (list.size() > 1) {
      TextView expand =
          a.circle(
              "Choose device",
              Glyph.DOWN,
              () -> {
                expanded = !expanded;
                refresh();
              });
      expand.setRotation(expanded ? 180 : 0);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(a.dp(44), a.dp(44));
      lp.leftMargin = a.dp(8);
      row.addView(expand, lp);
    }
    routes.addView(row);
    if (expanded)
      for (AudioDeviceInfo d : list) {
        TextView v =
            a.item(
                name(d),
                d == selected ? Glyph.CHECK : Glyph.AIR,
                () -> {
                  if (p != null && p.route(d)) {
                    expanded = false;
                    main.postDelayed(this::refresh, 400);
                  } else
                    a.launch(
                        new Intent(
                            d.getType() == 8
                                ? Settings.ACTION_BLUETOOTH_SETTINGS
                                : Settings.ACTION_SOUND_SETTINGS));
                });
        v.setOnLongClickListener(
            x -> {
              edit(d);
              return true;
            });
        routes.addView(v);
      }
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
    field.setText(name(d));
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
    int[] picked = {a.prefs.getInt(key(d) + ".icon", d.getType() == 2 ? Glyph.PHONE : Glyph.AIR)};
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
