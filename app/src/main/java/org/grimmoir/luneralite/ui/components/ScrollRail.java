package org.grimmoir.luneralite.ui.components;

import android.graphics.*;
import android.view.*;
import android.widget.ListView;

/** Static position rail. Draw once and seek directly to the requested row. */
public final class ScrollRail extends View {
  private final ListView list;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final float dp;

  public ScrollRail(ListView target, int color) {
    super(target.getContext());
    list = target;
    dp = getResources().getDisplayMetrics().density;
    paint.setColor(color);
    paint.setStrokeWidth(dp);
    paint.setStrokeCap(Paint.Cap.ROUND);
    setContentDescription("Scroll through songs");
    setClickable(true);
  }

  protected void onDraw(Canvas c) {
    float x = getWidth() / 2f;
    c.drawLine(x, 6 * dp, x, 11 * dp, paint);
    c.drawLine(x - 2 * dp, 8 * dp, x, 6 * dp, paint);
    c.drawLine(x + 2 * dp, 8 * dp, x, 6 * dp, paint);
    for (float y = 26 * dp; y < getHeight(); y += 19 * dp) c.drawCircle(x, y, dp * .85f, paint);
  }

  public boolean onTouchEvent(MotionEvent event) {
    if (event.getActionMasked() == MotionEvent.ACTION_CANCEL) return true;
    int n = list.getCount();
    float fraction = (event.getY() - 14 * dp) / Math.max(1, getHeight() - 18 * dp);
    if (n > 0) list.setSelection(Math.max(0, Math.min(n - 1, Math.round((n - 1) * fraction))));
    return true;
  }

  public boolean performClick() {
    list.setSelection(0);
    return super.performClick();
  }
}
