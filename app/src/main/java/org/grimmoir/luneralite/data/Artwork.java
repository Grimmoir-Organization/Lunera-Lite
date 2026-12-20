package org.grimmoir.luneralite.data;

import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Build;
import java.io.*;

// Decode only a downsampled album image, never the embedded audio file itself.
public final class Artwork {
  public static Bitmap load(ContentResolver resolver, Songs.Track track) {
    return load(resolver, track, 512);
  }

  public static Bitmap load(ContentResolver resolver, Songs.Track track, int limit) {
    try {
      if (Build.VERSION.SDK_INT >= 29) return Modern.load(resolver, track.uri(), limit);
      if (track.album <= 0) return null;
      Uri uri =
          ContentUris.withAppendedId(
              Uri.parse("content://media/external/audio/albumart"), track.album);
      BitmapFactory.Options o = new BitmapFactory.Options();
      o.inJustDecodeBounds = true;
      try (InputStream in = resolver.openInputStream(uri)) {
        BitmapFactory.decodeStream(in, null, o);
      }
      if (o.outWidth <= 0 || o.outHeight <= 0) return null;
      o.inSampleSize = 1;
      while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > limit) o.inSampleSize *= 2;
      o.inPreferredConfig = Bitmap.Config.RGB_565;
      o.inJustDecodeBounds = false;
      try (InputStream in = resolver.openInputStream(uri)) {
        return BitmapFactory.decodeStream(in, null, o);
      }
    } catch (IOException | RuntimeException | OutOfMemoryError ignored) {
      return null;
    }
  }

  static final class Modern {
    public static Bitmap load(ContentResolver resolver, Uri uri, int limit) throws IOException {
      return resolver.loadThumbnail(uri, new android.util.Size(limit, limit), null);
    }
  }
}
