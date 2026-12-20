package org.grimmoir.luneralite;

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

final class BackupScreen {
  private final Library host;

  BackupScreen(Library host) {
    this.host = host;
  }

  void backup() {
    Page p = host.new Page("Backup & restore");
    host.note(
        p.body,
        "Export playlists, saved queues, favourites and history for this music library. Restoring"
            + " replaces these collections. Songs and images stay on the phone.");
    LinearLayout b = p.block();
    host.settingsScreen.settingsRow(
        b,
        "Export backup",
        Glyph.SHARE,
        host.BLUE,
        () ->
            document(
                new Intent(Intent.ACTION_CREATE_DOCUMENT)
                    .setType("application/json")
                    .putExtra(Intent.EXTRA_TITLE, "Lunera-Lite.json"),
                52));
    host.settingsScreen.settingsRow(
        b,
        "Restore backup",
        Glyph.UPDATE,
        host.ORANGE,
        () -> document(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*"), 53));
    p.show();
  }

  void document(Intent i, int code) {
    try {
      host.startActivityForResult(i.addCategory(Intent.CATEGORY_OPENABLE), code);
    } catch (RuntimeException e) {
      host.toast("No document picker available");
    }
  }

  boolean collection(String k) {
    return k.startsWith("list:")
        || k.startsWith("queue:")
        || k.equals("history")
        || k.equals("fav");
  }

  void transfer(android.net.Uri uri, int code) {
    String key = host.lyricKey;
    host.worker.execute(
        () -> {
          try {
            if (code == 52) {
              org.json.JSONObject out = new org.json.JSONObject();
              out.put("format", "LuneraLite-1");
              for (String k : host.prefs.getAll().keySet())
                if (collection(k))
                  out.put(
                      k,
                      k.equals("fav")
                          ? android.text.TextUtils.join(
                              ",", host.prefs.getStringSet(k, Collections.emptySet()))
                          : host.prefs.getString(k, ""));
              try (java.io.OutputStream os =
                  host.getContentResolver().openOutputStream(uri, "wt")) {
                os.write(out.toString().getBytes("UTF-8"));
              }
              host.runOnUiThread(() -> host.toast("Backup saved"));
              return;
            }
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            try (java.io.InputStream in = host.getContentResolver().openInputStream(uri)) {
              byte[] buf = new byte[4096];
              int n;
              while ((n = in.read(buf)) != -1) {
                if (out.size() + n > (code == 54 ? 65536 : 1048576))
                  throw new java.io.IOException();
                out.write(buf, 0, n);
              }
            }
            String value = out.toString("UTF-8");
            if (code == 54) {
              if (key == null || value.indexOf(0) >= 0 || value.trim().isEmpty())
                throw new java.io.IOException();
              host.prefs.edit().putString(key, value).apply();
              host.runOnUiThread(
                  () -> {
                    if (!host.isDestroyed()
                        && host.audio != null
                        && host.audio.current() != null
                        && key.equals("lyrics:" + host.audio.current().id))
                      host.playerScreen.lyrics();
                  });
              return;
            }
            org.json.JSONObject json = new org.json.JSONObject(value);
            if (!"LuneraLite-1".equals(json.optString("format"))) throw new java.io.IOException();
            Map<String, String> data = new HashMap<>();
            for (Iterator<String> it = json.keys(); it.hasNext(); ) {
              String k = it.next();
              if (!collection(k)) continue;
              String ids = json.getString(k);
              if (k.length() > 256 || !ids.matches("[0-9,]*")) throw new java.io.IOException();
              data.put(k, ids);
            }
            host.runOnUiThread(
                () -> {
                  if (host.isDestroyed()) return;
                  host.confirm(
                      "Restore backup",
                      "Replace playlists, saved queues, history and favourites on this device?",
                      "Restore",
                      () -> {
                        SharedPreferences.Editor ed = host.prefs.edit();
                        for (String k : host.prefs.getAll().keySet())
                          if (collection(k)) ed.remove(k);
                        for (String k : data.keySet()) {
                          if (k.equals("fav")) {
                            Set<String> ids = new HashSet<>(Arrays.asList(data.get(k).split(",")));
                            ids.remove("");
                            ed.putStringSet(k, ids);
                          } else ed.putString(k, data.get(k));
                        }
                        ed.apply();
                        host.refresh();
                        host.toast("Backup restored");
                      });
                });
          } catch (Exception e) {
            host.runOnUiThread(() -> host.toast("Could not read or save this file"));
          }
        });
  }
}
