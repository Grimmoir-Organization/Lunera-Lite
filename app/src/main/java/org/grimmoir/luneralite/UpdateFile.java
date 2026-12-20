package org.grimmoir.luneralite;

import android.content.*;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.*;

public final class UpdateFile extends ContentProvider {
  static Uri uri(Context c) {
    return Uri.parse("content://" + c.getPackageName() + ".upgrade/Lite.apk");
  }

  static File apk(Context c) {
    return new File(c.getCacheDir(), "Lite.apk");
  }

  public boolean onCreate() {
    return true;
  }

  public String getType(Uri u) {
    return "application/vnd.android.package-archive";
  }

  public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
    if (!uri(getContext()).equals(u) || !"r".equals(mode)) throw new FileNotFoundException();
    return ParcelFileDescriptor.open(apk(getContext()), ParcelFileDescriptor.MODE_READ_ONLY);
  }

  public Cursor query(Uri u, String[] p, String s, String[] args, String order) {
    if (!uri(getContext()).equals(u)) return null;
    MatrixCursor m = new MatrixCursor(new String[] {"_display_name", "_size"});
    m.addRow(new Object[] {"Lite.apk", apk(getContext()).length()});
    return m;
  }

  public Uri insert(Uri u, ContentValues v) {
    throw new UnsupportedOperationException();
  }

  public int delete(Uri u, String s, String[] a) {
    throw new UnsupportedOperationException();
  }

  public int update(Uri u, ContentValues v, String s, String[] a) {
    throw new UnsupportedOperationException();
  }
}
