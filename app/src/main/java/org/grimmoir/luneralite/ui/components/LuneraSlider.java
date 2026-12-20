package org.grimmoir.luneralite.ui.components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.widget.SeekBar;

// The whole row accepts taps. An early horizontal movement claims the drag
// while vertical swipes remain available to scrolling pages.
public final class LuneraSlider extends SeekBar {
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final float dp;
  private final int tint;
  private final boolean media;
  private OnSeekBarChangeListener callbacks;
  private float downX, downY;
  private boolean drag;
  public int neutral = -1;

  public LuneraSlider(Context context, int tint, boolean media) {
    super(context);
    this.tint = tint;
    this.media = media;
    dp = getResources().getDisplayMetrics().density;
    setThumb(null);
    setBackground(null);
    setPadding(0, 0, 0, 0);
    setMinimumHeight(Math.round(52 * dp));
  }

  @Override
  protected synchronized void onMeasure(int w, int h) {
    super.onMeasure(w, h);
    setMeasuredDimension(getMeasuredWidth(), resolveSize(Math.round(52 * dp), h));
  }

  @Override
  public void setOnSeekBarChangeListener(OnSeekBarChangeListener listener) {
    callbacks = listener;
    super.setOnSeekBarChangeListener(listener);
  }

  private void point(float x) {
    float value = (x - 12 * dp) / Math.max(1, getWidth() - 24 * dp);
    int next = Math.max(0, Math.min(getMax(), Math.round(value * getMax())));
    if (neutral >= 0 && Math.abs(next - neutral) < 25) next = neutral;
    if (next != getProgress()) {
      setProgress(next);
      if (callbacks != null) callbacks.onProgressChanged(this, next, true);
      invalidate();
    }
  }

  @Override
  public boolean onTouchEvent(MotionEvent e) {
    if (!isEnabled()) return false;
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        drag = false;
        downX = e.getX();
        downY = e.getY();
        setPressed(true);
        getParent().requestDisallowInterceptTouchEvent(true);
        if (callbacks != null) callbacks.onStartTrackingTouch(this);
        break;
      case MotionEvent.ACTION_MOVE:
        float dx = Math.abs(e.getX() - downX), dy = Math.abs(e.getY() - downY);
        if (!drag && dy > 5 * dp && dy > dx) {
          setPressed(false);
          getParent().requestDisallowInterceptTouchEvent(false);
          return true;
        }
        if (isPressed() && (drag || dx > 2 * dp)) {
          drag = true;
          point(e.getX());
        }
        break;
      case MotionEvent.ACTION_UP:
        if (isPressed()) {
          point(e.getX());
          setPressed(false);
          if (callbacks != null) callbacks.onStopTrackingTouch(this);
          if (!drag) performClick();
        }
        getParent().requestDisallowInterceptTouchEvent(false);
        break;
      case MotionEvent.ACTION_CANCEL:
        setPressed(false);
        getParent().requestDisallowInterceptTouchEvent(false);
        break;
    }
    return true;
  }

  @Override
  protected synchronized void onDraw(Canvas c) {
    float l = 12 * dp,
        r = Math.max(l, getWidth() - l),
        y = getHeight() * .5f,
        h = (media ? 5 : 4) * dp;
    float step = (r - l) / Math.max(1, getMax()),
        x = l + getProgress() * step,
        origin = neutral < 0 ? l : l + neutral * step;
    paint.setColor(tint);
    paint.setAlpha(54);
    c.drawRoundRect(l, y - h, r, y + h, h, h, paint);
    paint.setColor(tint);
    if (neutral >= 0) c.drawRect(origin - dp, y - 8 * dp, origin + dp, y + 8 * dp, paint);
    c.drawRoundRect(Math.min(origin, x), y - h, Math.max(origin, x), y + h, h, h, paint);
    if (isPressed() || isFocused()) {
      paint.setAlpha(50);
      c.drawCircle(x, y, 18 * dp, paint);
      paint.setColor(tint);
    }
    c.drawCircle(x, y, (isPressed() ? 12 : 10) * dp, paint);
  }

  @Override
  protected void drawableStateChanged() {
    super.drawableStateChanged();
    invalidate();
  }
}
