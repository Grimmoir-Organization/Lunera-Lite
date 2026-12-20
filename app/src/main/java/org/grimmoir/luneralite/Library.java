package org.grimmoir.luneralite;

import static org.grimmoir.luneralite.data.Songs.Track;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.*;
import java.util.concurrent.*;
import org.grimmoir.luneralite.data.Songs;
import org.grimmoir.luneralite.data.Upgrade;
import org.grimmoir.luneralite.ui.appearance.Backdrop;
import org.grimmoir.luneralite.ui.components.Glyph;
import org.grimmoir.luneralite.ui.components.LuneraSlider;

public final class Library extends Activity {
  final CollectionScreen collectionScreen = new CollectionScreen(this);
  final LibrarySearch librarySearch = new LibrarySearch(this);
  final ImageLoader imageLoader = new ImageLoader(this);
  final BackgroundEditor backgroundEditor = new BackgroundEditor(this);
  final BackupScreen backupScreen = new BackupScreen(this);
  final TrackActions trackActions = new TrackActions(this);
  final UpdateScreen updateScreen = new UpdateScreen(this);
  final MusicFolders musicFolders = new MusicFolders(this);
  final SettingsScreen settingsScreen = new SettingsScreen(this);
  final PlayerScreen playerScreen = new PlayerScreen(this);
  int INK, PINK, MUTED;
  static final String[] TABS = {"Songs", "Folders", "Favourites", "History", "Playlists"};
  final ExecutorService worker = Executors.newSingleThreadExecutor();
  final List<Track> visible = new ArrayList<>();
  List<Track> songs = Collections.emptyList();
  final Map<String, Track> lookup = new HashMap<>();
  final Rows rows = new Rows();
  SharedPreferences prefs;
  Playback audio;
  final List<String> groups = new ArrayList<>();
  LinearLayout player;
  TextView back;

  boolean groupsOpen() {
    return (tab == 1 && folder == null) || (tab == 4 && playlist == null);
  }

  TextView title, mini, toggle, status, fullTitle, elapsed;
  TextView[] tabs = new TextView[5];
  ListView list;
  SeekBar bar;
  Dialog full;
  ImageView fullButton, cover;
  FrameLayout coverFrame;
  Backdrop playerBackground;

  long artworkId = -1;
  int artGeneration;
  boolean needsRefresh;

  boolean light;
  int FG, GLASS, SOFT, CARD;
  TextView favourites, count, sort, miniArtist, artist, end, like, shuffle, repeat;
  ImageView miniCover;
  LinearLayout floats;
  Backdrop wallpaper;
  Backdrop.Crop frame;
  final Map<String, Integer> totals = new HashMap<>();
  final android.util.LruCache<Long, Bitmap> thumbs =
      new android.util.LruCache<Long, Bitmap>(3072) {
        protected int sizeOf(Long k, Bitmap b) {
          return b.getByteCount() / 1024 + 1;
        }
      };
  final Set<Long> missing = new HashSet<>();
  final ExecutorService images =
      new ThreadPoolExecutor(
          1,
          1,
          0L,
          TimeUnit.MILLISECONDS,
          new LinkedBlockingQueue<Runnable>(18),
          new ThreadPoolExecutor.DiscardOldestPolicy());

  GradientDrawable shape(int color, int radius) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    g.setCornerRadius(dp(radius));
    return g;
  }

  void glass(View v, int radius) {
    GradientDrawable g = shape(GLASS, radius);
    g.setStroke(1, light ? 0x26000000 : 0x55ffffff);
    v.setBackground(g);
  }

  void gap(LinearLayout parent, int h) {
    parent.addView(new Space(this), 1, dp(h));
  }

  void round(ImageView v, int radius) {
    v.setScaleType(ImageView.ScaleType.CENTER_CROP);
    v.setBackground(shape(SOFT, radius));
    v.setClipToOutline(true);
  }

  TextView circle(String name, int kind, Runnable action) {
    TextView v = tool(name, kind, action);
    glass(v, 30);
    return v;
  }

  ImageView transport(String name, int type, int size, Runnable click) {
    ImageView view = new ImageView(this);
    view.setContentDescription(name);
    view.setScaleType(ImageView.ScaleType.CENTER);
    view.setMinimumHeight(dp(48));
    view.setImageDrawable(new Glyph(type, FG, dp(size)));
    view.setOnClickListener(
        v -> {
          Diagnostics.action = name;
          click.run();
        });
    return view;
  }

  void colors(Window w) {
    w.setStatusBarColor(INK);
    w.setNavigationBarColor(INK);
    w.setWindowAnimations(0);
    if (light) w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
  }

  final Set<Dialog> dialogs = Collections.newSetFromMap(new WeakHashMap<Dialog, Boolean>());

  Dialog page(LinearLayout content, boolean background) {
    Dialog d = new Dialog(this, android.R.style.Theme_Material_NoActionBar);
    dialogs.add(d);
    FrameLayout host = new FrameLayout(this);
    if (background) {
      Backdrop bg = new Backdrop(this, frame, light);
      host.addView(bg);
      if ("player".equals(content.getTag())) playerBackground = bg;
    } else host.setBackgroundColor(INK);
    host.addView(content);
    host.setFitsSystemWindows(true);
    d.setContentView(host);
    colors(d.getWindow());
    return d;
  }

  LinearLayout header(String name, Dialog d) {
    LinearLayout h = box(true);
    h.addView(circle("Back", Glyph.BACK, d::dismiss));
    TextView txt = label(name, 25, FG);
    txt.setPadding(dp(14), 0, 0, 0);
    fill(h, txt);
    return h;
  }

  Dialog sheet(String name, LinearLayout content) {
    Dialog d = new Dialog(this, android.R.style.Theme_Material_NoActionBar);
    dialogs.add(d);
    Window w = d.getWindow();
    w.setBackgroundDrawable(new ColorDrawable(0));
    w.setGravity(Gravity.BOTTOM);
    w.setWindowAnimations(0);
    w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
    w.setDimAmount(.38f);
    LinearLayout card = box(false);
    card.setBackground(shape(CARD, 22));
    card.setPadding(dp(16), dp(10), dp(16), dp(12));
    LinearLayout h = box(true);
    TextView caption = label(name, 18, FG);
    caption.setTypeface(Typeface.DEFAULT_BOLD);
    fill(h, caption);
    h.addView(tool("Close", Glyph.CLOSE, d::dismiss));
    card.addView(h);
    ScrollView sc = new ScrollView(this);
    sc.addView(content);
    card.addView(sc, new LinearLayout.LayoutParams(-1, -2, 1));
    FrameLayout outside = new FrameLayout(this);
    outside.setPadding(dp(12), dp(12), dp(12), dp(12));
    outside.addView(card, -1, -2);
    d.setContentView(outside);
    d.setCanceledOnTouchOutside(true);
    w.setLayout(-1, -2);
    w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    return d;
  }

  TextView item(String s, int type, Runnable run) {
    TextView v = button(s, 15, run);
    v.setSingleLine(false);
    v.setMaxLines(2);
    v.setGravity(Gravity.CENTER_VERTICAL);
    v.setTextColor(FG);
    v.setCompoundDrawablePadding(dp(14));
    v.setMinHeight(dp(52));
    v.setCompoundDrawables(
        new Glyph(type, PINK, dp(21)), null, new Glyph(Glyph.RIGHT, MUTED, dp(15)), null);
    return v;
  }

  void choose(String name, String[] values, Pick pick) {
    LinearLayout items = box(false);
    Dialog d = sheet(name, items);
    ListView choices = new ListView(this);
    choices.setDivider(new ColorDrawable(SOFT));
    choices.setDividerHeight(1);
    choices.setAdapter(
        new BaseAdapter() {
          public int getCount() {
            return values.length;
          }

          public String getItem(int i) {
            return values[i];
          }

          public long getItemId(int i) {
            return i;
          }

          public View getView(int i, View old, ViewGroup parent) {
            TextView v = old == null ? label("", 16, FG) : (TextView) old;
            v.setText(values[i]);
            v.setMinHeight(dp(52));
            int icon = name.equals("Play queue") ? Glyph.SONG : Glyph.RIGHT;
            if (values[i].toLowerCase(Locale.ROOT).contains("favourite")) icon = Glyph.FAV;
            v.setCompoundDrawables(new Glyph(icon, PINK, dp(18)), null, null, null);
            v.setCompoundDrawablePadding(dp(12));
            return v;
          }
        });
    choices.setOnItemClickListener(
        (p, v, i, id) -> {
          d.dismiss();
          pick.accept(i);
        });
    items.addView(
        choices,
        -1,
        Math.min(
            dp(53) * Math.min(10, values.length),
            getResources().getDisplayMetrics().heightPixels / 2));
    d.show();
  }

  void input(String name, TextInput result) {
    LinearLayout body = box(false);
    body.setGravity(Gravity.TOP);
    body.setPadding(dp(16), dp(16), dp(16), dp(12));
    Dialog d = page(body, true);
    body.addView(header(name, d));
    gap(body, 16);
    EditText field = new EditText(this);
    field.setSingleLine(true);
    field.setTextColor(FG);
    field.setHint(name.startsWith("Find") ? "Song or artist" : "Name");
    field.setHintTextColor(MUTED);
    field.setPadding(dp(15), dp(12), dp(15), dp(12));
    field.setBackground(shape(SOFT, 16));
    body.addView(field);
    Runnable submit =
        () -> {
          String value = field.getText().toString().trim();
          if (!value.isEmpty()) {
            d.dismiss();
            result.run(value);
          }
        };
    LinearLayout buttons = box(true);
    fill(buttons, button("Cancel", 16, d::dismiss));
    fill(buttons, button("OK", 16, submit));
    body.addView(buttons);
    field.setOnEditorActionListener(
        (v, i, e) -> {
          submit.run();
          return true;
        });
    d.getWindow()
        .setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
    d.show();
    field.requestFocus();
  }

  boolean bound, scanning, resumed, checkedThisVisit, alertOpen;
  final Runnable alertCheck = () -> Updates.foreground(this);
  String folder, playlist;
  int tab;
  Runnable listener;
  final ServiceConnection connection =
      new ServiceConnection() {
        public void onServiceConnected(ComponentName n, IBinder b) {
          audio = ((Playback.Link) b).get();
          audio.changed =
              listener =
                  () -> {
                    if (!resumed) needsRefresh = true;
                    else if (tab == 3) refresh();
                    else playerScreen.updatePlayer();
                  };
          audio.restore(songs);
          refresh();
        }

        public void onServiceDisconnected(ComponentName n) {
          if (full != null) full.dismiss();
          audio = null;
          player.setVisibility(View.GONE);
        }
      };

  int dp(int n) {
    return Math.round(getResources().getDisplayMetrics().density * n);
  }

  LinearLayout box(boolean row) {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(row ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
    l.setGravity(Gravity.CENTER_VERTICAL);
    return l;
  }

  void fill(LinearLayout parent, View v) {
    boolean row = parent.getOrientation() == LinearLayout.HORIZONTAL;
    parent.addView(v, new LinearLayout.LayoutParams(row ? 0 : -1, row ? -2 : 0, 1));
  }

  TextView label(String s, int size, int color) {
    TextView v = new TextView(this);
    v.setText(s);
    v.setTextSize(size);
    v.setTextColor(color);
    v.setGravity(Gravity.CENTER_VERTICAL);
    v.setSingleLine(true);
    v.setEllipsize(android.text.TextUtils.TruncateAt.END);
    v.setPadding(dp(8), dp(3), dp(8), dp(3));
    if (size >= 18) v.setTypeface(Typeface.DEFAULT_BOLD);
    return v;
  }

  TextView button(String s, int size, Runnable click) {
    TextView v = label(s, size, PINK);
    v.setGravity(Gravity.CENTER);
    v.setMinHeight(dp(48));
    v.setMinWidth(dp(44));
    v.setOnClickListener(
        x -> {
          Diagnostics.action = s;
          click.run();
        });
    StateListDrawable feedback = new StateListDrawable();
    feedback.addState(new int[] {android.R.attr.state_pressed}, shape(SOFT, 16));
    feedback.addState(new int[] {android.R.attr.state_focused}, shape(SOFT, 16));
    v.setBackground(feedback);
    return v;
  }

  void icon(TextView view, int kind, int color) {
    view.setText("");
    view.setPadding(dp(12), 0, dp(12), 0);
    view.setCompoundDrawables(new Glyph(kind, color, dp(24)), null, null, null);
  }

  TextView tool(String name, int kind, Runnable click) {
    TextView view = button(name, 15, click);
    view.setContentDescription(name);
    icon(view, kind, FG);
    return view;
  }

  void toast(String s) {
    Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
  }

  @Override
  public void onCreate(Bundle state) {
    super.onCreate(state);
    prefs = getSharedPreferences("library", 0);
    setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
    String theme = prefs.getString("theme", prefs.getBoolean("light", false) ? "Light" : "Dark");
    light =
        "Light".equals(theme)
            || ("System".equals(theme) && (getResources().getConfiguration().uiMode & 48) != 32);
    INK = light ? 0xfff3f4f8 : 0xff101117;
    FG = light ? 0xff131217 : 0xfffaf9ff;
    MUTED = light ? 0xff595965 : 0xffb5b7c5;
    GLASS = light ? 0xdafaf9fc : 0xd52a2734;
    SOFT = light ? 0x1f121217 : 0x25ffffff;
    CARD = light ? 0xffffffff : 0xff20222c;
    PINK = light ? 0xffc61e4d : 0xffff6785;
    GLASS = CARD;
    PINK = prefs.getInt("accent", PINK);
    frame = new Backdrop.Crop(null, null);
    FrameLayout host = new FrameLayout(this);
    host.setFitsSystemWindows(true);
    wallpaper = new Backdrop(this, frame, light);
    host.addView(wallpaper);
    LinearLayout root = box(false);
    root.setPadding(dp(14), dp(10), dp(14), dp(10));
    top = box(true);
    banner = new FrameLayout(this);
    root.addView(
        banner,
        -1,
        Math.max(
            dp(105),
            Math.min(dp(146), (getResources().getDisplayMetrics().widthPixels - dp(28)) / 3)));
    back = tool("Back", Glyph.BACK, this::onBackPressed);
    back.setVisibility(View.GONE);
    top.addView(back);
    title = label("All songs", 25, FG);
    title.setTypeface(Typeface.DEFAULT_BOLD);
    title.setMinHeight(dp(52));
    fill(top, title);
    title.setOnClickListener(v -> librarySearch.find());
    top.addView(tool("Find", Glyph.FIND, librarySearch::find));
    top.addView(circle("Settings", Glyph.GEAR, settingsScreen::menu));
    root.addView(top);
    LinearLayout summary = box(true);
    count = label("", 13, PINK);
    count.setTypeface(Typeface.DEFAULT_BOLD);
    fill(summary, count);
    sort = button("Sort by", 14, this::order);
    sort.setTextColor(FG);
    sort.setCompoundDrawablePadding(dp(8));
    sort.setCompoundDrawables(null, null, new Glyph(Glyph.SORT, FG, dp(21)), null);
    findInCollection = tool("Find in collection", Glyph.FIND, librarySearch::find);
    findInCollection.setVisibility(View.GONE);
    summary.addView(findInCollection);
    summary.addView(sort);
    root.addView(summary);
    TextView favTab = item("Favourites", Glyph.FAV, () -> switchTab(2));
    favourites = favTab;
    root.addView(favTab);
    status =
        button(
            "Reading music…",
            14,
            () -> {
              if (checkSelfPermission(permission()) != PackageManager.PERMISSION_GRANTED) {
                access();
                return;
              }
              if (tab == 4)
                input(
                    "Playlist name",
                    name -> {
                      if (!prefs.contains("list:" + name))
                        prefs.edit().putString("list:" + name, "").apply();
                      playlist = name;
                      refresh();
                    });
              else access();
            });
    root.addView(status);
    list = new ListView(this);
    list.setOverScrollMode(View.OVER_SCROLL_NEVER);
    list.setDivider(null);
    list.setAdapter(rows);
    list.setOnItemClickListener(
        (p, v, i, id) -> {
          if (i < 0 || i >= rows.getCount()) return;
          Diagnostics.action = "Open " + TABS[tab] + " item";
          if (groupsOpen()) {
            if (tab == 1) folder = groups.get(i);
            else playlist = groups.get(i);
            refresh();
            list.setSelection(0);
          } else if (audio != null) audio.select(visible, i);
          else toast("Player is starting");
        });
    list.setOnItemLongClickListener(
        (p, v, i, id) -> {
          if (!groupsOpen() && i >= 0 && i < visible.size()) trackActions.options(visible.get(i));
          return true;
        });
    FrameLayout stage = new FrameLayout(this);
    stage.addView(list);
    fill(root, stage);
    list.setOverScrollMode(View.OVER_SCROLL_NEVER);
    list.setCacheColorHint(0);
    list.setVerticalScrollBarEnabled(true);
    list.setClipToPadding(false);
    list.setPadding(0, 0, 0, dp(114));
    floats = box(false);
    floats.setClipChildren(false);
    floats.addView(circle("Focus playing song", Glyph.FOCUS, librarySearch::focusSong));
    gap(floats, 8);
    floats.addView(circle("Shuffle", Glyph.SHUFFLE, this::playRandom));
    FrameLayout.LayoutParams anchor =
        new FrameLayout.LayoutParams(dp(48), -2, Gravity.BOTTOM | Gravity.END);
    anchor.setMargins(0, 0, dp(4), dp(6));
    stage.addView(floats, anchor);
    player = box(true);
    glass(player, 34);
    player.setVisibility(View.GONE);
    player.setPadding(dp(10), dp(4), dp(6), dp(4));
    miniCover = new ImageView(this);
    round(miniCover, 9);
    player.addView(miniCover, dp(42), dp(42));
    LinearLayout details = box(false);
    mini = label("", 16, FG);
    mini.setTypeface(Typeface.create("sans-serif-medium", 0));
    miniArtist = label("", 12, MUTED);
    details.addView(mini);
    details.addView(miniArtist);
    details.setContentDescription("Open player");
    details.setOnClickListener(v -> playerScreen.openPlayer());
    miniCover.setOnClickListener(v -> playerScreen.openPlayer());
    fill(player, details);
    toggle =
        tool(
            "Play or pause",
            Glyph.PLAY,
            () -> {
              if (audio != null) audio.toggle();
            });
    player.addView(toggle);
    player.addView(
        tool(
            "Next",
            Glyph.NEXT,
            () -> {
              if (audio != null) audio.step(1, false);
            }));
    root.addView(player);
    gap(root, 8);
    LinearLayout nav = box(true);
    glass(nav, 38);
    nav.setPadding(dp(4), dp(4), dp(4), dp(4));
    for (int k : new int[] {0, 4, 1, 3}) {
      tabs[k] = button(k == 0 ? "All songs" : TABS[k], 11, () -> switchTab(k));
      tabs[k].setContentDescription(TABS[k]);
      tabs[k].setPadding(0, dp(5), 0, dp(5));
      tabs[k].setCompoundDrawablePadding(dp(3));
      fill(nav, tabs[k]);
    }
    root.addView(nav);
    host.addView(root, -1, -1);
    setContentView(host);
    colors(getWindow());
    worker.execute(
        () -> {
          try (java.io.InputStream input = Backdrop.file(this).openRead()) {
            Bitmap bmp =
                Backdrop.decode(
                    this, android.net.Uri.fromFile(new File(getFilesDir(), "wallpaper.jpg")));
            runOnUiThread(
                () -> {
                  if (!isDestroyed() && frame.source == null && bmp != null) {
                    frame = new Backdrop.Crop(bmp, prefs);
                    wallpaper.crop = frame;
                    wallpaper.invalidate();
                  }
                });
          } catch (java.io.IOException | RuntimeException | OutOfMemoryError ignored) {
          }
        });
    bound = bindService(new Intent(this, Playback.class), connection, BIND_AUTO_CREATE);
    if (state != null) {
      bannerRequest = state.getString("bannerRequest");
      lyricKey = state.getString("lyricsRequest");
      tab = state.getInt("tab");
      folder = state.getString("folder");
      playlist = state.getString("playlist");
    }
    renderList();
    access();
    Updates.schedule(this);
    openFromCard = state == null && "lite.PLAYER".equals(getIntent().getAction());
    if ("lite.UPDATE".equals(getIntent().getAction()) && state == null) updateScreen.reviewUpdate();
  }

  String permission() {
    return Build.VERSION.SDK_INT >= 33
        ? "android.permission.READ_MEDIA_AUDIO"
        : "android.permission.READ_EXTERNAL_STORAGE";
  }

  void access() {
    if (checkSelfPermission(permission()) != PackageManager.PERMISSION_GRANTED)
      requestPermissions(new String[] {permission()}, 4);
    else scan();
  }

  @Override
  public void onRequestPermissionsResult(int code, String[] names, int[] results) {
    if (code == 71) {
      wallpaper.postDelayed(alertCheck, 600);
      return;
    }
    if (code == 55) {
      Runnable run = pendingWrite;
      pendingWrite = null;
      if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED && run != null)
        run.run();
      else toast("Storage permission required for that change");
      return;
    }
    if (code == 4 && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) scan();
    else {
      status.setVisibility(View.VISIBLE);
      status.setText("Allow music access • Tap to retry");
    }
  }

  void scan() {
    if (scanning || isFinishing() || isDestroyed()) return;
    scanning = true;
    status.setVisibility(View.VISIBLE);
    status.setText("Reading music…");
    worker.execute(
        () -> {
          try {
            List<Track> found = Songs.scan(getContentResolver());
            if (Thread.currentThread().isInterrupted()) return;
            Upgrade.read(this, prefs, found);
            for (Track t : found) trackActions.readTags(t);
            runOnUiThread(
                () -> {
                  if (isDestroyed()) return;
                  scanning = false;
                  allTracks = found;
                  musicFolders.applyLibrary();
                  if (!found.isEmpty() && !prefs.contains("chosen") && !isFinishing())
                    musicFolders.folders();
                });
          } catch (RuntimeException | OutOfMemoryError e) {
            runOnUiThread(
                () -> {
                  scanning = false;
                  status.setText("Unable to scan • Tap to retry");
                });
          }
        });
  }

  interface Pick {
    void accept(int i);
  }

  interface TextInput {
    void run(String value);
  }

  @Override
  protected void onSaveInstanceState(Bundle out) {
    super.onSaveInstanceState(out);
    out.putString("bannerRequest", bannerRequest);
    out.putString("lyricsRequest", lyricKey);
    out.putInt("tab", tab);
    out.putString("folder", folder);
    out.putString("playlist", playlist);
  }

  @Override
  public void onBackPressed() {
    if (tab == 2) switchTab(4);
    else if (folder != null || playlist != null) switchTab(tab);
    else if (tab != 0) switchTab(0);
    else super.onBackPressed();
  }

  void switchTab(int k) {
    folder = null;
    showTab(k);
  }

  void showTab(int k) {
    tab = k;
    if (k != 1) folder = null;
    playlist = null;
    refresh();
    list.setSelection(0);
  }

  String shortPath(String value) {
    String name = new java.io.File(value).getName();
    return name.isEmpty() ? value : name;
  }

  void refresh() {
    visible.clear();
    groups.clear();
    if (groupsOpen()) {
      TreeSet<String> keys = new TreeSet<>();
      if (tab == 1) {
        for (Track t : songs) keys.add(t.folder);
      } else
        for (String key : prefs.getAll().keySet())
          if (key.startsWith("list:")) keys.add(key.substring(5));
      groups.addAll(keys);
    }
    Set<String> fav = prefs.getStringSet("fav", Collections.emptySet());
    if (!groupsOpen()) {
      populateTracks(fav);
      arrange();
    }
    renderList();
  }

  void populateTracks(Set<String> fav) {
    if (tab == 3 || playlist != null) {
      for (String key :
          prefs.getString(playlist == null ? "history" : "list:" + playlist, "").split(",")) {
        Track t = lookup.get(key);
        if (t != null) visible.add(t);
      }
    } else if (tab == 0) {
      Set<String> excluded = prefs.getStringSet("excluded", Collections.emptySet());
      for (Track t : songs) if (!excluded.contains(t.folder)) visible.add(t);
    } else
      for (Track t : songs)
        if (tab == 1 ? t.folder.equals(folder) : fav.contains(Songs.key(t))) visible.add(t);
  }

  TextView findInCollection;
  FrameLayout banner;
  LinearLayout top;
  String bannerRequest;

  final int[] palette = {0xff963353, 0xff46518b, 0xff10675d, 0xff79488b, 0xff9c562b};

  void renderList() {
    String heading =
        playlist != null
            ? playlist
            : folder != null ? shortPath(folder) : tab == 0 ? "All songs" : TABS[tab];
    collectionScreen.renderBanner(heading);
    title.setText(heading);
    favourites.setVisibility(tab == 4 && playlist == null ? View.VISIBLE : View.GONE);
    back.setVisibility(playlist != null || folder != null || tab == 2 ? View.VISIBLE : View.GONE);
    count.setText(
        rows.getCount()
            + (groupsOpen()
                ? (tab == 1 ? " folders" : " playlists")
                : (rows.getCount() == 1 ? " song" : " songs")));
    sort.setVisibility(groupsOpen() ? View.GONE : View.VISIBLE);
    floats.setVisibility(groupsOpen() || visible.isEmpty() ? View.GONE : View.VISIBLE);
    int[] icons = {Glyph.SONG, Glyph.FOLDER, Glyph.FAV, Glyph.CLOCK, Glyph.LIST};
    for (int i = 0; i < 5; i++) {
      if (tabs[i] == null) continue;
      boolean active = tab == i || tab == 2 && i == 4;
      tabs[i].setTextColor(active ? PINK : FG);
      tabs[i].setSelected(active);
      tabs[i].setBackground(shape(active ? SOFT : 0, 32));
      tabs[i].setCompoundDrawables(
          null, new Glyph(icons[i], active ? PINK : FG, dp(23)), null, null);
    }
    if (!scanning && checkSelfPermission(permission()) == PackageManager.PERMISSION_GRANTED) {
      boolean create = tab == 4 && playlist == null;
      status.setVisibility(rows.getCount() == 0 || create ? View.VISIBLE : View.GONE);
      status.setText(
          create
              ? "+  New playlist"
              : songs.isEmpty()
                  ? "Allow access or rescan music"
                  : tab == 2
                      ? "Long-press a song to add favourites"
                      : tab == 3
                          ? "Play a song to start your history"
                          : tab == 4
                              ? "Long-press a song to add it here"
                              : "No songs here • Rescan");
      status.setEnabled(create || songs.isEmpty() || tab < 2);
    }
    playerScreen.updatePlayer();
  }

  void ticker(TextView v, String value) {
    if (android.text.TextUtils.equals(value, v.getText())) return;
    v.setText(value);
    v.setEllipsize(android.text.TextUtils.TruncateAt.END);
  }

  boolean openFromCard;

  int hit = -1;

  void confirm(String title, String message, String positive, Runnable run) {
    LinearLayout b = box(false);
    Dialog d = sheet(title, b);
    note(b, message);
    LinearLayout buttons = box(true);
    fill(buttons, button("Cancel", 16, d::dismiss));
    fill(
        buttons,
        button(
            positive,
            16,
            () -> {
              d.dismiss();
              run.run();
            }));
    b.addView(buttons);
    d.show();
  }

  Runnable pendingWrite;

  static final class ModernFiles {
    static IntentSender delete(ContentResolver resolver, android.net.Uri uri) {
      return android.provider.MediaStore.createDeleteRequest(
              resolver, Collections.singletonList(uri))
          .getIntentSender();
    }
  }

  long deletingId;

  void playRandom() {
    if (visible.isEmpty() || audio == null) {
      toast("Select a list with songs");
      return;
    }
    audio.shuffle = true;
    audio.select(visible, audio.random.nextInt(visible.size()));
  }

  void order() {
    choose(
        "Sort by",
        new String[] {"Title", "Artist", "Duration", "Recently added"},
        i -> {
          prefs.edit().putInt("sort" + tab, i).apply();
          refresh();
          list.setSelection(0);
        });
  }

  void arrange() {
    if (groupsOpen()) return;
    int which = prefs.getInt("sort" + tab, tab == 0 || tab == 1 ? 0 : -1);
    if (which < 0) return;
    Collections.sort(
        visible,
        (a, b) -> {
          if (which == 1) return a.artist.compareToIgnoreCase(b.artist);
          if (which == 2) return Integer.compare(a.duration, b.duration);
          if (which == 3) return Long.compare(b.id, a.id);
          return a.title.compareToIgnoreCase(b.title);
        });
  }

  int blend(int color) {
    return Color.rgb(
        64 + Color.red(color) * 3 / 4,
        64 + Color.green(color) * 3 / 4,
        64 + Color.blue(color) * 3 / 4);
  }

  TextView confirm(String title, Runnable action) {
    TextView t = button(title, 15, action);
    t.setBackground(shape(PINK, 24));
    t.setTextColor(INK);
    t.setMinWidth(dp(82));
    return t;
  }

  Dialog settings;
  long opened;
  final int PURPLE = 0xffaf52de,
      BLUE = 0xff3478f6,
      RED = 0xffff375f,
      GRAY = 0xff8e8e93,
      ORANGE = 0xffff9500;

  final class Page {
    final LinearLayout host = box(false), body = box(false);
    final Dialog dialog = page(host, true);
    final ScrollView sc = new ScrollView(Library.this);

    Page(String title) {
      host.setGravity(Gravity.TOP);
      host.setPadding(dp(16), dp(8), dp(16), dp(8));
      LinearLayout h = box(true);
      h.setBackground(shape(CARD, 18));
      h.addView(tool("Back", Glyph.BACK, dialog::dismiss));
      TextView name = label(title, title.length() > 19 ? 18 : 21, FG);
      name.setTypeface(Typeface.DEFAULT_BOLD);
      name.setSingleLine(false);
      name.setMaxLines(2);
      name.setMinHeight(dp(54));
      fill(h, name);
      host.addView(h);
      sc.setVerticalScrollBarEnabled(false);
      sc.setOverScrollMode(View.OVER_SCROLL_NEVER);
      sc.addView(body);
      fill(host, sc);
      gap(body, 2);
    }

    LinearLayout block() {
      return settingsScreen.group(body);
    }

    void show() {
      gap(body, 16);
      dialog.show();
    }
  }

  void note(LinearLayout target, String text) {
    TextView t = label(text, 14, MUTED);
    t.setSingleLine(false);
    t.setLineSpacing(dp(2), 1);
    t.setPadding(dp(12), dp(9), dp(12), dp(9));
    target.addView(t);
  }

  void pageSwitch(
      LinearLayout block, String title, String key, boolean initial, Runnable callback) {
    LinearLayout line = box(true);
    line.setMinimumHeight(dp(54));
    line.setPadding(dp(6), 0, dp(14), 0);
    TextView name = label(title, 16, FG);
    name.setSingleLine(false);
    fill(line, name);
    ImageView state = new ImageView(this);
    line.addView(state, dp(48), dp(28));
    Runnable draw =
        () -> {
          boolean enabled = prefs.getBoolean(key, initial);
          state.setContentDescription(title + (enabled ? ", on" : ", off"));
          state.setBackground(shape(enabled ? PINK : SOFT, 16));
          GradientDrawable knob = shape(Color.WHITE, 13);
          knob.setSize(dp(24), dp(24));
          state.setImageDrawable(knob);
          state.setScaleType(ImageView.ScaleType.CENTER);
          state.setPadding(enabled ? dp(22) : dp(2), 0, enabled ? dp(2) : dp(22), 0);
        };
    draw.run();
    line.setOnClickListener(
        v -> {
          prefs.edit().putBoolean(key, !prefs.getBoolean(key, initial)).apply();
          draw.run();
          callback.run();
        });
    block.addView(line);
  }

  @Override
  protected void onNewIntent(Intent i) {
    super.onNewIntent(i);
    if ("lite.UPDATE".equals(i.getAction())) updateScreen.reviewUpdate();
    else if ("lite.NOTES".equals(i.getAction())) wallpaper.postDelayed(alertCheck, 500);
    else if ("lite.PLAYER".equals(i.getAction())) {
      openFromCard = true;
      playerScreen.updatePlayer();
    }
  }

  TextView heading(LinearLayout parent, String text) {
    TextView v = label(text, 17, FG);
    v.setTypeface(Typeface.DEFAULT_BOLD);
    v.setPadding(dp(13), dp(12), dp(12), dp(4));
    parent.addView(v);
    return v;
  }

  boolean reviewPending;

  List<Track> allTracks = Collections.emptyList();

  void launch(Intent i) {
    try {
      startActivity(i);
    } catch (RuntimeException e) {
      toast("No compatible app available");
    }
  }

  String span(long ms) {
    return (ms / 3600000) + " h  " + (ms / 60000 % 60) + " min  " + (ms / 1000 % 60) + " s";
  }

  void metric(LinearLayout b, String title, String value) {
    LinearLayout row = box(true);
    row.setPadding(dp(6), 0, dp(6), 0);
    row.setMinimumHeight(dp(43));
    fill(row, label(title, 14, MUTED));
    row.addView(label(value, 15, FG));
    b.addView(row);
  }

  TextView timerText;

  int level() {
    return ((android.media.AudioManager) getSystemService(AUDIO_SERVICE))
        .getStreamVolume(android.media.AudioManager.STREAM_MUSIC);
  }

  String lyricKey;
  TextView lyricView;
  Runnable lyricFollow;

  @Override
  protected void onActivityResult(int request, int result, Intent data) {
    super.onActivityResult(request, result, data);
    if (request == 57) {
      if (result == RESULT_OK && data != null && data.getData() != null)
        collectionScreen.saveBanner(bannerRequest, data.getData());
      return;
    }
    if (request == 56 && result == RESULT_OK) {
      trackActions.removed(deletingId);
      return;
    }
    if (request >= 52
        && request <= 54
        && result == RESULT_OK
        && data != null
        && data.getData() != null) {
      backupScreen.transfer(data.getData(), request);
      return;
    }
    if (request != 47 || result != RESULT_OK || data == null || data.getData() == null) return;
    android.net.Uri uri = data.getData();
    if (!"content".equals(uri.getScheme()) && !"file".equals(uri.getScheme())) {
      toast("Choose a local image");
      return;
    }
    worker.execute(
        () -> {
          try {
            Bitmap bmp = Backdrop.decode(this, uri);
            runOnUiThread(
                () -> {
                  if (!isDestroyed() && !isFinishing())
                    backgroundEditor.editImage(new Backdrop.Crop(bmp, null), true);
                });
          } catch (Exception | OutOfMemoryError e) {
            runOnUiThread(() -> toast("Cannot load that image. Try a smaller photo."));
          }
        });
  }

  SeekBar slider(int value, Pick changed) {
    return slider(value, changed, false);
  }

  SeekBar slider(int value, Pick changed, boolean media) {
    SeekBar v = new LuneraSlider(this, media ? FG : PINK, media);
    v.setMax(100);
    v.setProgress(value);
    v.setOnSeekBarChangeListener(
        new SeekBar.OnSeekBarChangeListener() {
          public void onProgressChanged(SeekBar s, int p, boolean user) {
            if (user) changed.accept(p);
          }

          public void onStartTrackingTouch(SeekBar s) {}

          public void onStopTrackingTouch(SeekBar s) {}
        });
    return v;
  }

  String time(int ms) {
    return String.format(Locale.ROOT, "%d:%02d", ms / 60000, ms / 1000 % 60);
  }

  final Runnable pulse = playerScreen::tick;

  @Override
  protected void onResume() {
    super.onResume();
    wallpaper.removeCallbacks(alertCheck);
    wallpaper.postDelayed(alertCheck, 900);
    opened = SystemClock.elapsedRealtime();
    resumed = true;
    if (lyricView != null) {
      lyricView.removeCallbacks(lyricFollow);
      lyricView.post(lyricFollow);
    }
    if (needsRefresh) {
      needsRefresh = false;
      refresh();
    } else playerScreen.updatePlayer();
  }

  @Override
  protected void onPause() {
    if (opened != 0) {
      prefs
          .edit()
          .putLong("openMs", prefs.getLong("openMs", 0) + SystemClock.elapsedRealtime() - opened)
          .apply();
      opened = 0;
    }
    wallpaper.removeCallbacks(alertCheck);
    resumed = false;
    if (lyricView != null) lyricView.removeCallbacks(lyricFollow);
    if (bar != null) bar.removeCallbacks(pulse);
    if (audio != null) audio.save();
    super.onPause();
  }

  @Override
  public void onTrimMemory(int level) {
    super.onTrimMemory(level);
    if (level >= 10) thumbs.evictAll();
  }

  @Override
  protected void onStop() {
    checkedThisVisit = false;
    super.onStop();
  }

  @Override
  protected void onDestroy() {
    for (Dialog d : new ArrayList<>(dialogs)) d.dismiss();
    if (full != null) full.dismiss();
    if (audio != null && audio.changed == listener) audio.changed = null;
    if (bound) unbindService(connection);
    images.shutdownNow();
    if (settings != null) settings.dismiss();
    worker.shutdownNow();
    super.onDestroy();
  }

  final class Rows extends BaseAdapter {
    public int getCount() {
      return groupsOpen() ? groups.size() : visible.size();
    }

    public Object getItem(int i) {
      return groupsOpen() ? groups.get(i) : visible.get(i);
    }

    public long getItemId(int i) {
      return i;
    }

    public View getView(int i, View old, ViewGroup parent) {
      LinearLayout row = (LinearLayout) old;
      if (row == null) {
        row = box(true);
        row.setMinimumHeight(dp(60));
        row.setPadding(dp(6), dp(6), 0, dp(6));
        ImageView tile = new ImageView(Library.this);
        round(tile, 10);
        row.addView(tile, dp(44), dp(44));
        LinearLayout lines = box(false);
        TextView name = label("", 16, FG);
        name.setTypeface(Typeface.create("sans-serif-medium", 0));
        lines.addView(name);
        lines.addView(label("", 13, MUTED));
        fill(row, lines);
        TextView more = tool("Song options", Glyph.MORE, () -> {});
        more.setFocusable(false);
        row.addView(more);
        TextView number = label("", 14, MUTED);
        row.addView(number);
      }
      ImageView tile = (ImageView) row.getChildAt(0);
      TextView more = (TextView) row.getChildAt(2);
      TextView number = (TextView) row.getChildAt(3);
      LinearLayout lines = (LinearLayout) row.getChildAt(1);
      lines.setPadding(dp(4), 0, 0, 0);
      TextView name = (TextView) lines.getChildAt(0), sub = (TextView) lines.getChildAt(1);
      boolean group = groupsOpen();
      Track t = group ? null : visible.get(i);
      boolean selected =
          t != null && audio != null && audio.current() != null && audio.current().id == t.id;
      row.setBackground(
          shape(
              i == hit
                  ? (PINK & 0xffffff) | 0x55000000
                  : selected ? (light ? 0x26000000 : 0x32ffffff) : group ? GLASS : 0,
              16));
      name.setText(group ? shortPath(groups.get(i)) : t.title);
      sub.setText(
          group
              ? (tab == 1 ? groups.get(i) : "Playlist")
              : t.artist + (t.duration > 0 ? "  ·  " + time(t.duration) : ""));
      more.setVisibility(group ? View.GONE : View.VISIBLE);
      number.setVisibility(group && tab == 1 ? View.VISIBLE : View.GONE);
      more.setOnClickListener(
          v -> {
            if (t != null) trackActions.options(t);
          });
      tile.setForeground(null);
      tile.setPadding(0, 0, 0, 0);
      if (group) {
        tile.setTag(null);
        tile.setPadding(dp(8), dp(8), dp(8), dp(8));
        tile.setImageDrawable(new Glyph(tab == 1 ? Glyph.FOLDER : Glyph.LIST, FG, dp(24)));
        if (tab == 1) number.setText(String.valueOf(totals.get(groups.get(i))));
      } else {
        imageLoader.thumb(tile, t);
        if (selected) {
          android.graphics.drawable.InsetDrawable mark =
              new android.graphics.drawable.InsetDrawable(
                  new Glyph(audio.playing ? Glyph.EQUAL : Glyph.PLAY, 0xffffffff, dp(22)), dp(10));
          tile.setForeground(
              new android.graphics.drawable.LayerDrawable(
                  new Drawable[] {new ColorDrawable(0x77000000), mark}));
        }
      }
      return row;
    }
  }
}
