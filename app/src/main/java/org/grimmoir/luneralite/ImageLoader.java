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
import org.grimmoir.luneralite.data.Artwork;

final class ImageLoader {
  private final Library host;

  ImageLoader(Library host) {
    this.host = host;
  }

  void paintCover(Bitmap art) {
    host.cover.setScaleType(ImageView.ScaleType.FIT_CENTER);
    host.cover.setImageBitmap(art);
    host.coverFrame.setBackgroundColor(host.CARD);
    host.coverFrame.setBackground(host.shape(host.CARD, 22));
  }

  void loadCover(Track t) {
    if (!host.resumed || host.artworkId == t.id) return;
    host.artworkId = t.id;
    int generation = ++host.artGeneration;
    host.coverFrame.setBackground(host.shape(host.CARD, 22));
    host.cover.setScaleType(ImageView.ScaleType.CENTER);
    host.cover.setImageResource(R.drawable.moon);
    host.playerBackground.crop = host.frame;
    host.playerBackground.invalidate();
    host.worker.execute(
        () -> {
          android.graphics.Bitmap bitmap = Artwork.load(host.getContentResolver(), t);
          if (bitmap != null)
            host.runOnUiThread(
                () -> {
                  if (generation == host.artGeneration
                      && host.full != null
                      && host.full.isShowing()
                      && !host.isDestroyed()) paintCover(bitmap);
                });
        });
  }

  void thumb(ImageView v, Track t) {
    v.setTag(t.id);
    Bitmap art = host.thumbs.get(t.id);
    if (art != null) {
      v.setImageBitmap(art);
      return;
    }
    v.setImageDrawable(new org.grimmoir.luneralite.ui.components.InitialArtwork(t.title));
    if (host.missing.contains(t.id) || host.images.isShutdown()) return;
    host.images.execute(
        () -> {
          if (Thread.currentThread().isInterrupted()) return;
          Bitmap hit = host.thumbs.get(t.id);
          if (hit == null) {
            Bitmap b = Artwork.load(host.getContentResolver(), t, 144);
            if (b != null) {
              float scale = Math.min(1, 144f / Math.max(b.getWidth(), b.getHeight()));
              hit =
                  Bitmap.createScaledBitmap(
                      b,
                      Math.max(1, Math.round(b.getWidth() * scale)),
                      Math.max(1, Math.round(b.getHeight() * scale)),
                      true);
              host.thumbs.put(t.id, hit);
            }
          }
          Bitmap result = hit;
          host.runOnUiThread(
              () -> {
                if (host.isDestroyed()) return;
                if (result == null) host.missing.add(t.id);
                else if (Long.valueOf(t.id).equals(v.getTag())) v.setImageBitmap(result);
              });
        });
  }
}
