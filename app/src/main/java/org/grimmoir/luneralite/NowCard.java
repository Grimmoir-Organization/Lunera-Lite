package org.grimmoir.luneralite;

import static org.grimmoir.luneralite.data.Songs.Track;

import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.*;
import android.widget.RemoteViews;
import java.util.concurrent.*;
import org.grimmoir.luneralite.data.Artwork;

final class NowCard {
  final Playback service;
  final ThreadPoolExecutor covers =
      new ThreadPoolExecutor(
          0,
          1,
          10,
          TimeUnit.SECONDS,
          new ArrayBlockingQueue<Runnable>(1),
          new ThreadPoolExecutor.DiscardOldestPolicy());
  long song = -1;
  int generation;
  Bitmap image, placeholder;

  NowCard(Playback p) {
    service = p;
  }

  Bitmap artwork(Track t) {
    if (placeholder == null) {
      placeholder = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888);
      Canvas c = new Canvas(placeholder);
      Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
      ink.setColor(0xff303447);
      c.drawRoundRect(0, 0, 192, 192, 32, 32, ink);
      Drawable moon = service.getDrawable(R.drawable.moon);
      moon.setBounds(36, 36, 156, 156);
      moon.draw(c);
    }
    if (song != t.id) {
      song = t.id;
      image = null;
      int token = ++generation;
      covers.execute(
          () -> {
            try {
              Bitmap raw = Artwork.load(service.getContentResolver(), t, 256);
              if (raw == null) return;
              Bitmap out = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888);
              Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
              BitmapShader shader =
                  new BitmapShader(raw, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
              Matrix m = new Matrix();
              float scale = 192f / Math.min(raw.getWidth(), raw.getHeight());
              m.setScale(scale, scale);
              m.postTranslate(96 - raw.getWidth() * scale / 2, 96 - raw.getHeight() * scale / 2);
              shader.setLocalMatrix(m);
              ink.setShader(shader);
              new Canvas(out).drawRoundRect(0, 0, 192, 192, 30, 30, ink);
              service.clock.post(
                  () -> {
                    if (token != generation
                        || !service.ready
                        || service.current() != t
                        || !service.session.isActive()) return;
                    image = out;
                    try {
                      service.publish();
                    } catch (RuntimeException ignored) {
                    }
                  });
            } catch (RuntimeException | OutOfMemoryError ignored) {
            }
          });
    }
    return image == null ? placeholder : image;
  }

  void clear() {
    generation++;
    song = -1;
    image = null;
    covers.getQueue().clear();
  }

  PendingIntent open() {
    Intent i =
        new Intent(service, Library.class)
            .setAction("lite.PLAYER")
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
    return PendingIntent.getActivity(
        service, 8, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
  }

  RemoteViews layout(Track t, Bitmap cover, boolean expanded) {
    RemoteViews view =
        new RemoteViews(
            service.getPackageName(), expanded ? R.layout.playing_large : R.layout.playing_small);
    view.setTextViewText(R.id.song, t.title);
    view.setTextViewText(R.id.artist, t.artist);
    view.setImageViewBitmap(R.id.art, cover);
    view.setImageViewResource(
        R.id.play, service.playing ? R.drawable.card_pause : R.drawable.card_play);
    view.setContentDescription(R.id.play, service.playing ? "Pause" : "Play");
    view.setOnClickPendingIntent(R.id.card, open());
    view.setOnClickPendingIntent(R.id.prev, service.command("previous"));
    view.setOnClickPendingIntent(R.id.play, service.command("toggle"));
    view.setOnClickPendingIntent(R.id.next, service.command("next"));
    if (expanded) {
      view.setTextViewText(
          R.id.brand, service.playing ? "LUNERA LITE   •   PLAYING" : "LUNERA LITE   •   PAUSED");
      view.setOnClickPendingIntent(R.id.stop, service.command("stop"));
    }
    return view;
  }
}
