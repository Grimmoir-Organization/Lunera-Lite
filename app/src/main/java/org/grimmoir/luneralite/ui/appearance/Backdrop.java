package org.grimmoir.luneralite.ui.appearance;

import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.util.AtomicFile;
import android.view.*;
import java.io.*;

public final class Backdrop extends View {
  public static final class Crop {
    public Bitmap source;
    public boolean flip;
    public float zoom = 1, x = .5f, y = .5f;
    public int turns, dim = 40;

    public Crop(Bitmap bitmap, SharedPreferences p) {
      source = bitmap;
      if (p != null) {
        zoom = p.getFloat("zoom", 1);
        x = p.getFloat("x", .5f);
        y = p.getFloat("y", .5f);
        turns = p.getInt("turns", 0);
        dim = p.getInt("dim", 40);
        flip = p.getBoolean("mirror", false);
      }
    }

    public void save(SharedPreferences p) {
      p.edit()
          .putFloat("zoom", zoom)
          .putFloat("x", x)
          .putFloat("y", y)
          .putInt("turns", turns)
          .putInt("dim", dim)
          .putBoolean("mirror", flip)
          .apply();
    }
  }

  public Crop crop;
  public boolean editable, grid;
  public Runnable onZoom;
  float distance;
  final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
  float startX, startY, extraX, extraY;
  final boolean light;

  public Backdrop(Context c, Crop frame, boolean day) {
    super(c);
    crop = frame;
    light = day;
  }

  public static AtomicFile file(Context c) {
    return new AtomicFile(new File(c.getFilesDir(), "wallpaper.jpg"));
  }

  public static Bitmap decode(Context c, Uri uri) throws IOException {
    BitmapFactory.Options o = new BitmapFactory.Options();
    o.inJustDecodeBounds = true;
    try (InputStream in = c.getContentResolver().openInputStream(uri)) {
      BitmapFactory.decodeStream(in, null, o);
    }
    if (o.outWidth < 1 || o.outHeight < 1) throw new IOException();
    o.inSampleSize = 1;
    while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > 1920
        || ((long) o.outWidth * o.outHeight / o.inSampleSize / o.inSampleSize) > 950000)
      o.inSampleSize *= 2;
    o.inJustDecodeBounds = false;
    o.inPreferredConfig = Bitmap.Config.RGB_565;
    try (InputStream in = c.getContentResolver().openInputStream(uri)) {
      Bitmap bmp = BitmapFactory.decodeStream(in, null, o);
      if (bmp == null) throw new IOException();
      return bmp;
    }
  }

  public static void store(Context c, Bitmap bmp) throws IOException {
    AtomicFile f = file(c);
    FileOutputStream out = f.startWrite();
    try {
      if (!bmp.compress(Bitmap.CompressFormat.JPEG, 93, out)) throw new IOException();
      f.finishWrite(out);
    } catch (IOException | RuntimeException e) {
      f.failWrite(out);
      throw e;
    }
  }

  @Override
  protected void onDraw(Canvas c) {
    int w = getWidth(), h = getHeight();
    Bitmap b = crop.source;
    if (b == null) {
      c.drawColor(light ? 0xfff3f4f8 : 0xff101117);
      return;
    }
    int bw = b.getWidth(), bh = b.getHeight();
    boolean swap = crop.turns % 2 != 0;
    int dw = swap ? bh : bw, dh = swap ? bw : bh;
    float scale = Math.max((float) w / dw, (float) h / dh) * crop.zoom;
    extraX = Math.max(0, dw * scale - w);
    extraY = Math.max(0, dh * scale - h);
    int save = c.save();
    c.translate(dw * scale / 2 - extraX * crop.x, dh * scale / 2 - extraY * crop.y);
    if (crop.flip) c.scale(-1, 1);
    c.rotate(crop.turns * 90);
    c.scale(scale, scale);
    c.drawBitmap(b, -bw / 2f, -bh / 2f, paint);
    c.restoreToCount(save);
    c.drawColor((Math.round(crop.dim * 2.55f) << 24) | (light ? 0xffffff : 0));
    if (grid) {
      paint.setColor(0xafffffff);
      paint.setStrokeWidth(getResources().getDisplayMetrics().density * .65f);
      for (int i = 1; i <= 2; i++) {
        c.drawLine(w * i / 3f, 0, w * i / 3f, h, paint);
        c.drawLine(0, h * i / 3f, w, h * i / 3f, paint);
      }
      paint.setColor(Color.WHITE);
    }
  }

  public boolean onTouchEvent(MotionEvent e) {
    if (!editable) return super.onTouchEvent(e);
    int action = e.getActionMasked();
    grid = action != MotionEvent.ACTION_UP && action != MotionEvent.ACTION_CANCEL;
    if (e.getPointerCount() > 1) {
      float span = (float) Math.hypot(e.getX(0) - e.getX(1), e.getY(0) - e.getY(1));
      if (action == MotionEvent.ACTION_MOVE && distance > 1) {
        crop.zoom = Math.max(1, Math.min(3, crop.zoom * span / distance));
        if (onZoom != null) onZoom.run();
      }
      distance = span;
      if (action == MotionEvent.ACTION_POINTER_UP) {
        int i = e.getActionIndex() == 0 ? 1 : 0;
        startX = e.getX(i);
        startY = e.getY(i);
        distance = 0;
      }
    } else {
      if (action == MotionEvent.ACTION_MOVE) {
        if (extraX > 1) crop.x = bound(crop.x - (e.getX() - startX) / extraX);
        if (extraY > 1) crop.y = bound(crop.y - (e.getY() - startY) / extraY);
      }
      startX = e.getX();
      startY = e.getY();
    }
    invalidate();
    return true;
  }

  float bound(float v) {
    return Math.max(0, Math.min(1, v));
  }
}
