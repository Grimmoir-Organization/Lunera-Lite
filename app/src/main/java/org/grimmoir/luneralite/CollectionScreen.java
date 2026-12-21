package org.grimmoir.luneralite;

import static org.grimmoir.luneralite.data.Songs.Track;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.*;
import java.util.concurrent.*;
import org.grimmoir.luneralite.Library.*;
import org.grimmoir.luneralite.data.Artwork;
import org.grimmoir.luneralite.ui.appearance.Backdrop;
import org.grimmoir.luneralite.ui.components.Glyph;

final class CollectionScreen {
  private final Library host;

  CollectionScreen(Library host) {
    this.host = host;
  }

  String collectionKey() {
    String value =
        host.folder != null
            ? "folder:" + host.folder
            : host.playlist != null ? "playlist:" + host.playlist : "favourites";
    return "banner-"
        + UUID.nameUUIDFromBytes(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }

  void renderBanner(String heading) {
    boolean show = host.folder != null || host.playlist != null || host.tab == 2;
    host.top.setVisibility(show ? View.GONE : View.VISIBLE);
    host.findInCollection.setVisibility(show ? View.VISIBLE : View.GONE);
    host.count.setVisibility(show ? View.INVISIBLE : View.VISIBLE);
    host.banner.setVisibility(show ? View.VISIBLE : View.GONE);
    host.banner.removeAllViews();
    if (!show) return;
    String key = collectionKey();
    int mode = host.prefs.getInt(key, -1);
    ImageView art = new ImageView(host);
    host.round(art, 22);
    art.setBackground(
        host.shape(
            host.palette[
                mode >= 0 && mode < host.palette.length
                    ? mode
                    : (key.hashCode() & 0x7fffffff) % host.palette.length],
            22));
    host.banner.addView(art, -1, -1);
    if (mode == -2) {
      host.images.execute(
          () -> {
            try (java.io.InputStream in =
                new android.util.AtomicFile(new File(host.getFilesDir(), key)).openRead()) {
              Bitmap bmp = BitmapFactory.decodeStream(in);
              host.runOnUiThread(
                  () -> {
                    if (!host.isDestroyed() && art.getParent() == host.banner)
                      art.setImageBitmap(bmp);
                  });
            } catch (java.io.IOException | OutOfMemoryError ignored) {
            }
          });
    } else if (mode == -1 && !host.visible.isEmpty()) {
      Track first = host.visible.get(0);
      host.images.execute(
          () -> {
            Bitmap cover = Artwork.load(host.getContentResolver(), first);
            if (cover != null)
              host.runOnUiThread(
                  () -> {
                    if (!host.isDestroyed() && art.getParent() == host.banner)
                      art.setImageBitmap(cover);
                  });
          });
    }
    GradientDrawable shade =
        new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[] {0x10000000, 0x10000000, 0xbb000000});
    shade.setCornerRadius(host.dp(22));
    art.setForeground(shade);
    LinearLayout labels = host.box(false);
    labels.setPadding(host.dp(16), 0, host.dp(16), host.dp(9));
    TextView name = host.label(heading, 21, Color.WHITE);
    name.setPadding(0, 0, 0, 0);
    labels.addView(name);
    TextView n =
        host.label(
            host.visible.size() + (host.visible.size() == 1 ? " song" : " songs"), 13, Color.WHITE);
    n.setPadding(0, 0, 0, 0);
    labels.addView(n);
    host.banner.addView(labels, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
    for (int i = 0; i < 2; i++) {
      ImageView v =
          host.transport(
              i == 0 ? "Back" : "Edit banner",
              i == 0 ? Glyph.BACK : Glyph.EDIT,
              20,
              i == 0 ? host::onBackPressed : () -> editBanner(key));
      v.setColorFilter(Color.WHITE);
      v.setBackground(host.shape(0x76000000, 20));
      FrameLayout.LayoutParams lp =
          new FrameLayout.LayoutParams(
              host.dp(36), host.dp(36), Gravity.TOP | (i == 0 ? Gravity.START : Gravity.END));
      lp.setMargins(host.dp(9), host.dp(7), host.dp(9), 0);
      host.banner.addView(v, lp);
    }
  }

  void editBanner(String key) {
    LinearLayout body = host.box(false), colors = host.box(true);
    ChoiceMenu menu = new ChoiceMenu(host, "Edit banner", 260);
    Dialog d = menu.actions(body);
    body.addView(colors);
    String[] names = {"Berry", "Indigo", "Teal", "Plum", "Copper"};
    for (int i = 0; i < host.palette.length; i++) {
      int choice = i;
      FrameLayout slot = new FrameLayout(host);
      host.fill(colors, slot);
      ImageView swatch = new ImageView(host);
      swatch.setBackground(host.shape(host.palette[i], 24));
      swatch.setContentDescription(names[i]);
      if (host.prefs.getInt(key, -1) == i)
        swatch.setImageDrawable(new Glyph(Glyph.CHECK, Color.WHITE, host.dp(21)));
      swatch.setOnClickListener(
          v -> {
            d.dismiss();
            setBanner(key, choice);
          });
      slot.addView(swatch, new FrameLayout.LayoutParams(host.dp(40), host.dp(40), Gravity.CENTER));
    }
    host.gap(body, 12);
    host.trackActions.action(
        body,
        d,
        host.prefs.getInt(key, -1) == -2 ? "Change photo" : "Choose photo",
        Glyph.IMAGE,
        () -> {
          host.bannerRequest = key;
          host.backupScreen.document(
              new Intent(Intent.ACTION_OPEN_DOCUMENT)
                  .addCategory(Intent.CATEGORY_OPENABLE)
                  .setType("image/*"),
              57);
        });
    host.trackActions.action(
        body, d, "Restore automatic banner", Glyph.UPDATE, () -> setBanner(key, -1));
    menu.openNearTop();
  }

  void setBanner(String key, int choice) {
    if (choice != -2) new android.util.AtomicFile(new File(host.getFilesDir(), key)).delete();
    host.prefs.edit().putInt(key, choice).apply();
    host.renderList();
  }

  void saveBanner(String key, android.net.Uri uri) {
    if (key == null || !"content".equals(uri.getScheme())) return;
    host.worker.execute(
        () -> {
          android.util.AtomicFile file =
              new android.util.AtomicFile(new File(host.getFilesDir(), key));
          java.io.FileOutputStream out = null;
          try {
            Bitmap bitmap = Backdrop.decode(host, uri);
            out = file.startWrite();
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 89, out))
              throw new java.io.IOException();
            file.finishWrite(out);
            host.prefs.edit().putInt(key, -2).apply();
            host.runOnUiThread(
                () -> {
                  if (!host.isDestroyed()) host.renderList();
                });
          } catch (Exception | OutOfMemoryError e) {
            if (out != null) file.failWrite(out);
            host.runOnUiThread(() -> host.toast("Could not load banner photo"));
          }
        });
  }

  void editList(String name, String key, boolean add) {
    String id = "list:" + name;
    LinkedHashSet<String> keys =
        new LinkedHashSet<>(Arrays.asList(host.prefs.getString(id, "").split(",")));
    keys.remove("");
    if (add) keys.add(key);
    else keys.remove(key);
    host.prefs.edit().putString(id, android.text.TextUtils.join(",", keys)).apply();
    host.refresh();
  }

  void playlists(String key) {
    List<String> names = new ArrayList<>();
    for (String id : host.prefs.getAll().keySet())
      if (id.startsWith("list:")) names.add(id.substring(5));
    Collections.sort(names);
    names.add(0, "Create playlist");
    new ChoiceMenu(host, "Playlists", 238)
        .destinations(
            ChoiceMenu.Kind.PLAYLIST,
            names.toArray(new String[0]),
            i -> {
              if (i == 0)
                host.input(
                    "Playlist name",
                    name -> {
                      if (key != null) editList(name, key, true);
                      else {
                        if (!host.prefs.contains("list:" + name))
                          host.prefs.edit().putString("list:" + name, "").apply();
                        host.tab = 4;
                        host.folder = null;
                        host.playlist = name;
                        host.refresh();
                      }
                    });
              else if (key != null) editList(names.get(i), key, true);
              else {
                host.tab = 4;
                host.folder = null;
                host.playlist = names.get(i);
                host.refresh();
              }
            });
  }
}
