package org.grimmoir.luneralite.ui.components;

import android.graphics.*;
import android.graphics.drawable.Drawable;

// All paths share a 24-unit grid and inherit the active tab colour.
public class Glyph extends Drawable {
  public static final int SONG = 0,
      FOLDER = 1,
      LIST = 2,
      FAV = 3,
      CLOCK = 4,
      FIND = 5,
      MORE = 6,
      PLAY = 7,
      PAUSE = 8,
      NEXT = 9,
      BACK = 10,
      PREV = 11,
      FOCUS = 12,
      SHUFFLE = 13,
      REPEAT = 14,
      ONE = 15,
      DOWN = 16,
      RIGHT = 17,
      GEAR = 18,
      SORT = 19,
      IMAGE = 20,
      STOP = 21,
      EQUAL = 22,
      CLOSE = 23,
      VOLUME = 24,
      QUIET = 25,
      AIR = 26,
      QUOTE = 27,
      INFO = 28,
      TRASH = 29,
      SHARE = 30,
      EDIT = 31,
      BELL = 32,
      MOON = 33,
      UPDATE = 34,
      CHECK = 35,
      EQ = 36,
      RADIO = 37,
      CHECKED = 38,
      EMPTY = 39,
      ROTATE = 40,
      FLIP = 41,
      PHONE = 42,
      HEADSET = 43,
      ARROW_UP = 44,
      ARROW_DOWN = 45,
      PLUS = 46,
      SPEAKER = 47,
      BUDS = 48;
  final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  final int kind, intrinsic;

  @Override
  public int getIntrinsicWidth() {
    return intrinsic;
  }

  @Override
  public int getIntrinsicHeight() {
    return intrinsic;
  }

  public Glyph(int type, int color, int size) {
    kind = type;
    intrinsic = size;
    setBounds(0, 0, size, size);
    p.setColor(color);
    p.setStrokeWidth(1.9f);
    p.setStrokeCap(Paint.Cap.ROUND);
    p.setStrokeJoin(Paint.Join.ROUND);
  }

  void line(Canvas c, float a, float b, float x, float y) {
    c.drawLine(a, b, x, y, p);
  }

  public void draw(Canvas c) {
    int save = c.save();
    c.translate(getBounds().left, getBounds().top);
    c.scale(getBounds().width() / 24f, getBounds().height() / 24f);
    Path path = new Path();
    p.setStyle(Paint.Style.STROKE);
    switch (kind) {
      case ARROW_UP:
      case ARROW_DOWN:
        if (kind == ARROW_UP) c.rotate(180, 12, 12);
        p.setStrokeWidth(1.55f);
        line(c, 12, 3, 12, 21);
        line(c, 4, 13, 12, 21);
        line(c, 20, 13, 12, 21);
        break;
      case PLUS:
        line(c, 4, 12, 20, 12);
        line(c, 12, 4, 12, 20);
        break;
      case SPEAKER:
        c.drawRoundRect(5, 2, 19, 22, 3, 3, p);
        c.drawCircle(12, 7, 1.25f, p);
        c.drawCircle(12, 15, 3.3f, p);
        break;
      case BUDS:
        c.drawCircle(6, 7, 4, p);
        c.drawCircle(18, 7, 4, p);
        line(c, 8, 11, 8, 21);
        line(c, 16, 11, 16, 21);
        break;
      case PHONE:
        c.drawRoundRect(5, 1.7f, 19, 22.3f, 3, 3, p);
        line(c, 10, 5, 14, 5);
        line(c, 10, 19, 14, 19);
        break;
      case HEADSET:
        c.drawArc(new RectF(3, 3, 21, 21), 180, 180, false, p);
        c.drawRoundRect(3, 12, 7, 20, 2, 2, p);
        c.drawRoundRect(17, 12, 21, 20, 2, 2, p);
        break;
      case ROTATE:
        c.drawArc(new RectF(4, 4, 20, 20), -90, 275, false, p);
        line(c, 12, 4, 16, 1);
        line(c, 12, 4, 16, 7);
        break;
      case FLIP:
        line(c, 12, 2, 12, 22);
        for (int x : new int[] {3, 21}) {
          int edge = x == 3 ? 9 : 15;
          line(c, edge, 5, edge, 19);
          line(c, x, 19, edge, 19);
          line(c, x, 19, edge, 5);
        }
        break;
      case RADIO:
        c.drawCircle(12, 12, 9, p);
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(12, 12, 5, p);
        break;
      case EMPTY:
      case CHECKED:
        c.drawRoundRect(3, 3, 21, 21, 3, 3, p);
        if (kind == CHECKED) {
          line(c, 7, 12, 11, 16);
          line(c, 11, 16, 18, 8);
        }
        break;
      case VOLUME:
      case QUIET:
        path.moveTo(2, 9);
        path.lineTo(6, 9);
        path.lineTo(12, 4);
        path.lineTo(12, 20);
        path.lineTo(6, 15);
        path.lineTo(2, 15);
        path.close();
        p.setStyle(Paint.Style.FILL);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE);
        if (kind == VOLUME) {
          c.drawArc(6, 6, 18, 18, -45, 90, false, p);
          c.drawArc(2, 2, 22, 22, -45, 90, false, p);
        }
        break;
      case AIR:
        c.drawArc(3, 3, 21, 21, 124, 292, false, p);
        c.drawArc(7, 7, 17, 17, 134, 272, false, p);
        path.moveTo(12, 14);
        path.lineTo(7, 23);
        path.lineTo(17, 23);
        path.close();
        p.setStyle(Paint.Style.FILL);
        c.drawPath(path, p);
        break;
      case QUOTE:
        c.drawRoundRect(2, 3, 22, 18, 5, 5, p);
        line(c, 6, 18, 6, 22);
        line(c, 6, 22, 11, 18);
        for (int x : new int[] {8, 15}) {
          c.drawCircle(x, 9, 1.5f, p);
          line(c, x + 1, 10, x - 1, 13);
        }
        break;
      case INFO:
        c.drawCircle(12, 12, 9, p);
        line(c, 12, 11, 12, 16);
        c.drawPoint(12, 7, p);
        break;
      case TRASH:
        line(c, 3, 6, 21, 6);
        line(c, 9, 3, 15, 3);
        line(c, 6, 7, 7, 21);
        line(c, 18, 7, 17, 21);
        line(c, 7, 21, 17, 21);
        line(c, 10, 10, 10, 17);
        line(c, 14, 10, 14, 17);
        break;
      case SHARE:
        path.moveTo(6, 10);
        path.lineTo(4, 10);
        path.lineTo(4, 21);
        path.lineTo(20, 21);
        path.lineTo(20, 10);
        path.lineTo(18, 10);
        c.drawPath(path, p);
        line(c, 12, 14, 12, 2);
        line(c, 12, 2, 8, 6);
        line(c, 12, 2, 16, 6);
        break;
      case EDIT:
        line(c, 4, 16, 17, 3);
        line(c, 17, 3, 21, 7);
        line(c, 21, 7, 8, 20);
        line(c, 4, 16, 3, 21);
        line(c, 3, 21, 8, 20);
        line(c, 15, 5, 19, 9);
        break;
      case BELL:
        path.moveTo(4, 17);
        path.lineTo(20, 17);
        path.quadTo(18, 14, 18, 10);
        path.cubicTo(18, 1, 6, 1, 6, 10);
        path.quadTo(6, 14, 4, 17);
        c.drawPath(path, p);
        line(c, 11, 21, 13, 21);
        break;
      case MOON:
        path.moveTo(10, 3);
        path.cubicTo(-4, 8, 6, 28, 20, 17);
        path.cubicTo(11, 19, 6, 10, 10, 3);
        c.drawPath(path, p);
        line(c, 15, 5, 20, 5);
        line(c, 20, 5, 15, 10);
        line(c, 15, 10, 20, 10);
        break;
      case UPDATE:
        c.drawArc(3, 3, 21, 21, -55, 295, false, p);
        line(c, 7, 4, 7, 9);
        line(c, 7, 9, 2, 9);
        line(c, 12, 8, 12, 16);
        line(c, 9, 13, 12, 16);
        line(c, 12, 16, 15, 13);
        break;
      case CHECK:
        line(c, 4, 12, 10, 18);
        line(c, 10, 18, 21, 6);
        break;
      case EQ:
        for (int i = 0; i < 3; i++) {
          int x = 5 + i * 7, y = i == 1 ? 8 : 15;
          line(c, x, 3, x, y - 3);
          line(c, x, y + 3, x, 21);
          c.drawCircle(x, y, 2.5f, p);
        }
        break;
      case FOCUS:
        c.drawCircle(12, 12, 8, p);
        c.drawCircle(12, 12, 2, p);
        for (int i = 0; i < 4; i++) {
          line(c, 12, 1, 12, 6);
          c.rotate(90, 12, 12);
        }
        break;
      case SHUFFLE:
        path.moveTo(2, 6);
        path.cubicTo(10, 6, 11, 18, 18, 18);
        path.lineTo(22, 18);
        path.moveTo(2, 18);
        path.cubicTo(10, 18, 11, 6, 18, 6);
        path.lineTo(22, 6);
        c.drawPath(path, p);
        for (int y : new int[] {6, 18}) {
          line(c, 19, y - 3, 22, y);
          line(c, 19, y + 3, 22, y);
        }
        break;
      case REPEAT:
      case ONE:
        path.moveTo(3, 11);
        path.quadTo(3, 6, 8, 6);
        path.lineTo(20, 6);
        path.lineTo(17, 3);
        path.moveTo(20, 6);
        path.lineTo(17, 9);
        c.drawPath(path, p);
        c.rotate(180, 12, 12);
        c.drawPath(path, p);
        c.rotate(180, 12, 12);
        if (kind == ONE) line(c, 12, 10, 12, 14);
        break;
      case DOWN:
        line(c, 5, 9, 12, 16);
        line(c, 12, 16, 19, 9);
        break;
      case RIGHT:
        line(c, 9, 5, 16, 12);
        line(c, 16, 12, 9, 19);
        break;
      case GEAR:
        c.drawCircle(12, 12, 7.6f, p);
        c.drawCircle(12, 12, 3, p);
        p.setStrokeWidth(3);
        for (int i = 0; i < 8; i++) {
          line(c, 12, 3, 12, 2);
          c.rotate(45, 12, 12);
        }
        break;
      case SORT:
        for (int i = 0; i < 3; i++) {
          int x = i == 1 ? 8 : 16, y = 5 + 7 * i;
          line(c, 2, y, x - 3, y);
          line(c, x + 3, y, 22, y);
          c.drawCircle(x, y, 2.5f, p);
        }
        break;
      case IMAGE:
        c.drawRoundRect(2, 3, 22, 21, 4, 4, p);
        c.drawCircle(8, 9, 2, p);
        line(c, 4, 19, 14, 10);
        line(c, 14, 10, 21, 17);
        break;
      case STOP:
        p.setStyle(Paint.Style.FILL);
        c.drawRoundRect(5, 5, 19, 19, 3, 3, p);
        break;
      case EQUAL:
        p.setStrokeWidth(3);
        line(c, 5, 9, 5, 18);
        line(c, 12, 4, 12, 18);
        line(c, 19, 7, 19, 18);
        break;
      case CLOSE:
        line(c, 6, 6, 18, 18);
        line(c, 18, 6, 6, 18);
        break;
      case SONG:
        line(c, 8, 17, 8, 6);
        line(c, 8, 6, 20, 3);
        line(c, 20, 3, 20, 14);
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(5.5f, 17.5f, 3.4f, p);
        c.drawCircle(17.5f, 14.5f, 3.4f, p);
        break;
      case FOLDER:
        path.moveTo(2, 6);
        path.lineTo(2, 18);
        path.quadTo(2, 20, 4, 20);
        path.lineTo(20, 20);
        path.quadTo(22, 20, 22, 18);
        path.lineTo(22, 9);
        path.quadTo(22, 7, 20, 7);
        path.lineTo(12, 7);
        path.lineTo(9, 4);
        path.lineTo(4, 4);
        path.quadTo(2, 4, 2, 6);
        c.drawPath(path, p);
        break;
      case LIST:
        for (int i = 5; i < 20; i += 7) {
          line(c, 3, i, 4, i);
          line(c, 9, i, 21, i);
        }
        break;
      case FAV:
        path.moveTo(12, 21);
        path.cubicTo(-10, 6, 9, -1, 12, 8);
        path.cubicTo(15, -1, 34, 6, 12, 21);
        c.drawPath(path, p);
        break;
      case CLOCK:
        c.drawCircle(12, 12, 9, p);
        line(c, 12, 7, 12, 12);
        line(c, 12, 12, 16, 14);
        break;
      case FIND:
        c.drawCircle(10, 10, 7, p);
        line(c, 15, 15, 21, 21);
        break;
      case MORE:
        p.setStyle(Paint.Style.FILL);
        for (int i = 5; i < 20; i += 7) c.drawCircle(i, 12, 1.8f, p);
        break;
      case BACK:
        line(c, 4, 12, 20, 12);
        line(c, 4, 12, 11, 5);
        line(c, 4, 12, 11, 19);
        break;
      case PAUSE:
        p.setStyle(Paint.Style.FILL);
        c.drawRoundRect(5, 3, 10, 21, 1.5f, 1.5f, p);
        c.drawRoundRect(14, 3, 19, 21, 1.5f, 1.5f, p);
        break;
      case PREV:
        c.scale(-1, 1, 12, 12);
      default:
        if (kind != PLAY) {
          p.setStyle(Paint.Style.FILL);
          c.drawRoundRect(19, 5, 21, 19, 1, 1, p);
          for (int i = 0; i < 2; i++) {
            float x = 2 + i * 8;
            path.moveTo(x, 5.8f);
            path.quadTo(x, 4, x + 1.5f, 5.2f);
            path.lineTo(x + 9, 11.2f);
            path.quadTo(x + 10, 12, x + 9, 12.8f);
            path.lineTo(x + 1.5f, 18.8f);
            path.quadTo(x, 20, x, 18.2f);
            path.close();
          }
          c.drawPath(path, p);
          break;
        }
        p.setPathEffect(new CornerPathEffect(1.7f));
        path.moveTo(5, 2);
        path.lineTo(21, 12);
        path.lineTo(5, 22);
        path.close();
        p.setStyle(Paint.Style.FILL);
        c.drawPath(path, p);
    }
    c.restoreToCount(save);
  }

  public void setAlpha(int alpha) {
    p.setAlpha(alpha);
  }

  public void setColorFilter(ColorFilter f) {
    p.setColorFilter(f);
  }

  public int getOpacity() {
    return PixelFormat.TRANSLUCENT;
  }
}
