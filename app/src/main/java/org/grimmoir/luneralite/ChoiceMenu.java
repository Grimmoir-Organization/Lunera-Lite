package org.grimmoir.luneralite;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import org.grimmoir.luneralite.ui.components.Glyph;

/** One static floating surface, positioned inside the visible display on API 23. */
final class ChoiceMenu {
  enum Kind {
    PLAYLIST("Playlists", "list:", true),
    QUEUE("Add to a queue", "queue:", true),
    SAVED("Saved queues", "queue:", false),
    FOLDER("Move to a folder", "", false);
    final String title, prefix;
    final boolean create;

    Kind(String title, String prefix, boolean create) {
      this.title = title;
      this.prefix = prefix;
      this.create = create;
    }
  }

  private final Library a;
  private final Dialog dialog;
  private final LinearLayout body;
  private final Rect bounds = new Rect();
  private final int width;

  ChoiceMenu(Library host, String name, int size) {
    a = host;
    a.getWindow().getDecorView().getWindowVisibleDisplayFrame(bounds);
    width = Math.min(a.dp(size), bounds.width() - a.dp(24));
    dialog = new Dialog(a, android.R.style.Theme_Material_NoActionBar);
    a.dialogs.add(dialog);
    dialog.setTitle(name);
    dialog.setCanceledOnTouchOutside(true);
    Window w = dialog.getWindow();
    w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
    w.setWindowAnimations(0);
    w.setGravity(Gravity.TOP | Gravity.LEFT);
    body = a.box(false);
    android.graphics.drawable.GradientDrawable panel =
        a.shape(a.light ? 0xffffffff : 0xff252429, 26);
    panel.setStroke(1, a.light ? 0x21151018 : 0x29ffffff);
    body.setBackground(panel);
    body.setClipToOutline(true);
    body.setPadding(a.dp(10), a.dp(8), a.dp(10), a.dp(8));
    FrameLayout frame = new FrameLayout(a);
    int margin = a.dp(10);
    frame.setPadding(margin, margin, margin, margin);
    frame.setClipToPadding(false);
    frame.setClipChildren(false);
    body.setElevation(a.dp(4));
    frame.addView(body, -1, -2);
    dialog.setContentView(frame);
  }

  private void show(int right, int top) {
    int margin = a.dp(10);
    int maxH = bounds.height() - margin * 2;
    body.measure(
        View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(maxH, View.MeasureSpec.AT_MOST));
    int height = body.getMeasuredHeight();
    Window w = dialog.getWindow();
    WindowManager.LayoutParams lp = w.getAttributes();
    lp.x =
        Math.max(
            0, Math.min(bounds.width() - width - margin * 2, right - bounds.left - width - margin));
    lp.y = Math.max(0, Math.min(bounds.height() - height - margin * 2, top - bounds.top - margin));
    lp.width = width + margin * 2;
    lp.height = height + margin * 2;
    w.setAttributes(lp);
    dialog.show();
  }

  private void divider(LinearLayout parent) {
    View rule = new View(a);
    rule.setBackgroundColor(a.light ? 0x30000000 : 0x38ffffff);
    parent.addView(rule, -1, 1);
  }

  private void style(TextView row, boolean active, int icon) {
    int color = active ? a.PINK : a.FG;
    row.setTextColor(color);
    row.setSelected(active);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(a.dp(9), a.dp(5), a.dp(9), a.dp(5));
    row.setMinHeight(a.dp(44));
    row.setCompoundDrawablePadding(a.dp(8));
    row.setCompoundDrawables(null, null, icon < 0 ? null : new Glyph(icon, color, a.dp(19)), null);
  }

  void sort() {
    LinearLayout list = a.box(false);
    String[] labels = {"Name", "Artist", "Date added", "Play time"};
    int[] keys = {0, 1, 3, 2}; // Keep existing preference IDs, including Build 18's Duration.
    int active = a.sortIndex();
    for (int i = 0; i < labels.length; i++) {
      int key = keys[i];
      TextView row =
          a.button(
              labels[i],
              16,
              () -> {
                dialog.dismiss();
                a.applySort(key, a.descending());
              });
      style(row, key == active, key == active ? Glyph.CHECK : -1);
      list.addView(row);
    }
    a.gap(list, 3);
    divider(list);
    a.gap(list, 3);
    TextView direction = a.button("Descending", 16, () -> {});
    Runnable update =
        () -> style(direction, a.descending(), a.descending() ? Glyph.ARROW_DOWN : Glyph.ARROW_UP);
    update.run();
    direction.setOnClickListener(
        v -> {
          a.applySort(a.sortIndex(), !a.descending());
          update.run();
        });
    list.addView(direction);
    scroll(list);
    int[] xy = new int[2];
    a.sort.getLocationOnScreen(xy);
    show(xy[0] + a.sort.getWidth() / 2, xy[1] + a.dp(3));
  }

  private void scroll(LinearLayout content) {
    ScrollView sc = new ScrollView(a);
    sc.setOverScrollMode(View.OVER_SCROLL_NEVER);
    sc.addView(content);
    body.addView(sc, -1, -2);
  }

  Dialog actions(LinearLayout content) {
    scroll(content);
    return dialog;
  }

  void openNearTop() {
    show(bounds.right - a.dp(28), bounds.top + a.dp(90));
  }

  void openAt(View anchor) {
    int[] xy = new int[2];
    anchor.getLocationOnScreen(xy);
    show(xy[0] + anchor.getWidth() - a.dp(12), xy[1]);
  }

  void destinations(Kind kind, String[] names, Library.Pick pick) {
    int offset = kind.create ? 1 : 0;
    if (kind.create) {
      TextView create =
          a.button(
              names[0],
              16,
              () -> {
                dialog.dismiss();
                pick.accept(0);
              });
      style(create, true, Glyph.PLUS);
      create.setSelected(false);
      body.addView(create);
      if (names.length > 1) divider(body);
    }
    if (names.length > offset) {
      ListView rows = new ListView(a);
      rows.setDivider(null);
      rows.setOverScrollMode(View.OVER_SCROLL_NEVER);
      rows.setSelector(new ColorDrawable(a.SOFT));
      rows.setAdapter(
          new BaseAdapter() {
            public int getCount() {
              return names.length - offset;
            }

            public String getItem(int i) {
              return names[i + offset];
            }

            public long getItemId(int i) {
              return i + offset;
            }

            public View getView(int i, View old, ViewGroup parent) {
              LinearLayout line = (LinearLayout) old;
              if (line == null) {
                line = a.box(false);
                line.setMinimumHeight(a.dp(54));
                TextView title = a.label("", 16, a.FG), detail = a.label("", 12, a.MUTED);
                detail.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                line.addView(title);
                line.addView(detail);
              }
              String name = getItem(i);
              TextView title = (TextView) line.getChildAt(0),
                  detail = (TextView) line.getChildAt(1);
              if (kind == Kind.FOLDER) {
                title.setText(a.shortPath(name));
                detail.setText(name);
              } else {
                title.setText(name);
                String ids = a.prefs.getString(kind.prefix + name, "");
                int count = ids.isEmpty() ? 0 : 1;
                for (int j = 0; j < ids.length(); j++) if (ids.charAt(j) == ',') count++;
                detail.setText(count == 1 ? "1 track" : count + " tracks");
              }
              return line;
            }
          });
      rows.setOnItemClickListener(
          (p, v, i, id) -> {
            dialog.dismiss();
            pick.accept(i + offset);
          });
      body.addView(rows, -1, -2);
    }
    int top = kind == Kind.SAVED ? bounds.top + a.dp(62) : a.trackActions.lastY;
    show(bounds.right - a.dp(28), top);
  }
}
