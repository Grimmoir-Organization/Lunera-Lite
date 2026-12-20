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
import org.grimmoir.luneralite.data.Songs;
import org.grimmoir.luneralite.ui.components.Glyph;

final class MusicFolders {
  private final Library host;

  MusicFolders(Library host) {
    this.host = host;
  }

  void includeFolders() {
    Set<String> excluded =
        new HashSet<>(host.prefs.getStringSet("excluded", Collections.emptySet()));
    LinearLayout body = host.box(false);
    Dialog d = host.sheet("Folders in All Songs", body);
    for (String path : new TreeSet<>(host.totals.keySet())) {
      TextView row = host.item(host.shortPath(path), Glyph.FOLDER, () -> {});
      Runnable redraw =
          () ->
              row.setCompoundDrawables(
                  new Glyph(Glyph.FOLDER, host.MUTED, host.dp(22)),
                  null,
                  excluded.contains(path) ? null : new Glyph(Glyph.EQUAL, host.PINK, host.dp(18)),
                  null);
      redraw.run();
      row.setOnClickListener(
          v -> {
            if (!excluded.remove(path)) excluded.add(path);
            redraw.run();
          });
      body.addView(row);
    }
    body.addView(
        host.button(
            "Apply",
            17,
            () -> {
              host.prefs.edit().putStringSet("excluded", excluded).apply();
              d.dismiss();
              host.showTab(0);
            }));
    d.show();
  }

  void folders() {
    Page p = host.new Page("Music folders");
    host.note(p.body, "Choose the folders available in your library.");
    LinearLayout b = p.block();
    Set<String> hidden =
        new HashSet<>(host.prefs.getStringSet("hiddenFolders", Collections.emptySet()));
    Set<String> available = new TreeSet<>();
    for (Track t : host.allTracks) available.add(t.folder);
    Set<String> selected = host.prefs.getStringSet("chosen", Collections.emptySet());
    if (selected != null)
      for (String path : available) if (!selected.contains(path)) hidden.add(path);
    for (String path : available) {
      TextView row = host.item(host.shortPath(path), Glyph.FOLDER, () -> {});
      Runnable draw =
          () ->
              row.setCompoundDrawables(
                  new Glyph(Glyph.FOLDER, host.ORANGE, host.dp(22)),
                  null,
                  hidden.contains(path) ? null : new Glyph(Glyph.CHECK, host.PINK, host.dp(20)),
                  null);
      draw.run();
      row.setOnClickListener(
          v -> {
            if (!hidden.remove(path)) hidden.add(path);
            draw.run();
          });
      b.addView(row);
    }
    p.host.addView(
        host.button(
            "Apply",
            17,
            () -> {
              Set<String> keep = new HashSet<>(available);
              keep.removeAll(hidden);
              if (keep.isEmpty()) {
                host.toast("Choose a music folder");
                return;
              }
              host.prefs.edit().putStringSet("chosen", keep).remove("hiddenFolders").apply();
              applyLibrary();
              p.dialog.dismiss();
            }));
    p.show();
  }

  void applyLibrary() {
    Set<String> hidden = host.prefs.getStringSet("hiddenFolders", Collections.emptySet());
    Set<String> chosen = host.prefs.getStringSet("chosen", null);
    host.songs = new ArrayList<>();
    host.lookup.clear();
    host.totals.clear();
    for (Track t : host.allTracks) {
      if (hidden.contains(t.folder) || chosen == null || !chosen.contains(t.folder)) continue;
      host.songs.add(t);
      host.lookup.put(Songs.key(t), t);
      Integer n = host.totals.get(t.folder);
      host.totals.put(t.folder, n == null ? 1 : n + 1);
    }
    if (host.audio != null) host.audio.restore(host.songs);
    host.refresh();
  }
}
