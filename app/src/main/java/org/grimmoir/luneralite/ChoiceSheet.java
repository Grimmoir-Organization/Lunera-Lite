package org.grimmoir.luneralite;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;
import org.grimmoir.luneralite.ui.components.Glyph;

/** A single-tap sort picker and recycled destination lists for the library. */
final class ChoiceSheet {
  enum Kind {
    PLAYLIST("Playlists", Glyph.SONG, "list:", true),
    QUEUE("Add to a queue", Glyph.LIST, "queue:", true),
    SAVED("Saved queues", Glyph.LIST, "queue:", false),
    FOLDER("Move to a folder", Glyph.FOLDER, "", false);

    final String title, prefix;
    final int icon;
    final boolean create;

    Kind(String title, int icon, String prefix, boolean create) {
      this.title = title;
      this.icon = icon;
      this.prefix = prefix;
      this.create = create;
    }
  }

  private final Library a;
  private final Dialog dialog;
  private final LinearLayout card;
  private final int surface, tint;

  ChoiceSheet(Library host) {
    a = host;
    surface = a.light ? 0xfff1f2f7 : 0xff2b2e39;
    tint = (a.PINK & 0xffffff) | (a.light ? 0x19000000 : 0x26000000);
    dialog = new Dialog(a, android.R.style.Theme_Material_NoActionBar);
    a.dialogs.add(dialog);
    Window w = dialog.getWindow();
    w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    w.setWindowAnimations(0);
    w.setGravity(Gravity.BOTTOM);
    w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
    w.setDimAmount(.46f);
    card = a.box(false);
    card.setBackground(a.shape(a.CARD, 26));
    card.setPadding(dp(16), dp(12), dp(16), dp(16));
    dialog.setContentView(card);
    dialog.setCanceledOnTouchOutside(true);
    int width = a.getResources().getDisplayMetrics().widthPixels;
    w.setLayout(Math.min(dp(440), width - dp(24)), -2);
    w.getAttributes().y = dp(12);
  }

  private int dp(int n) { return a.dp(n); }

  private TextView text(String s, int size, int color) {
    TextView t = a.label(s, size, color);
    t.setPadding(0, 0, 0, 0);
    return t;
  }

  private ImageView icon(int kind, int color, int size) {
    ImageView v = new ImageView(a);
    v.setScaleType(ImageView.ScaleType.CENTER);
    v.setImageDrawable(new Glyph(kind, color, dp(size)));
    return v;
  }

  private void header(String title) {
    LinearLayout row = a.box(true);
    row.setPadding(dp(4), 0, 0, 0);
    a.fill(row, text(title, 21, a.FG));
    FrameLayout close = new FrameLayout(a);
    ImageView x = icon(Glyph.CLOSE, a.FG, 18);
    x.setBackground(a.shape(surface, 18));
    close.addView(x, new FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER));
    close.setContentDescription("Close");
    close.setOnClickListener(v -> dialog.dismiss());
    row.addView(close, dp(48), dp(48));
    card.addView(row);
    a.gap(card, 8);
  }

  private StateListDrawable background(boolean selected) {
    StateListDrawable states = new StateListDrawable();
    GradientDrawable normal = a.shape(selected ? tint : surface, 17);
    if (selected) normal.setStroke(dp(1), a.PINK);
    states.addState(new int[]{android.R.attr.state_pressed}, a.shape(a.SOFT, 17));
    states.addState(new int[]{android.R.attr.state_focused}, a.shape(tint, 17));
    states.addState(new int[0], normal);
    return states;
  }

  void sort(int active, Library.Pick pick) {
    header("Sort by");
    String[] labels = {"Title", "Artist", "Duration", "Recently added"};
    String[] descriptions = {"A to Z", "A to Z", "Shortest first", "Newest first"};
    int[] icons = {Glyph.SONG, Glyph.ARTIST, Glyph.CLOCK, Glyph.CALENDAR};
    LinearLayout grid = a.box(false);
    boolean narrow = a.getResources().getConfiguration().screenWidthDp < 340
        || a.getResources().getConfiguration().fontScale > 1.1f;
    LinearLayout row = null;
    for (int i = 0; i < labels.length; i++) {
      if (narrow || i % 2 == 0) {
        if (i != 0) a.gap(grid, 10);
        row = a.box(true);
        grid.addView(row);
      } else row.addView(new Space(a), dp(10), 1);
      boolean selected = i == active;
      int index = i;
      LinearLayout tile = a.box(narrow);
      tile.setPadding(dp(12), dp(11), dp(12), dp(11));
      tile.setBackground(background(selected));
      tile.setSelected(selected);
      tile.setContentDescription(labels[i] + ", " + descriptions[i]);
      tile.setOnClickListener(v -> {dialog.dismiss(); pick.accept(index);});
      LinearLayout top = a.box(true);
      top.addView(icon(icons[i], selected ? a.PINK : a.MUTED, 21), dp(22), dp(22));
      ImageView mark = icon(Glyph.CHECK, a.light ? Color.WHITE : a.INK, 14);
      mark.setBackground(a.shape(a.PINK, 12));
      mark.setVisibility(selected ? View.VISIBLE : View.INVISIBLE);
      LinearLayout copy = a.box(false);
      TextView label = text(labels[i], 15, a.FG);
      label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
      label.setSingleLine(false);
      copy.addView(label);
      a.gap(copy, 2);
      copy.addView(text(descriptions[i], 12, a.MUTED));
      if (narrow) {
        tile.addView(top, dp(36), -2);
        a.fill(tile, copy);
        tile.addView(mark, dp(20), dp(20));
      } else {
        a.fill(top, new Space(a));
        top.addView(mark, dp(20), dp(20));
        tile.addView(top);
        a.gap(tile, 10);
        tile.addView(copy);
      }
      a.fill(row, tile);
    }
    ScrollView scroll = new ScrollView(a);
    scroll.addView(grid);
    card.addView(scroll, new LinearLayout.LayoutParams(-1, -2, 1));
    dialog.show();
  }

  void destinations(Kind kind, String[] names, Library.Pick pick) {
    header(kind.title);
    int offset = kind.create ? 1 : 0;
    if (kind.create) {
      TextView create = a.button(names[0], 15, () -> {dialog.dismiss();pick.accept(0);});
      create.setGravity(Gravity.CENTER_VERTICAL);
      create.setPadding(dp(14), 0, dp(14), 0);
      create.setCompoundDrawablePadding(dp(12));
      create.setCompoundDrawables(new Glyph(Glyph.PLUS, a.PINK, dp(21)), null, null, null);
      create.setBackground(a.shape(tint, 16));
      card.addView(create);
    }
    if (names.length > offset) {
      if (kind.create) a.gap(card, 10);
      ListView rows = new ListView(a);
      rows.setBackground(a.shape(surface, 17));
      rows.setDivider(null);
      rows.setSelector(new ColorDrawable(a.SOFT));
      rows.setAdapter(new BaseAdapter() {
        public int getCount() {return names.length - offset;}
        public String getItem(int pos) {return names[pos + offset];}
        public long getItemId(int pos) {return pos + offset;}
        public View getView(int pos, View old, ViewGroup parent) {
          Destination row = old == null ? new Destination(kind) : (Destination)old;
          row.bind(kind, getItem(pos));
          return row;
        }
      });
      rows.setOnItemClickListener((p,v,i,id) -> {dialog.dismiss();pick.accept(i+offset);});
      card.addView(rows, new LinearLayout.LayoutParams(-1, -2, 1));
    }
    dialog.show();
  }

  private final class Destination extends LinearLayout {
    final TextView title, detail;
    Destination(Kind kind) {
      super(a);
      setGravity(Gravity.CENTER_VERTICAL);
      setOrientation(HORIZONTAL);
      setMinimumHeight(dp(64));
      setPadding(dp(12), dp(8), dp(12), dp(8));
      ImageView image = icon(kind.icon, a.PINK, 20);
      image.setBackground(a.shape(tint, 12));
      addView(image, dp(38), dp(38));
      LinearLayout lines = a.box(false);
      lines.setPadding(dp(12), 0, 0, 0);
      title = text("", 15, a.FG);
      title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
      detail = text("", 12, a.MUTED);
      detail.setEllipsize(TextUtils.TruncateAt.MIDDLE);
      lines.addView(title);
      a.gap(lines, 2);
      lines.addView(detail);
      a.fill(this, lines);
    }
    void bind(Kind kind, String name) {
      if (kind == Kind.FOLDER) {
        title.setText(a.shortPath(name));
        detail.setText(name);
      } else {
        title.setText(name);
        String ids = a.prefs.getString(kind.prefix + name, "");
        int count = ids.isEmpty() ? 0 : 1;
        for (int i = 0; i < ids.length(); i++) if (ids.charAt(i) == ',') count++;
        detail.setText(count == 1 ? "1 track" : count + " tracks");
      }
    }
  }
}
