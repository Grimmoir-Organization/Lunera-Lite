package org.grimmoir.luneralite;

import static org.grimmoir.luneralite.data.Songs.Track;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.*;
import java.util.concurrent.*;
import org.grimmoir.luneralite.Library.*;
import org.grimmoir.luneralite.data.Songs;
import org.grimmoir.luneralite.ui.components.Glyph;

final class TrackActions {
  private final Library host;

  TrackActions(Library host) {
    this.host = host;
  }

  void details(Track t) {
    if (t == null) return;
    LinearLayout b = host.box(false);
    Dialog d = host.sheet("Song info", b);
    for (String[] pair :
        new String[][] {
          {"Title", t.title},
          {"Artist", t.artist},
          {"Album", t.albumName},
          {"Duration", host.time(t.duration)},
          {"Format", t.mime},
          {"File", t.fileName},
          {"Folder", t.folder}
        }) {
      b.addView(host.label(pair[0], 13, host.MUTED));
      TextView field = host.label(pair[1], 16, host.FG);
      field.setSingleLine(false);
      b.addView(field);
      host.gap(b, 7);
    }
    d.show();
  }

  void action(LinearLayout b, Dialog d, String name, int glyph, Runnable click) {
    TextView v =
        host.button(
            name,
            14,
            () -> {
              d.dismiss();
              click.run();
            });
    v.setGravity(Gravity.CENTER_VERTICAL);
    v.setMinHeight(host.dp(48));
    boolean danger = name.startsWith("Delete");
    int tint = danger ? 0xffeb4052 : host.FG;
    v.setSingleLine(false);
    v.setTextColor(tint);
    v.setCompoundDrawables(new Glyph(glyph, tint, host.dp(20)), null, null, null);
    v.setCompoundDrawablePadding(host.dp(10));
    if (b.getChildCount() > 0) {
      View divider = new View(host);
      divider.setBackgroundColor(host.SOFT);
      LinearLayout.LayoutParams rule = new LinearLayout.LayoutParams(-1, 1);
      rule.leftMargin = host.dp(38);
      b.addView(divider, rule);
    }
    b.addView(v);
  }

  void playerMenu(View anchor, Track track) {
    if (track == null) return;
    Dialog d = new Dialog(host, android.R.style.Theme_Material_NoActionBar);
    host.dialogs.add(d);
    LinearLayout b = host.box(false);
    b.setBackground(host.shape(host.CARD, 20));
    b.setPadding(host.dp(7), host.dp(6), host.dp(7), host.dp(6));
    ScrollView scroll = new ScrollView(host);
    scroll.addView(b);
    d.setContentView(scroll);
    Window w = d.getWindow();
    w.setBackgroundDrawable(new ColorDrawable(0));
    w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
    w.setDimAmount(.24f);
    w.setWindowAnimations(0);
    w.setGravity(Gravity.TOP | Gravity.END);
    WindowManager.LayoutParams lp = w.getAttributes();
    lp.x = host.dp(15);
    int[] pos = new int[2];
    anchor.getLocationOnScreen(pos);
    lp.y = Math.max(host.dp(52), pos[1] - host.dp(255));
    w.setAttributes(lp);
    w.setLayout(
        Math.min(host.dp(232), host.getResources().getDisplayMetrics().widthPixels - host.dp(32)),
        -2);
    d.setCanceledOnTouchOutside(true);
    action(b, d, "Play speed & pitch", Glyph.SORT, host.playerScreen::tempo);
    action(b, d, "Playback controls", Glyph.SORT, host.settingsScreen::controls);
    action(b, d, "Song transitions", Glyph.SHUFFLE, host.settingsScreen::transitions);
    action(
        b,
        d,
        "Stop playback",
        Glyph.STOP,
        () -> {
          if (host.audio != null) host.audio.stopAudio();
          if (host.full != null) host.full.dismiss();
        });
    action(b, d, "Set as ringtone", Glyph.BELL, () -> ringtone(track));
    action(b, d, "Edit tags", Glyph.EDIT, () -> editTags(track));
    action(b, d, "Move to a folder", Glyph.FOLDER, () -> move(track));
    action(b, d, "Delete song", Glyph.TRASH, () -> delete(track));
    d.show();
  }

  void options(Track t) {
    if (t == null) return;
    LinearLayout b = host.box(false);
    Dialog d = host.sheet(t.title, b);
    LinearLayout h = host.box(true);
    ImageView art = new ImageView(host);
    host.round(art, 9);
    host.imageLoader.thumb(art, t);
    h.addView(art, host.dp(40), host.dp(40));
    host.fill(h, host.label(t.artist, 14, host.MUTED));
    String key = Songs.key(t);
    Set<String> fav = new HashSet<>(host.prefs.getStringSet("fav", Collections.emptySet()));
    boolean liked = fav.contains(key);
    TextView heart =
        host.tool(
            liked ? "Remove favourite" : "Add favourite",
            Glyph.FAV,
            () -> {
              if (!fav.remove(key)) fav.add(key);
              host.prefs.edit().putStringSet("fav", fav).apply();
              host.refresh();
              d.dismiss();
            });
    host.icon(heart, Glyph.FAV, liked ? host.PINK : host.FG);
    h.addView(heart);
    b.addView(h);
    action(b, d, "Song info", Glyph.INFO, () -> details(t));
    action(b, d, "Play after current song", Glyph.NEXT, () -> enqueue(t, true));
    action(b, d, "Add to currently playing queue", Glyph.LIST, () -> enqueue(t, false));
    action(b, d, "Add to a queue", Glyph.LIST, () -> savedQueue(t));
    action(b, d, "Add to playlists", Glyph.SONG, () -> host.collectionScreen.playlists(key));
    action(b, d, "Edit tags", Glyph.EDIT, () -> editTags(t));
    action(b, d, "Move to a folder", Glyph.FOLDER, () -> move(t));
    action(
        b,
        d,
        "Share",
        Glyph.SHARE,
        () -> {
          Intent i =
              new Intent(Intent.ACTION_SEND)
                  .setType(t.mime == null ? "audio/*" : t.mime)
                  .putExtra(Intent.EXTRA_STREAM, t.uri());
          i.setClipData(ClipData.newUri(host.getContentResolver(), t.title, t.uri()));
          i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
          host.launch(Intent.createChooser(i, "Share song"));
        });
    if (host.playlist != null)
      action(
          b,
          d,
          "Remove from playlist",
          Glyph.LIST,
          () -> host.collectionScreen.editList(host.playlist, key, false));
    action(b, d, "Delete permanently", Glyph.TRASH, () -> delete(t));
    d.show();
  }

  void enqueue(Track t, boolean next) {
    if (host.audio == null) return;
    if (host.audio.current() == null) {
      host.audio.select(Collections.singletonList(t), 0);
      return;
    }
    host.audio.queue = new ArrayList<>(host.audio.queue);
    host.audio.queue.add(next ? host.audio.index + 1 : host.audio.queue.size(), t);
    if (next) host.audio.shuffle = false;
    host.audio.saveQueue();
    host.audio.saveModes();
    host.toast(next ? "Playing next" : "Added to queue");
  }

  void savedQueue(Track t) {
    List<String> names = new ArrayList<>();
    for (String k : host.prefs.getAll().keySet())
      if (k.startsWith("queue:")) names.add(k.substring(6));
    Collections.sort(names);
    if (t != null) names.add(0, "New queue");
    if (names.isEmpty()) {
      host.toast("Use a song’s three dots to save a queue");
      return;
    }
    new ChoiceSheet(host).destinations(
        t == null ? ChoiceSheet.Kind.SAVED : ChoiceSheet.Kind.QUEUE,
        names.toArray(new String[0]),
        i -> {
          if (t == null) {
            List<Track> tracks = new ArrayList<>();
            for (String id : host.prefs.getString("queue:" + names.get(i), "").split(","))
              if (host.lookup.containsKey(id)) tracks.add(host.lookup.get(id));
            if (!tracks.isEmpty() && host.audio != null) host.audio.select(tracks, 0);
            else host.toast("No available tracks");
            return;
          }
          if (i == 0) host.input("Queue name", name -> appendQueue(name, t));
          else appendQueue(names.get(i), t);
        });
  }

  void appendQueue(String name, Track t) {
    String k = "queue:" + name, old = host.prefs.getString(k, "");
    host.prefs.edit().putString(k, old.isEmpty() ? Songs.key(t) : old + "," + t.id).apply();
    host.toast("Added to " + name);
  }

  void editTags(Track t) {
    LinearLayout b = host.box(false);
    Dialog d = host.sheet("Edit tags", b);
    host.note(b, "Changes are saved in Lunera Lite only. Original audio files stay unchanged.");
    EditText[] fields = new EditText[3];
    String[] keys = {"Title", "Artist", "Album"};
    for (int i = 0; i < 3; i++) {
      b.addView(host.label(keys[i], 13, host.MUTED));
      EditText field = new EditText(host);
      fields[i] = field;
      field.setSingleLine(true);
      field.setTextColor(host.FG);
      field.setText(new String[] {t.title, t.artist, t.albumName}[i]);
      b.addView(field);
    }
    b.addView(
        host.button(
            "Save",
            16,
            () -> {
              if (fields[0].getText().toString().trim().isEmpty()) {
                host.toast("Enter a title");
                return;
              }
              SharedPreferences.Editor ed = host.prefs.edit();
              for (int i = 0; i < 3; i++)
                ed.putString(keys[i] + ":" + t.id, fields[i].getText().toString().trim());
              ed.apply();
              readTags(t);
              if (host.audio != null)
                for (Track q : host.audio.queue) if (t.id == q.id) readTags(q);
              host.refresh();
              d.dismiss();
            }));
    d.show();
  }

  void readTags(Track t) {
    t.title = host.prefs.getString("Title:" + t.id, t.title);
    t.artist = host.prefs.getString("Artist:" + t.id, t.artist);
    t.albumName = host.prefs.getString("Album:" + t.id, t.albumName);
  }

  void writable(Runnable action) {
    if (Build.VERSION.SDK_INT <= 28
        && host.checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE")
            != PackageManager.PERMISSION_GRANTED) {
      host.pendingWrite = action;
      host.requestPermissions(new String[] {"android.permission.WRITE_EXTERNAL_STORAGE"}, 55);
    } else action.run();
  }

  void ringtone(Track t) {
    host.confirm(
        "Set as ringtone",
        "Use the full track “" + t.title + "” as the phone ringtone?",
        "Set ringtone",
        () -> {
          if (!android.provider.Settings.System.canWrite(host)) {
            host.toast("Allow system settings access, then choose the song again");
            host.launch(
                new Intent(
                    android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    android.net.Uri.parse("package:" + host.getPackageName())));
            return;
          }
          try {
            android.media.RingtoneManager.setActualDefaultRingtoneUri(
                host, android.media.RingtoneManager.TYPE_RINGTONE, t.uri());
            host.toast("Ringtone requested");
          } catch (RuntimeException e) {
            host.toast("This phone cannot use that file as a ringtone");
          }
        });
  }

  boolean matchesFile(Track t) {
    if (t.fileName == null || !new File(t.fileName).getName().equals(t.fileName)) return false;
    boolean modern = Build.VERSION.SDK_INT >= 29;
    String column = modern ? "relative_path" : "_data";
    String expected = modern ? t.folder : new File(t.folder, t.fileName).getAbsolutePath();
    try (android.database.Cursor c =
        host.getContentResolver()
            .query(t.uri(), new String[] {column, "_display_name"}, null, null, null)) {
      return c != null
          && c.moveToFirst()
          && expected.equals(c.getString(0))
          && t.fileName.equals(c.getString(1));
    }
  }

  void delete(Track t) {
    host.confirm(
        "Delete song?",
        "Permanently delete “" + t.fileName + "” from device storage? This cannot be undone.",
        "Delete",
        () ->
            writable(
                () -> {
                  if (Build.VERSION.SDK_INT >= 30) {
                    try {
                      host.deletingId = t.id;
                      host.startIntentSenderForResult(
                          ModernFiles.delete(host.getContentResolver(), t.uri()),
                          56,
                          null,
                          0,
                          0,
                          0);
                    } catch (Exception e) {
                      host.toast("Unable to request deletion");
                    }
                    return;
                  }
                  host.worker.execute(
                      () -> {
                        try {
                          if (!matchesFile(t)
                              || host.getContentResolver().delete(t.uri(), null, null) != 1)
                            throw new IllegalStateException();
                          host.runOnUiThread(() -> removed(t.id));
                        } catch (RuntimeException e) {
                          host.runOnUiThread(
                              () -> host.toast("Android denied deletion. File unchanged."));
                        }
                      });
                }));
  }

  void removed(long id) {
    if (host.audio != null && host.audio.current() != null && host.audio.current().id == id) {
      host.audio.stopAudio();
      host.audio.queue = Collections.emptyList();
      host.audio.index = 0;
      host.audio.saveQueue();
      host.player.setVisibility(View.GONE);
      if (host.full != null) host.full.dismiss();
    } else if (host.audio != null && host.audio.current() != null) {
      List<Track> kept = new ArrayList<>();
      int at = 0;
      for (int i = 0; i < host.audio.queue.size(); i++) {
        Track item = host.audio.queue.get(i);
        if (i == host.audio.index) at = kept.size();
        if (item.id != id) kept.add(item);
      }
      host.audio.index = at;
      host.audio.queue = kept;
      host.audio.saveQueue();
    }
    if (!host.isDestroyed()) host.scan();
  }

  void move(Track t) {
    TreeSet<String> folders = new TreeSet<>(host.totals.keySet());
    folders.remove(t.folder);
    if (folders.isEmpty()) {
      host.toast("No other music folder available");
      return;
    }
    String[] destinations = folders.toArray(new String[0]);
    new ChoiceSheet(host).destinations(
        ChoiceSheet.Kind.FOLDER,
        destinations,
        i -> {
          String dest = destinations[i];
          host.confirm(
              "Move to a folder",
              "Move “" + t.fileName + "” to " + dest + "?",
              "Move",
              () ->
                  writable(
                      () ->
                          host.worker.execute(
                              () -> {
                                try {
                                  if (!matchesFile(t)) throw new java.io.IOException();
                                  ContentValues values = new ContentValues();
                                  if (Build.VERSION.SDK_INT >= 29) {
                                    values.put("relative_path", dest);
                                    if (host.getContentResolver()
                                            .update(t.uri(), values, null, null)
                                        != 1) throw new java.io.IOException();
                                  } else {
                                    File from = new File(t.folder, t.fileName),
                                        to = new File(dest, t.fileName);
                                    if (!from.isFile()
                                        || !new File(dest).isDirectory()
                                        || to.exists()
                                        || !from.renameTo(to)) throw new java.io.IOException();
                                    try {
                                      values.put("_data", to.getAbsolutePath());
                                      if (host.getContentResolver()
                                              .update(t.uri(), values, null, null)
                                          != 1) throw new java.io.IOException();
                                    } catch (Exception e) {
                                      if (!to.renameTo(from))
                                        android.media.MediaScannerConnection.scanFile(
                                            host, new String[] {to.getAbsolutePath()}, null, null);
                                      throw e;
                                    }
                                  }
                                  host.runOnUiThread(
                                      () -> {
                                        if (!host.isDestroyed()) host.scan();
                                        host.toast("Moved to " + host.shortPath(dest));
                                      });
                                } catch (Exception e) {
                                  host.runOnUiThread(
                                      () ->
                                          host.toast(
                                              "Could not move. Check folder access and file"
                                                  + " name."));
                                }
                              })));
        });
  }
}
