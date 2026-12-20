package org.grimmoir.luneralite;

import static org.grimmoir.luneralite.data.Songs.Track;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import org.grimmoir.luneralite.Library.*;
import org.grimmoir.luneralite.ui.components.Glyph;

final class LibrarySearch {
  private final Library host;

  LibrarySearch(Library host) {
    this.host = host;
  }

  void find() {
    LinearLayout search = host.box(true);
    Dialog d = new Dialog(host, android.R.style.Theme_Material_NoActionBar);
    host.dialogs.add(d);
    search.setPadding(host.dp(12), host.dp(8), host.dp(6), host.dp(8));
    search.setBackground(host.shape(host.CARD, 32));
    EditText field = new EditText(host);
    field.setSingleLine(true);
    field.setHint(host.groupsOpen() ? "Find in this list" : "Song or artist");
    field.setTextColor(host.FG);
    field.setHintTextColor(host.MUTED);
    field.setBackground(null);
    field.setPadding(host.dp(8), 0, 0, 0);
    field.setCompoundDrawables(new Glyph(Glyph.FIND, host.MUTED, host.dp(18)), null, null, null);
    field.setCompoundDrawablePadding(host.dp(8));
    host.fill(search, field);
    TextView matches = host.label("", 13, host.MUTED);
    search.addView(matches);
    Pick seek =
        step -> {
          String query = field.getText().toString().trim().toLowerCase(Locale.ROOT);
          int target = -1, first = -1, count = 0, index = 0;
          if (!query.isEmpty())
            for (int i = 0; i < host.rows.getCount(); i++) {
              String value =
                  host.groupsOpen()
                      ? host.groups.get(i)
                      : host.visible.get(i).title + " " + host.visible.get(i).artist;
              if (!value.toLowerCase(Locale.ROOT).contains(query)) continue;
              if (first < 0) first = i;
              count++;
              if (target < 0 && (step == 0 || i > host.hit)) {
                target = i;
                index = count;
              }
            }
          if (target < 0 && first >= 0) {
            target = first;
            index = 1;
          }
          host.hit = target;
          matches.setText(query.isEmpty() ? "" : count == 0 ? "0" : index + " / " + count);
          host.rows.notifyDataSetChanged();
          if (host.hit >= 0) host.list.setSelectionFromTop(host.hit, host.dp(6));
        };
    search.addView(host.tool("Next match", Glyph.DOWN, () -> seek.accept(1)));
    search.addView(host.tool("Cancel", Glyph.CLOSE, d::dismiss));
    field.addTextChangedListener(
        new android.text.TextWatcher() {
          public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

          public void onTextChanged(CharSequence s, int a, int b, int c) {}

          public void afterTextChanged(android.text.Editable s) {
            seek.accept(0);
          }
        });
    field.setOnEditorActionListener(
        (v, i, e) -> {
          d.dismiss();
          return true;
        });
    d.setContentView(search);
    Window w = d.getWindow();
    w.setWindowAnimations(0);
    w.setBackgroundDrawable(new ColorDrawable(0));
    w.setStatusBarColor(Color.TRANSPARENT);
    w.setGravity(Gravity.TOP);
    w.setDimAmount(0);
    w.setLayout(host.getResources().getDisplayMetrics().widthPixels - host.dp(24), -2);
    w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
    d.setCanceledOnTouchOutside(true);
    host.floats.setVisibility(View.GONE);
    d.setOnDismissListener(
        x -> {
          host.hit = -1;
          host.floats.setVisibility(
              host.groupsOpen() || host.visible.isEmpty() ? View.GONE : View.VISIBLE);
          host.rows.notifyDataSetChanged();
        });
    field.requestFocus();
    d.show();
  }

  void focusSong() {
    Track t = host.audio == null ? null : host.audio.current();
    if (t == null) t = host.lookup.get(Long.toString(host.prefs.getLong("last", -1)));
    if (t == null) {
      host.toast("Choose a song first");
      return;
    }
    if (host.full != null && host.full.isShowing()) host.full.dismiss();
    int i = indexOf(t.id);
    if (i < 0) {
      if (host.prefs.getStringSet("excluded", Collections.emptySet()).contains(t.folder)) {
        host.folder = t.folder;
        host.showTab(1);
      } else host.showTab(0);
      i = indexOf(t.id);
    }
    if (i < 0) {
      host.toast("Track is unavailable. Rescan your music.");
      return;
    }
    final int target = i;
    host.list.post(
        () ->
            host.list.setSelectionFromTop(
                target, Math.max(0, (host.list.getHeight() - host.dp(60)) / 2)));
  }

  int indexOf(long id) {
    for (int i = 0; i < host.visible.size(); i++) if (host.visible.get(i).id == id) return i;
    return -1;
  }
}
