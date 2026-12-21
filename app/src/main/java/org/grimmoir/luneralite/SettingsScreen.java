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

final class SettingsScreen {
  private final Library host;

  SettingsScreen(Library host) {
    this.host = host;
  }

  void report() {
    try (java.io.BufferedReader in =
        new java.io.BufferedReader(
            new java.io.InputStreamReader(host.openFileInput(Diagnostics.FILE)))) {
      StringBuilder data = new StringBuilder();
      for (String line; (line = in.readLine()) != null; ) data.append(line).append('\n');
      LinearLayout body = host.box(false);
      Dialog d = host.sheet("Last crash report", body);
      TextView details = host.label(data.toString(), 12, host.FG);
      details.setSingleLine(false);
      body.addView(details);
      body.addView(
          host.button(
              "Copy",
              16,
              () -> {
                ((ClipboardManager) host.getSystemService(host.CLIPBOARD_SERVICE))
                    .setPrimaryClip(ClipData.newPlainText("Lunera Lite", data.toString()));
                host.toast("Report copied");
                d.dismiss();
              }));
      body.addView(
          host.button(
              "Delete",
              16,
              () -> {
                host.deleteFile(Diagnostics.FILE);
                d.dismiss();
              }));
      d.show();
    } catch (java.io.IOException e) {
      host.toast("No saved crash report");
    }
  }

  void settingsRow(LinearLayout group, String name, int glyph, int color, Runnable action) {
    if (group.getChildCount() > 0) {
      View line = new View(host);
      line.setBackgroundColor(host.SOFT);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 1);
      lp.leftMargin = host.dp(58);
      group.addView(line, lp);
    }
    LinearLayout row = host.box(true);
    row.setPadding(host.dp(14), host.dp(10), host.dp(14), host.dp(10));
    row.setMinimumHeight(host.dp(52));
    ImageView icon = new ImageView(host);
    icon.setBackground(host.shape((color & 0xffffff) | 0x26000000, 10));
    icon.setPadding(host.dp(6), host.dp(6), host.dp(6), host.dp(6));
    icon.setImageDrawable(
        new Glyph(
            glyph,
            color == host.GRAY ? host.FG : host.light ? color : host.blend(color),
            host.dp(18)));
    row.addView(icon, host.dp(30), host.dp(30));
    TextView text = host.label(name, 16, host.FG);
    text.setSingleLine(false);
    text.setPadding(host.dp(14), 0, host.dp(8), 0);
    host.fill(row, text);
    ImageView arrow = new ImageView(host);
    arrow.setImageDrawable(new Glyph(Glyph.RIGHT, host.MUTED, host.dp(16)));
    row.addView(arrow, host.dp(16), host.dp(16));
    row.setOnClickListener(
        v -> {
          Diagnostics.action = name;
          action.run();
        });
    group.addView(row);
  }

  LinearLayout group(LinearLayout page) {
    host.gap(page, 12);
    LinearLayout v = host.box(false);
    v.setBackground(host.shape(host.CARD, 18));
    page.addView(v);
    return v;
  }

  void identity(Page p) {
    LinearLayout b = p.block(), row = host.box(true);
    row.setPadding(host.dp(14), host.dp(14), host.dp(10), host.dp(14));
    ImageView moon = new ImageView(host);
    moon.setImageResource(R.drawable.moon);
    row.addView(moon, host.dp(52), host.dp(52));
    LinearLayout titles = host.box(false);
    host.heading(titles, "Lunera Lite").setPadding(host.dp(12), 0, 0, 0);
    TextView version =
        host.label(
            BuildConfig.VERSION_NAME + "   ·   Build " + Updates.BUILD + "   ·   Crimson",
            13,
            host.MUTED);
    version.setPadding(host.dp(12), host.dp(4), 0, 0);
    titles.addView(version);
    host.fill(row, titles);
    b.addView(row);
  }

  void menu() {
    Page p = host.new Page("Settings");
    host.settings = p.dialog;
    Runnable showUpdates = host.updateScreen::software;
    settingsRow(p.block(), "Software Update", Glyph.UPDATE, host.BLUE, showUpdates);
    LinearLayout tools = p.block();
    settingsRow(tools, "Listening & app usage", Glyph.CLOCK, host.PURPLE, this::usage);
    settingsRow(tools, "Backup & restore", Glyph.SHARE, host.BLUE, host.backupScreen::backup);
    settingsRow(tools, "Notifications", Glyph.BELL, host.RED, this::notificationSettings);
    LinearLayout design = p.block();
    settingsRow(design, "Appearance", Glyph.IMAGE, host.PURPLE, this::appearance);

    settingsRow(design, "Library", Glyph.SONG, host.ORANGE, this::librarySettings);
    settingsRow(p.block(), "About Lunera", Glyph.INFO, host.GRAY, this::about);
    EditText search = new EditText(host);
    search.setHint("Search");
    search.setSingleLine(true);
    search.setCompoundDrawables(new Glyph(Glyph.FIND, host.MUTED, host.dp(19)), null, null, null);
    search.setCompoundDrawablePadding(host.dp(9));
    search.setTextColor(host.FG);
    search.setHintTextColor(host.MUTED);
    search.setPadding(host.dp(16), host.dp(9), host.dp(16), host.dp(9));
    search.setTextSize(16);
    host.glass(search, 24);
    LinearLayout matches = host.box(false);
    p.body.addView(matches);
    p.host.addView(search, -1, host.dp(46));
    search.addTextChangedListener(
        new android.text.TextWatcher() {
          public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

          public void onTextChanged(CharSequence s, int a, int b, int c) {}

          public void afterTextChanged(android.text.Editable value) {
            String query = value.toString().trim().toLowerCase(Locale.ROOT);
            for (int i = 1; i < p.body.indexOfChild(matches); i++)
              p.body.getChildAt(i).setVisibility(query.isEmpty() ? View.VISIBLE : View.GONE);
            matches.removeAllViews();
            p.sc.scrollTo(0, 0);
            if (query.isEmpty()) return;
            String[] names = {
              "Software Update",
              "Listening & app usage",
              "Backup & restore",
              "Notifications",
              "Appearance",
              "Library",
              "About Lunera",
              "Themes & colors",
              "Custom image background",
              "Accent color",
              "Player design",
              "Music folders",
              "Folders in All Songs",
              "Last crash report"
            };
            Runnable[] actions = {
              showUpdates,
              SettingsScreen.this::usage,
              host.backupScreen::backup,
              SettingsScreen.this::notificationSettings,
              SettingsScreen.this::appearance,
              SettingsScreen.this::librarySettings,
              SettingsScreen.this::about,
              SettingsScreen.this::themes,
              host.backgroundEditor::backgroundOptions,
              SettingsScreen.this::themes,
              SettingsScreen.this::design,
              host.musicFolders::folders,
              host.musicFolders::includeFolders,
              SettingsScreen.this::report
            };
            for (int i = 0; i < names.length; i++)
              if (names[i].toLowerCase(Locale.ROOT).contains(query))
                matches.addView(host.item(names[i], Glyph.FIND, actions[i]));
            if (matches.getChildCount() == 0) host.note(matches, "No settings found");
          }
        });
    p.host.setFocusableInTouchMode(true);
    p.host.requestFocus();
    p.dialog
        .getWindow()
        .setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    p.show();
  }

  void appearance() {
    Page p = host.new Page("Appearance");
    host.note(p.body, "Theme & colors");
    LinearLayout b = p.block();
    settingsRow(b, "Themes & colors", Glyph.IMAGE, host.PURPLE, this::themes);

    settingsRow(b, "Player design", Glyph.PLAY, host.RED, this::design);
    settingsRow(
        p.block(),
        "Custom image background",
        Glyph.IMAGE,
        host.PURPLE,
        () -> {
          p.dialog.dismiss();
          host.backgroundEditor.backgroundOptions();
        });
    p.show();
  }

  void themes() {
    Page p = host.new Page("Themes & colors");
    LinearLayout b = p.block();
    for (String mode : new String[] {"Light", "Dark", "System"}) {
      settingsRow(
          b,
          mode,
          mode.equals(host.prefs.getString("theme", host.light ? "Light" : "Dark"))
              ? Glyph.CHECK
              : Glyph.MOON,
          host.PURPLE,
          () -> {
            host.prefs.edit().putString("theme", mode).apply();
            p.dialog.dismiss();
            host.recreate();
          });
    }
    host.note(p.body, "Accent color");
    LinearLayout accents = host.box(true);
    p.body.addView(accents);
    for (int c : new int[] {0xffbf123a, 0xff8356cd, 0xff2879cf, 0xff13885d, 0xffcc6715}) {
      TextView swatch =
          host.button(
              "",
              14,
              () -> {
                host.prefs.edit().putInt("accent", c).apply();
                host.recreate();
              });
      swatch.setContentDescription(
          c == 0xffbf123a ? "Crimson" : "Accent " + Integer.toHexString(c));
      swatch.setBackground(host.shape(c, 26));
      host.fill(accents, swatch);
    }
    settingsRow(
        p.block(),
        "Custom image background",
        Glyph.IMAGE,
        host.PURPLE,
        () -> {
          p.dialog.dismiss();
          host.backgroundEditor.backgroundOptions();
        });
    p.show();
  }

  void design() {
    Page p = host.new Page("Player design");
    LinearLayout b = p.block();

    host.pageSwitch(b, "Show player options", "showOptions", true, () -> {});
    host.note(p.body, "Changes apply the next time you open Now Playing.");
    p.show();
  }

  void controls() {
    Page p = host.new Page("Playback controls");
    host.note(p.body, "Playback");
    LinearLayout b = p.block();
    host.pageSwitch(
        b,
        "Remember last queue",
        "rememberQueue",
        true,
        () -> {
          if (host.audio != null) host.audio.saveQueue();
        });
    host.pageSwitch(
        b,
        "Remember shuffle and repeat",
        "rememberModes",
        true,
        () -> {
          if (host.audio != null) host.audio.saveModes();
        });
    host.note(p.body, "Audio");
    b = p.block();
    host.pageSwitch(
        b,
        "Pause when muted",
        "pauseMuted",
        false,
        () -> {
          if (host.audio != null
              && host.prefs.getBoolean("pauseMuted", false)
              && host.level() == 0
              && host.audio.playing) host.audio.pause(false);
        });
    host.pageSwitch(b, "Keep screen on", "screen", false, host.playerScreen::screen);
    host.pageSwitch(b, "Pause when unplugged", "unplug", true, () -> {});
    host.pageSwitch(b, "Remember position", "resume", true, () -> {});
    settingsRow(p.block(), "Audio output", Glyph.AIR, host.BLUE, host.playerScreen::output);
    p.show();
  }

  void transitions() {
    Page p = host.new Page("Song transitions");
    host.pageSwitch(p.block(), "Stop after each song", "stopEach", false, () -> {});
    host.note(
        p.body, "With this off, playback follows the current queue, shuffle and repeat settings.");
    p.show();
  }

  void librarySettings() {
    Page p = host.new Page("Library");
    LinearLayout b = p.block();
    settingsRow(b, "Music folders", Glyph.SONG, host.ORANGE, host.musicFolders::folders);
    settingsRow(
        b, "Folders in All Songs", Glyph.FOLDER, host.ORANGE, host.musicFolders::includeFolders);
    settingsRow(
        p.block(),
        "Rescan music",
        Glyph.UPDATE,
        host.BLUE,
        () -> {
          host.missing.clear();
          host.thumbs.evictAll();
          host.access();
          p.dialog.dismiss();
          host.settings.dismiss();
        });
    p.show();
  }

  void about() {
    Page p = host.new Page("About Lunera");
    identity(p);
    LinearLayout card = p.block();
    host.heading(card, "Grimmoir Organization");
    host.note(
        card,
        "An offline music player for Android 6 and later. Music and listening history stay on your"
            + " phone. Lite uses GitHub to check for updates.");
    settingsRow(card, "Software Update", Glyph.UPDATE, host.BLUE, host.updateScreen::software);
    LinearLayout links = p.block();
    settingsRow(
        links,
        "Source code",
        Glyph.INFO,
        host.BLUE,
        () ->
            host.launch(
                new Intent(
                    Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://github.com/" + ReleaseConfig.REPO))));
    settingsRow(
        links,
        "GNU GPL v3",
        Glyph.LIST,
        host.PURPLE,
        () ->
            host.launch(
                new Intent(
                    Intent.ACTION_VIEW,
                    android.net.Uri.parse(
                        "https://github.com/" + ReleaseConfig.REPO + "/blob/main/LICENSE"))));
    settingsRow(links, "Last crash report", Glyph.BELL, host.RED, this::report);
    p.show();
  }

  void notificationSettings() {
    Page p = host.new Page("Notifications");
    settingsRow(
        p.block(),
        "Playback notifications",
        Glyph.BELL,
        host.RED,
        () -> {
          Intent i =
              Build.VERSION.SDK_INT >= 26
                  ? new Intent("android.settings.APP_NOTIFICATION_SETTINGS")
                      .putExtra("android.provider.extra.APP_PACKAGE", host.getPackageName())
                  : new Intent(
                      "android.settings.APPLICATION_DETAILS_SETTINGS",
                      android.net.Uri.parse("package:" + host.getPackageName()));
          host.launch(i);
        });
    host.note(p.body, "Android manages playback and lock screen notifications.");
    p.show();
  }

  void usage() {
    new Insights(host);
  }
}
