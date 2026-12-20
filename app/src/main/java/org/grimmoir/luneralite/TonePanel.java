package org.grimmoir.luneralite;

import android.graphics.*;
import android.media.audiofx.Equalizer;
import android.view.*;
import android.widget.*;
import java.util.Locale;
import org.grimmoir.luneralite.ui.components.Glyph;
import org.grimmoir.luneralite.ui.components.LuneraSlider;

// Reuse paints and path throughout drags. Gains are saved once per gesture.
final class TonePanel extends View {
  final Library a;
  final Equalizer eq;
  final Library.Page page;
  final int min, max;
  final int[] levels;
  final SeekBar[] sliders;
  final TextView[] values;
  final TextView[] chips = new TextView[4];
  final TextView power;
  final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  final Path curve = new Path();
  final Runnable save = this::persist;
  int active;
  boolean dirty;

  TonePanel(Library owner, Equalizer effect) {
    super(owner);
    a = owner;
    eq = effect;
    page = a.new Page("Equalizer");
    short[] range = eq.getBandLevelRange();
    min = range[0];
    max = range[1];
    int n = eq.getNumberOfBands();
    if (n < 1 || max <= min) throw new IllegalArgumentException();
    levels = new int[n];
    sliders = new SeekBar[n];
    values = new TextView[n];
    LinearLayout b = page.block(), top = a.box(true);
    top.setPadding(a.dp(6), a.dp(8), a.dp(10), 0);
    TextView title = a.label("Frequency response", 16, a.FG);
    title.setTypeface(Typeface.DEFAULT_BOLD);
    a.fill(top, title);
    power = a.button("Off", 14, () -> toggle());
    power.setMinWidth(a.dp(68));
    top.addView(power);
    b.addView(top);
    powerState(eq.getEnabled());
    b.addView(this, -1, a.dp(92));
    LinearLayout captions = a.box(true);
    for (String label : new String[] {"Bass", "Mids", "Treble"}) {
      TextView t = a.label(label, 12, a.MUTED);
      t.setGravity(Gravity.CENTER);
      a.fill(captions, t);
    }
    b.addView(captions);
    a.gap(b, 8);
    LinearLayout row = a.box(true);
    row.setPadding(0, a.dp(10), 0, 0);
    String[] names = {"Flat", "Bass", "Voice", "Bright"};
    for (int i = 0; i < 4; i++) {
      int j = i;
      chips[i] = a.button(names[i], 14, () -> preset(j));
      a.fill(row, chips[i]);
    }
    page.body.addView(row);
    LinearLayout bands = page.block();
    bands.setPadding(a.dp(6), a.dp(4), a.dp(6), a.dp(8));
    LinearLayout head = a.box(true);
    a.fill(head, a.label("Gain · dB", 14, a.MUTED));
    TextView reset = a.button("Reset to default", 14, this::reset);
    reset.setCompoundDrawablePadding(a.dp(6));
    reset.setCompoundDrawables(new Glyph(Glyph.UPDATE, a.PINK, a.dp(16)), null, null, null);
    head.addView(reset);
    bands.addView(head);
    for (short i = 0; i < n; i++) {
      int band = i, hz = eq.getCenterFreq(i) / 1000;
      String name = hz < 1000 ? hz + " Hz" : String.format(Locale.ROOT, "%.1f kHz", hz / 1000f);
      LinearLayout r = a.box(true);
      TextView freq = a.label(name, 12, a.FG);
      freq.setPadding(a.dp(5), 0, 0, 0);
      r.addView(freq, a.dp(63), a.dp(52));
      LuneraSlider slider = new LuneraSlider(a, a.PINK, false);
      sliders[i] = slider;
      slider.setContentDescription(name);
      slider.setMax(max - min);
      slider.neutral = -min;
      slider.setOnSeekBarChangeListener(
          new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar s) {}

            public void onProgressChanged(SeekBar s, int v, boolean user) {
              if (user && change(band, v + min)) {
                if (active != -1) highlight(-1);
                removeCallbacks(save);
                postDelayed(save, 320);
              }
            }

            public void onStopTrackingTouch(SeekBar s) {
              persist();
            }
          });
      a.fill(r, slider);
      values[i] = a.label("", 13, a.MUTED);
      values[i].setGravity(Gravity.CENTER);
      values[i].setPadding(0, 0, 0, 0);
      r.addView(values[i], a.dp(48), a.dp(52));
      bands.addView(r);
      drawValue(i, eq.getBandLevel(i));
    }
    highlight(a.prefs.getInt("tonePreset", -1));
    page.dialog.setOnDismissListener(d -> persist());
    page.show();
  }

  void powerState(boolean on) {
    power.setText(on ? "On" : "Off");
    power.setContentDescription(on ? "Disable equalizer" : "Enable equalizer");
    power.setBackground(a.shape(on ? a.PINK : a.SOFT, 24));
    power.setTextColor(on ? a.INK : a.FG);
  }

  void toggle() {
    try {
      setEnabledEffect(!eq.getEnabled());
    } catch (RuntimeException e) {
      unavailable();
    }
  }

  void setEnabledEffect(boolean enabled) {
    if (eq.setEnabled(enabled) != 0) throw new IllegalStateException();
    powerState(enabled);
    a.prefs.edit().putBoolean("eq", enabled).apply();
  }

  void reset() {
    try {
      for (int i = 0; i < levels.length; i++) if (!change(i, 0)) return;
      setEnabledEffect(false);
      highlight(0);
      persist();
      a.toast("Equalizer off · All bands at 0 dB");
    } catch (RuntimeException e) {
      unavailable();
    }
  }

  void persist() {
    removeCallbacks(save);
    if (!dirty) return;
    android.content.SharedPreferences.Editor e = a.prefs.edit().putInt("tonePreset", active);
    for (int i = 0; i < levels.length; i++) e.putInt("band" + i, levels[i]);
    e.apply();
    dirty = false;
  }

  void unavailable() {
    page.dialog.dismiss();
    a.toast("The audio session changed. Reopen Equalizer.");
  }

  void drawValue(int i, int level) {
    levels[i] = level;
    if (sliders[i].getProgress() != level - min) sliders[i].setProgress(level - min);
    values[i].setText(level == 0 ? "0.0" : String.format(Locale.ROOT, "%+.1f", level / 100f));
    values[i].setTextColor(level == 0 ? a.MUTED : a.PINK);
    invalidate();
  }

  boolean change(int i, int value) {
    try {
      value = Math.min(max, Math.max(min, value));
      eq.setBandLevel((short) i, (short) value);
      drawValue(i, value);
      dirty = true;
      return true;
    } catch (RuntimeException ex) {
      unavailable();
      return false;
    }
  }

  void highlight(int current) {
    active = current;
    for (int i = 0; i < 4; i++) {
      chips[i].setBackground(a.shape(i == current ? a.PINK : a.CARD, 20));
      chips[i].setSelected(i == current);
      chips[i].setTextColor(i == current ? a.INK : a.FG);
      ((LinearLayout.LayoutParams) chips[i].getLayoutParams()).setMargins(a.dp(2), 0, a.dp(2), 0);
    }
  }

  void preset(int index) {
    for (int i = 0; i < levels.length; i++) {
      float x = i / (float) Math.max(1, levels.length - 1);
      int value =
          index == 0
              ? 0
              : index == 1
                  ? Math.round(500 * (1 - x) * (1 - x))
                  : index == 2
                      ? Math.round(400 - 950 * Math.abs(x - .55f))
                      : Math.round(450 * x * x);
      if (!change(i, value)) return;
    }
    highlight(index);
    persist();
  }

  @Override
  protected void onDraw(Canvas canvas) {
    int pad = a.dp(15), w = getWidth() - pad * 2, h = getHeight() - pad * 2;
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(a.dp(1));
    paint.setColor(a.SOFT);
    for (int j = 0; j <= 4; j++)
      canvas.drawLine(pad, pad + j * h / 4f, pad + w, pad + j * h / 4f, paint);
    curve.reset();
    float lastX = 0, lastY = 0;
    for (int i = 0; i < levels.length; i++) {
      float x = pad + w * i / (float) Math.max(1, levels.length - 1),
          y = pad + h * (max - levels[i]) / (float) (max - min);
      if (i == 0) curve.moveTo(x, y);
      else curve.cubicTo((x + lastX) / 2, lastY, (x + lastX) / 2, y, x, y);
      lastX = x;
      lastY = y;
    }
    paint.setColor(a.PINK);
    paint.setStrokeWidth(a.dp(2));
    canvas.drawPath(curve, paint);
    curve.lineTo(lastX, pad + h);
    curve.lineTo(pad, pad + h);
    curve.close();
    paint.setStyle(Paint.Style.FILL);
    paint.setAlpha(35);
    canvas.drawPath(curve, paint);
    for (int i = 0; i < levels.length; i++) {
      float x = pad + w * i / (float) Math.max(1, levels.length - 1),
          y = pad + h * (max - levels[i]) / (float) (max - min);
      paint.setColor(a.PINK);
      canvas.drawCircle(x, y, a.dp(5), paint);
      paint.setColor(a.CARD);
      canvas.drawCircle(x, y, a.dp(2), paint);
    }
  }
}
