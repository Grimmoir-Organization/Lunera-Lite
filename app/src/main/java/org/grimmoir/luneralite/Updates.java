package org.grimmoir.luneralite;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import android.widget.TextView;
import java.io.*;
import java.net.*;
import java.util.Arrays;
import java.util.concurrent.*;
import org.json.*;

public final class Updates extends JobService {
  static final String RELEASES = "https://github.com/" + ReleaseConfig.REPO + "/releases";
  static final String API = "https://api.github.com/repos/" + ReleaseConfig.REPO + "/releases";
  static final int BUILD = BuildConfig.VERSION_CODE;
  static final long INTERVAL = 900000L, DAY = 86400000L;
  static final ExecutorService io = Executors.newSingleThreadExecutor();

  static SharedPreferences settings(Context c) {
    return c.getSharedPreferences("library", 0);
  }

  static void schedule(Context c) {
    Context app = c.getApplicationContext();
    io.execute(
        () -> {
          try {
            JobScheduler js = (JobScheduler) app.getSystemService(JOB_SCHEDULER_SERVICE);
            if (!settings(app).getBoolean("autoUpdates", true)) {
              js.cancel(812);
              cancel(app);
              return;
            }
            for (JobInfo j : js.getAllPendingJobs())
              if (j.getId() == 812 && j.getIntervalMillis() == INTERVAL && j.isPersisted()) return;
            js.schedule(
                new JobInfo.Builder(812, new ComponentName(app, Updates.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPersisted(true)
                    .setPeriodic(INTERVAL)
                    .build());
          } catch (RuntimeException ignored) {
          }
        });
  }

  static void cancel(Context c) {
    ((NotificationManager) c.getSystemService(NOTIFICATION_SERVICE)).cancel(812);
  }

  static boolean allowed(Context c) {
    return Build.VERSION.SDK_INT < 33
        || c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
            == PackageManager.PERMISSION_GRANTED;
  }

  static boolean post(Context c, String title, String text, boolean installed) {
    if (!allowed(c)) return false;
    try {
      NotificationManager nm = (NotificationManager) c.getSystemService(NOTIFICATION_SERVICE);
      if (Build.VERSION.SDK_INT >= 24 && !nm.areNotificationsEnabled()) return false;
      Notification.Builder b =
          Build.VERSION.SDK_INT >= 26 ? channel(c, nm) : new Notification.Builder(c);
      Intent open =
          new Intent(c, Library.class).setAction(installed ? "lite.NOTES" : "lite.UPDATE");
      nm.notify(
          812,
          b.setSmallIcon(R.drawable.ic_status)
              .setContentTitle(title)
              .setColor(0xffc8103d)
              .setContentText(text)
              .setOnlyAlertOnce(true)
              .setAutoCancel(true)
              .setContentIntent(
                  PendingIntent.getActivity(
                      c,
                      812,
                      open,
                      PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT))
              .build());
      return true;
    } catch (RuntimeException ignored) {
      return false;
    }
  }

  static Notification.Builder channel(Context c, NotificationManager nm) {
    nm.createNotificationChannel(
        new NotificationChannel(
            "lite_updates", "Software updates", NotificationManager.IMPORTANCE_DEFAULT));
    return new Notification.Builder(c, "lite_updates");
  }

  public static final class Replaced extends BroadcastReceiver {
    public void onReceive(Context c, Intent i) {
      if (!Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction())) return;
      SharedPreferences p = settings(c);
      p.edit().putInt("installedPending", BUILD).remove("lastChecked").remove("notified").apply();
      cancel(c);
      schedule(c);
      if (p.getInt("notesRead", 0) != BUILD && p.getBoolean("autoUpdates", true))
        post(c, "Lunera Lite updated", "Build " + BUILD + " installed · See what’s new", true);
    }
  }

  static boolean snoozed(SharedPreferences p, Release r) {
    return r.tag.equals(p.getString("laterTag", ""))
        && System.currentTimeMillis() < p.getLong("laterUntil", 0);
  }

  static Release automatic(Context c) throws Exception {
    SharedPreferences p = settings(c);
    if (!p.getBoolean("autoUpdates", true)) return null;
    long age = System.currentTimeMillis() - p.getLong("lastChecked", 0);
    if (age >= 0 && age < INTERVAL && p.getString("notified", "").isEmpty()) return null;
    Release r = find(c);
    if (!p.getBoolean("autoUpdates", true)) return null;
    p.edit().putLong("lastChecked", System.currentTimeMillis()).apply();
    if (r == null || snoozed(p, r)) {
      if (!p.getString("notified", "").isEmpty()) {
        cancel(c);
        p.edit().remove("notified").apply();
      }
      return null;
    }
    if (!r.tag.equals(p.getString("notified", ""))
        && post(c, "Lunera Lite update available", r.label() + " · Tap to review", false))
      p.edit().putString("notified", r.tag).apply();
    return r;
  }

  volatile JobParameters running;

  public boolean onStartJob(JobParameters job) {
    running = job;
    io.execute(
        () -> {
          try {
            if (running == job) automatic(this);
          } catch (Exception ignored) {
          } finally {
            if (running == job) jobFinished(job, false);
          }
        });
    return true;
  }

  public boolean onStopJob(JobParameters p) {
    running = null;
    return false;
  }

  static class Release {
    int code;
    String url, tag, digest, patchName, patchDigest, patchUrl;
    int size, patchSize;
    boolean preview;

    String label() {
      return (preview ? "Pre-release" : "Stable release") + " · Build " + code;
    }
  }

  static void transfer(String url, OutputStream out, int limit) throws IOException {
    HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
    h.setRequestProperty("User-Agent", "Lunera-Lite/" + BuildConfig.VERSION_NAME);
    h.setConnectTimeout(12000);
    h.setReadTimeout(18000);
    try {
      if (h.getResponseCode() != 200 || !"https".equals(h.getURL().getProtocol()))
        throw new IOException();
      try (InputStream in = h.getInputStream()) {
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) != -1) {
          limit -= n;
          if (limit < 0) throw new IOException();
          out.write(buf, 0, n);
        }
      }
    } finally {
      h.disconnect();
    }
  }

  static Release find(Context c) throws Exception {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try {
      transfer(API, bytes, 1048576);
    } catch (IOException first) {
      bytes.reset();
      transfer(API, bytes, 1048576);
    }
    JSONArray list = new JSONArray(bytes.toString("UTF-8"));
    Release best = null;
    for (int i = 0; i < list.length(); i++) {
      JSONObject row = list.getJSONObject(i);
      boolean preview = row.optBoolean("prerelease");
      if (row.optBoolean("draft") || preview && !settings(c).getBoolean("preview", false)) continue;
      String tag = row.getString("tag_name");
      if (!tag.matches("v[0-9.]+-build[.][0-9]{1,9}")) continue;
      int code = Integer.parseInt(tag.substring(tag.lastIndexOf('.') + 1));
      if (code <= BUILD || best != null && code <= best.code) continue;
      JSONArray assets = row.getJSONArray("assets");
      for (int k = 0; k < assets.length(); k++) {
        JSONObject a = assets.getJSONObject(k);
        String url = a.optString("browser_download_url");
        if (!url.startsWith(RELEASES + "/download/" + tag + "/Lunera-Lite-")
            || !url.endsWith(".apk")) continue;
        best = new Release();
        best.tag = tag;
        best.url = url;
        best.code = code;
        best.preview = preview;
        best.digest = a.optString("digest");
        best.size = a.optInt("size");
        String name = "Lunera-Lite-" + BUILD + "-" + code + ".ldp";
        String patchUrl = RELEASES + "/download/" + tag + "/" + name;
        for (int iPatch = 0; iPatch < assets.length(); iPatch++) {
          JSONObject patch = assets.getJSONObject(iPatch);
          int length = patch.optInt("size");
          if (best.size <= ApkPatch.LIMIT && length > 0 && length < best.size
              && patchUrl.equals(patch.optString("browser_download_url"))
              && patch.optString("digest").matches("sha256:[0-9a-f]{64}")) {
            best.patchName = name;
            best.patchSize = length;
            best.patchDigest = patch.getString("digest");
            best.patchUrl = patchUrl;
            break;
          }
        }
      }
    }
    return best;
  }

  static void foreground(Library a) {
    SharedPreferences p = settings(a);
    if (a.isDestroyed() || a.isFinishing() || !a.resumed || a.alertOpen) return;
    if (p.getInt("notesRead", 0) != BUILD) {
      boolean upgraded = p.getInt("installedPending", 0) == BUILD;
      try {
        PackageInfo info = a.getPackageManager().getPackageInfo(a.getPackageName(), 0);
        upgraded |= info.lastUpdateTime > info.firstInstallTime;
      } catch (Exception ignored) {
      }
      if (upgraded) {
        a.alertOpen = true;
        Dialog dialog = a.updateScreen.notes(true);
        dialog.setOnDismissListener(
            x -> {
              a.alertOpen = false;
              if (a.resumed && !a.isFinishing()) a.wallpaper.postDelayed(a.alertCheck, 600);
            });
        return;
      }
      p.edit().putInt("notesRead", BUILD).apply();
    }
    if (!p.getBoolean("autoUpdates", true) || a.checkedThisVisit) return;
    if (!allowed(a) && !p.getBoolean("askedNotify", false) && p.contains("chosen")) {
      p.edit().putBoolean("askedNotify", true).apply();
      a.requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 71);
      return;
    }
    a.checkedThisVisit = true;
    io.execute(
        () -> {
          try {
            Release r = automatic(a.getApplicationContext());
            if (r != null)
              a.runOnUiThread(
                  () -> {
                    if (a.resumed
                        && !a.isFinishing()
                        && !a.isDestroyed()
                        && !a.alertOpen
                        && p.getBoolean("autoUpdates", true)
                        && !snoozed(p, r)) prompt(a, r, null);
                  });
          } catch (Exception ignored) {
          }
        });
  }

  static void prompt(Library a, Release r, TextView source) {
    if (a.alertOpen) return;
    a.alertOpen = true;
    android.widget.LinearLayout body = a.box(false);
    Dialog d = a.sheet("Update available", body);
    a.heading(body, r.label());
    TextView status =
        a.label(
            "Install over your current app. Your music library stays on this device.", 14, a.MUTED);
    status.setSingleLine(false);
    body.addView(status);
    a.gap(body, 12);
    TextView install = a.confirm("Update & install", () -> {});
    install.setOnClickListener(
        v -> {
          cancel(a);
          if (source != null) {
            d.dismiss();
            download(a, r, source);
          } else download(a, r, status);
        });
    body.addView(install);
    body.addView(
        a.button(
            "Later",
            16,
            () -> {
              settings(a)
                  .edit()
                  .putString("laterTag", r.tag)
                  .putLong("laterUntil", System.currentTimeMillis() + DAY)
                  .remove("notified")
                  .remove("lastChecked")
                  .apply();
              cancel(a);
              d.dismiss();
              a.toast("Reminder paused for 24 hours");
            }));
    d.setOnDismissListener(x -> a.alertOpen = false);
    d.show();
  }

  static void check(Library a, TextView msg) {
    settings(a).edit().remove("installFailure" + BUILD).apply();
    msg.setText("Checking GitHub…");
    io.execute(
        () -> {
          try {
            Release r = find(a);
            a.runOnUiThread(
                () -> {
                  if (a.isDestroyed() || !msg.isShown()) return;
                  msg.setText(r == null ? "You’re on the latest version" : r.label());
                  if (r != null) prompt(a, r, msg);
                });
          } catch (Exception e) {
            a.runOnUiThread(() -> msg.setText("Couldn’t reach GitHub. Try again."));
          }
        });
  }

  private static byte[] mirror(String name) throws Exception {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    transfer(API.substring(0, API.lastIndexOf('/')) + "/contents/" + name + "?ref=lite-updates",
        bytes, 1550000);
    JSONObject asset = new JSONObject(bytes.toString("UTF-8"));
    if (!"base64".equals(asset.getString("encoding"))) throw new IOException();
    return android.util.Base64.decode(asset.getString("content"), android.util.Base64.DEFAULT);
  }

  private static boolean tryPatch(Library a, Release r, File tmp) {
    if (r.patchUrl == null) return false;
    try {
      byte[] patch;
      if (Build.VERSION.SDK_INT < 26) {
        patch = mirror(r.patchName);
      } else {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(r.patchSize);
        transfer(r.patchUrl, bytes, r.patchSize);
        patch = bytes.toByteArray();
      }
      if (patch.length != r.patchSize || !ApkPatch.digest(patch).equals(r.patchDigest))
        throw new IOException("Patch digest");
      ApkPatch.apply(new File(a.getApplicationInfo().sourceDir), patch, BUILD, r.code,
          tmp, r.size, r.digest);
      return true;
    } catch (Exception failed) {
      tmp.delete();
      return false;
    }
  }

  static void fetchApk(Release r, File file, java.security.MessageDigest md) throws Exception {
    // Older trust stores can reach the API but reject the release CDN.
    // Use the identical signed bytes over verified HTTPS in that case.
    if (Build.VERSION.SDK_INT >= 26) {
      try (OutputStream out =
          new java.security.DigestOutputStream(new FileOutputStream(file), md)) {
        transfer(r.url, out, 16000000);
        return;
      } catch (IOException unavailable) {
        md.reset();
      }
    }
    try {
      byte[] apk = mirror(r.code + ".apk");
      try (FileOutputStream out = new FileOutputStream(file)) {
        out.write(apk);
      }
      md.update(apk);
    } catch (Exception ex) {
      if (Build.VERSION.SDK_INT >= 26) throw ex;
      md.reset();
      try (OutputStream out =
          new java.security.DigestOutputStream(new FileOutputStream(file), md)) {
        transfer(r.url, out, 16000000);
      }
    }
  }

  static void download(Library a, Release r, TextView msg) {
    if (Build.VERSION.SDK_INT < 26
        && android.provider.Settings.Secure.getInt(
                a.getContentResolver(), "install_non_market_apps", 1)
            == 0) {
      msg.setText(
          "Android blocked installs from outside the store. Review Security settings, then retry.");
      return;
    }
    if (Build.VERSION.SDK_INT >= 26 && !a.getPackageManager().canRequestPackageInstalls()) {
      msg.setText("Allow installs for Lite, then check again.");
      a.launch(
          new Intent(
              "android.settings.MANAGE_UNKNOWN_APP_SOURCES",
              Uri.parse("package:" + a.getPackageName())));
      return;
    }
    msg.setText(r.patchUrl == null ? "Downloading update…" : "Applying smaller update…");
    io.execute(
        () -> {
          String problem = "Download failed. Check your connection or use GitHub releases.";
          File tmp = new File(a.getCacheDir(), "upgrade.apk");
          try {
            if (!tryPatch(a, r, tmp)) {
              if (r.patchUrl != null)
                a.runOnUiThread(() -> msg.setText("Downloading full update…"));
              java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
              fetchApk(r, tmp, md);
              problem = "The download doesn’t match the published checksum. Retry later.";
              if (!ApkPatch.hex(md.digest()).equals(r.digest)) throw new IOException();
            }
            problem = "Package, version or signature mismatch. Your app is unchanged.";
            PackageManager pm = a.getPackageManager();
            PackageInfo mine = pm.getPackageInfo(a.getPackageName(), PackageManager.GET_SIGNATURES);
            PackageInfo next =
                pm.getPackageArchiveInfo(tmp.getPath(), PackageManager.GET_SIGNATURES);
            if (next == null
                || !mine.packageName.equals(next.packageName)
                || next.versionCode != r.code
                || next.versionCode <= mine.versionCode
                || next.signatures == null
                || next.signatures.length == 0
                || !Arrays.equals(mine.signatures, next.signatures)) throw new IOException();
            problem =
                "Unable to stage the update. Check free storage and installation permissions.";
            if (!tmp.renameTo(UpdateFile.apk(a))) throw new IOException();
            if (Build.VERSION.SDK_INT < 26) {
              installLegacy(a, UpdateFile.apk(a));
              a.runOnUiThread(() -> msg.setText("Verified. Confirm installation in Android."));
              return;
            }
            a.runOnUiThread(
                () -> {
                  if (a.isDestroyed()) return;
                  msg.setText("Verified. Confirm installation in Android.");
                  a.launch(
                      new Intent(Intent.ACTION_VIEW)
                          .setDataAndType(
                              UpdateFile.uri(a), "application/vnd.android.package-archive")
                          .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
                });
          } catch (Exception e) {
            String reason = problem;
            a.runOnUiThread(() -> msg.setText(reason));
          } finally {
            tmp.delete();
          }
        });
  }

  // On Marshmallow the stock installer may reject content URIs. Stream the
  // verified APK into a user-confirmed session in the system installer.
  static void installLegacy(Context c, File apk) throws IOException {
    PackageInstaller installer = c.getPackageManager().getPackageInstaller();
    PackageInstaller.SessionParams params =
        new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
    params.setAppPackageName(c.getPackageName());
    int id = installer.createSession(params);
    boolean sent = false;
    try (PackageInstaller.Session session = installer.openSession(id)) {
      try (InputStream in = new FileInputStream(apk);
          OutputStream out = session.openWrite("base.apk", 0, apk.length())) {
        byte[] bytes = new byte[16384];
        int n;
        while ((n = in.read(bytes)) != -1) out.write(bytes, 0, n);
        session.fsync(out);
      }
      PendingIntent result =
          PendingIntent.getBroadcast(
              c, id, new Intent(c, InstallResult.class), PendingIntent.FLAG_UPDATE_CURRENT);
      session.commit(result.getIntentSender());
      sent = true;
    } finally {
      if (!sent) installer.abandonSession(id);
    }
  }

  public static final class InstallResult extends BroadcastReceiver {
    public void onReceive(Context c, Intent i) {
      int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
      if (status == PackageInstaller.STATUS_SUCCESS) return;
      if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
        Intent prompt = i.getParcelableExtra(Intent.EXTRA_INTENT);
        if (prompt != null)
          try {
            c.startActivity(prompt.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
          } catch (RuntimeException ignored) {
          }
      }
      String problem;
      switch (status) {
        case PackageInstaller.STATUS_FAILURE_STORAGE:
          problem = "Free up storage and try again.";
          break;
        case PackageInstaller.STATUS_FAILURE_BLOCKED:
          problem = "Installation blocked. Review Android security settings.";
          break;
        case PackageInstaller.STATUS_FAILURE_ABORTED:
          problem = "Installation cancelled.";
          break;
        case PackageInstaller.STATUS_FAILURE_CONFLICT:
          problem = "Installed app conflicts with this update.";
          break;
        case PackageInstaller.STATUS_FAILURE_INCOMPATIBLE:
          problem = "This update is incompatible with your device.";
          break;
        default:
          problem =
              "Android installer failed (code " + status + "). Try the signed APK from GitHub.";
      }
      settings(c).edit().putString("installFailure" + BUILD, problem).apply();
      android.widget.Toast.makeText(c, problem, android.widget.Toast.LENGTH_LONG).show();
    }
  }
}
