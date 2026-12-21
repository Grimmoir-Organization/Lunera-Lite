package org.grimmoir.luneralite.ui.components;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Draw missing cover initials directly into the thumbnail without a bitmap. */
public final class InitialArtwork extends Drawable {
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final String initial;

  public InitialArtwork(String title) {
    initial =
        title == null || title.isEmpty()
            ? "♪"
            : new String(Character.toChars(Character.toUpperCase(title.codePointAt(0))));
    paint.setTextAlign(Paint.Align.CENTER);
  }

  public void draw(Canvas canvas) {
    Rect r = getBounds();
    paint.setColor(0xff302e38);
    canvas.drawRect(r, paint);
    paint.setColor(0xffffe7ed);
    paint.setTextSize(r.height() * .46f);
    canvas.drawText(
        initial,
        r.exactCenterX(),
        r.exactCenterY() - (paint.ascent() + paint.descent()) / 2,
        paint);
  }

  public void setAlpha(int a) {
    paint.setAlpha(a);
  }

  public void setColorFilter(ColorFilter f) {
    paint.setColorFilter(f);
  }

  public int getOpacity() {
    return PixelFormat.TRANSLUCENT;
  }
}
