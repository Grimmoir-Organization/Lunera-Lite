package org.grimmoir.luneralite.data;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import java.io.File;
import java.util.*;

public final class Songs {
  public static final class Track {
    public final long id, album, dateAdded;
    public final int duration;
    public String title, artist, albumName;
    public final String folder;
    public final String fileName;
    public final String mime;

    Track(
        long id,
        String title,
        String artist,
        String folder,
        long album,
        int duration,
        String albumName,
        String fileName,
        String mime,
        long dateAdded) {
      this.dateAdded = dateAdded;
      this.albumName = albumName;
      this.fileName = fileName;
      this.mime = mime;
      this.duration = duration;
      this.album = album;
      this.id = id;
      this.title = title == null ? "Untitled" : title;
      this.artist = artist == null || artist.equals("<unknown>") ? "Unknown artist" : artist;
      this.folder = folder;
    }

    public Uri uri() {
      return ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id);
    }
  }

  public static List<Track> scan(ContentResolver resolver) {
    boolean modern = Build.VERSION.SDK_INT >= 29;
    String[] columns = {
      "_id",
      "title",
      "artist",
      modern ? "relative_path" : "_data",
      "album_id",
      "duration",
      "album",
      "_display_name",
      "mime_type",
      "date_added"
    };
    List<Track> songs = new ArrayList<>();
    try (Cursor c =
        resolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            columns,
            "(is_music!=0 OR mime_type LIKE 'audio/%')",
            null,
            "title COLLATE NOCASE ASC")) {
      if (c == null) throw new IllegalStateException("Media storage is unavailable");
      while (!Thread.currentThread().isInterrupted() && c.moveToNext()) {
        String path = c.getString(3);
        if (!modern && path != null) path = new File(path).getParent();
        songs.add(
            new Track(
                c.getLong(0),
                c.getString(1),
                c.getString(2),
                path == null ? "Other" : path,
                c.getLong(4),
                (int) Math.max(0, Math.min(Integer.MAX_VALUE, c.getLong(5))),
                c.getString(6),
                c.getString(7),
                c.getString(8),
                c.getLong(9)));
      }
    }
    return songs;
  }

  public static String key(Track t) {
    return Long.toString(t.id);
  }
}
