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

final class UpdateScreen {
  private final Library host;

  UpdateScreen(Library host) {
    this.host = host;
  }

  void news() {
    notes(false);
  }

  Dialog notes(boolean installed) {
    Page p = host.new Page("What’s new");
    host.settingsScreen.identity(p);
    LinearLayout b = p.block();
    host.heading(b, "Listening Insights");
    host.note(
        b,
        "See listening time for today, the past seven days or all time. Tap a day to see its total."
            + " Browse recent songs, folders and artists, or share a listening summary.");
    b = p.block();
    host.heading(b, "Crimson design");
    host.note(
        b,
        "A new crescent logo, compact song rows and initials for missing artwork make the library"
            + " easier to scan. Tap the page title to search.");
    b = p.block();
    host.heading(b, "Quick menus");
    host.note(
        b,
        "Open the sliders to sort by name, artist, date added or play time. Tap Descending to"
            + " reverse the order. Song actions, playlists, queues and folder choices now open in"
            + " floating menus.");
    b = p.block();
    host.heading(b, "Bug fixes");
    host.note(
        b,
        "Date added now uses the Android media library’s added date instead of the track ID. Lite"
            + " remembers the sort direction for each tab. Rounded menus have clearer edges in"
            + " light mode.");
    if (installed) {
      p.dialog.setCancelable(false);
      p.host.getChildAt(0).setVisibility(View.GONE);

      TextView title = host.label("What’s new", 22, host.FG);
      title.setTypeface(Typeface.DEFAULT_BOLD);
      title.setMinHeight(host.dp(54));
      title.setBackground(host.shape(host.CARD, 16));
      p.host.addView(title, 0);
      p.host.addView(
          host.confirm(
              "OK",
              () -> {
                host.prefs
                    .edit()
                    .putInt("notesRead", Updates.BUILD)
                    .remove("installedPending")
                    .apply();
                Updates.cancel(host);
                p.dialog.dismiss();
              }));
    }
    p.show();
    return p.dialog;
  }

  void reviewUpdate() {
    host.checkedThisVisit = true;
    host.reviewPending = true;
    software();
  }

  void software() {
    Page page = host.new Page("Software Update");
    host.settingsScreen.identity(page);
    LinearLayout b = page.block();
    TextView result =
        host.label(
            host.prefs.getString(
                "installFailure" + Updates.BUILD, "Check GitHub for a newer build"),
            14,
            host.MUTED);
    result.setSingleLine(false);
    result.setPadding(host.dp(14), 0, host.dp(14), host.dp(12));
    host.settingsScreen.settingsRow(
        b, "Check for updates", Glyph.UPDATE, host.BLUE, () -> Updates.check(host, result));
    b.addView(result);
    host.settingsScreen.settingsRow(
        b, "What’s new in this version", Glyph.LIST, host.PURPLE, this::news);
    b = page.block();
    host.pageSwitch(
        b,
        "Automatic checks",
        "autoUpdates",
        true,
        () -> {
          host.prefs.edit().remove("lastChecked").remove("notified").apply();
          Updates.schedule(host);
          if (host.prefs.getBoolean("autoUpdates", true)) {
            host.checkedThisVisit = false;
            host.wallpaper.postDelayed(host.alertCheck, 600);
          }
        });
    host.pageSwitch(
        b,
        "Include pre-releases",
        "preview",
        false,
        () -> {
          host.prefs.edit().remove("lastChecked").remove("notified").apply();
          Updates.cancel(host);
        });
    if (!Updates.allowed(host))
      host.settingsScreen.settingsRow(
          b,
          "Allow update notifications",
          Glyph.BELL,
          host.RED,
          () ->
              host.requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 71));
    host.settingsScreen.settingsRow(
        page.block(),
        "GitHub releases",
        Glyph.INFO,
        host.GRAY,
        () -> host.launch(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(Updates.RELEASES))));
    page.show();
    if (host.reviewPending) {
      host.reviewPending = false;
      Updates.check(host, result);
    }
  }
}
