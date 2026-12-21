package org.grimmoir.luneralite;

import static org.grimmoir.luneralite.data.Songs.Track;

import android.app.*;
import android.content.*;
import android.media.*;
import android.media.session.*;
import android.os.*;
import android.widget.Toast;
import java.util.*;
import org.grimmoir.luneralite.analytics.Listening;
import org.grimmoir.luneralite.data.Songs;
import org.grimmoir.luneralite.playback.Order;

public final class Playback extends Service {
  final class Link extends Binder {
    Playback get() {
      return Playback.this;
    }
  }

  final Handler clock = new Handler(Looper.getMainLooper());
  final Random random = new Random();
  List<Track> queue = Collections.emptyList();
  int index, repeat;
  boolean shuffle, playing, ready, resumeOnGain;
  Runnable changed;
  SharedPreferences prefs;
  AudioDeviceInfo preferred;

  boolean route(AudioDeviceInfo device) {
    if (Build.VERSION.SDK_INT < 28) return false;
    try {
      if (player != null && !player.setPreferredDevice(device)) return false;
      preferred = device;
      return true;
    } catch (RuntimeException ex) {
      return false;
    }
  }

  MediaPlayer player;
  AudioManager audio;
  MediaSession session;
  final Runnable timeout = this::expireTimer;
  final Runnable idle =
      () -> {
        if (!playing && !resumeOnGain && this.timerUntil == 0 && !this.afterTrack) stopAudio();
      };
  final BroadcastReceiver unplug =
      new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
          if (prefs.getBoolean("unplug", true)) pause(false);
        }
      };
  final AudioManager.OnAudioFocusChangeListener focus =
      value -> {
        if (value == AudioManager.AUDIOFOCUS_GAIN) {
          if (resumeOnGain) play();
        } else if (value == AudioManager.AUDIOFOCUS_LOSS) pause(false);
        else if (playing) pause(true);
      };

  @Override
  public IBinder onBind(Intent i) {
    return new Link();
  }

  @Override
  public void onCreate() {
    super.onCreate();
    prefs = getSharedPreferences("library", 0);
    if (prefs.getBoolean("rememberModes", true)) {
      shuffle = prefs.getBoolean("lastShuffle", false);
      repeat = prefs.getInt("lastRepeat", 0);
    }
    audio = (AudioManager) getSystemService(AUDIO_SERVICE);
    getContentResolver()
        .registerContentObserver(android.provider.Settings.System.CONTENT_URI, true, muteWatcher);
    session = new MediaSession(this, "Lunera Lite");
    if (Build.VERSION.SDK_INT < 26) {
      session.setFlags(
          MediaSession.FLAG_HANDLES_MEDIA_BUTTONS | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
    }
    session.setCallback(
        new MediaSession.Callback() {
          public void onPlay() {
            play();
          }

          public void onPause() {
            pause(false);
          }

          public void onSkipToNext() {
            step(1, false);
          }

          public void onSkipToPrevious() {
            step(-1, false);
          }

          public void onSeekTo(long ms) {
            seek((int) ms);
          }

          public void onStop() {
            stopAudio();
          }
        });
    IntentFilter f = new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
    if (Build.VERSION.SDK_INT >= 33) registerReceiver(unplug, f, Context.RECEIVER_EXPORTED);
    else registerReceiver(unplug, f);
  }

  @Override
  public int onStartCommand(Intent i, int flags, int id) {
    String action = i == null ? null : i.getAction();
    if (current() == null) {
      stopSelf();
      return START_NOT_STICKY;
    }
    if ("toggle".equals(action)) toggle();
    if ("next".equals(action)) step(1, false);
    if ("previous".equals(action)) step(-1, false);
    if ("stop".equals(action)) stopAudio();
    return START_NOT_STICKY;
  }

  Track current() {
    return queue.isEmpty() ? null : queue.get(index);
  }

  int position() {
    if (!ready || player == null) return 0;
    try {
      return Math.max(0, player.getCurrentPosition());
    } catch (IllegalStateException e) {
      return 0;
    }
  }

  int duration() {
    if (!ready || player == null) return 0;
    try {
      return Math.max(0, player.getDuration());
    } catch (IllegalStateException e) {
      return 0;
    }
  }

  void seek(int ms) {
    if (!ready || player == null) return;
    try {
      player.seekTo(Math.max(0, ms));
    } catch (IllegalStateException e) {
      fail("Track unavailable. Choose another song.");
    }
  }

  void update() {
    if (changed != null) changed.run();
  }

  final android.database.ContentObserver muteWatcher =
      new android.database.ContentObserver(clock) {
        @Override
        public void onChange(boolean self) {
          if (playing
              && prefs.getBoolean("pauseMuted", false)
              && audio.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) pause(false);
        }
      };

  void saveModes() {
    SharedPreferences.Editor e = prefs.edit();
    if (prefs.getBoolean("rememberModes", true))
      e.putBoolean("lastShuffle", shuffle).putInt("lastRepeat", repeat);
    else e.remove("lastShuffle").remove("lastRepeat");
    e.apply();
  }

  void saveQueue() {
    SharedPreferences.Editor e = prefs.edit();
    if (!prefs.getBoolean("rememberQueue", true) || queue.isEmpty()) e.remove("lastQueue");
    else {
      StringBuilder ids = new StringBuilder();
      for (Track t : queue) {
        if (ids.length() > 0) ids.append(',');
        ids.append(t.id);
      }
      e.putString("lastQueue", ids.toString()).putInt("lastIndex", index);
    }
    e.apply();
  }

  void select(List<Track> tracks, int at) {
    if (at < 0 || at >= tracks.size()) return;
    queue = new ArrayList<>(tracks);
    index = at;
    saveQueue();
    saveModes();
    load(0);
  }

  void restore(List<Track> songs) {
    if (current() != null || songs.isEmpty() || !prefs.getBoolean("rememberQueue", true)) return;
    long id = prefs.getLong("last", -1);
    String saved = prefs.getString("lastQueue", "");
    if (!saved.isEmpty()) {
      Map<String, Track> byId = new HashMap<>();
      for (Track t : songs) byId.put(Songs.key(t), t);
      List<Track> restored = new ArrayList<>();
      int cursor = prefs.getInt("lastIndex", -1), found = -1, at = 0;
      for (String key : saved.split(",")) {
        Track t = byId.get(key);
        if (t != null) {
          if (t.id == id && (found < 0 || at == cursor)) found = restored.size();
          restored.add(t);
        }
        at++;
      }
      if (found >= 0) {
        queue = restored;
        index = found;
        update();
        return;
      }
    }
    for (int i = 0; i < songs.size(); i++)
      if (songs.get(i).id == id) {
        queue = songs;
        index = i;
        update();
        break;
      }
  }

  void step(int direction, boolean completed) {
    if (completed && timerUntil > 0 && timerUntil <= SystemClock.elapsedRealtime()) {
      afterTrack = true;
    }
    if (completed && (afterTrack || prefs.getBoolean("stopEach", false))) {
      stopAudio();
      prefs.edit().putInt("position", 0).apply();
      return;
    }
    int next = Order.next(index, queue.size(), direction, shuffle, repeat, completed, random);
    if (next < 0) {
      stopAudio();
      prefs.edit().putInt("position", 0).apply();
      return;
    }
    index = next;
    load(0);
  }

  void toggle() {
    if (playing || (player != null && !ready)) pause(false);
    else play();
  }

  void play() {
    if (timerUntil > 0 && timerUntil <= SystemClock.elapsedRealtime()) {
      expireTimer();
      if (!afterTrack) return;
    }
    if (current() == null || playing) return;
    if (player == null) {
      load(
          prefs.getBoolean("resume", true) && prefs.getLong("last", -1) == current().id
              ? prefs.getInt("position", 0)
              : 0);
      return;
    }
    if (!ready) return;
    resumeOnGain = false;
    try {
      startService(new Intent(this, Playback.class));
      session.setActive(true);
      playing = true;
      publish();
      if (audio.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
          != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
        fail("Audio is in use. Try again.");
        return;
      }
      player.start();
      startedAt = SystemClock.elapsedRealtime();
      float rate = prefs.getFloat("speed", 1), tone = prefs.getFloat("pitch", 1);
      if (rate != 1 || tone != 1 || rateChanged) tempo(rate, tone);
      if (prefs.getBoolean("eq", false)) attachEq();
      clock.removeCallbacks(idle);
      String key = Songs.key(current());
      String[] previous = prefs.getString("history", "").split(",");
      StringBuilder history = new StringBuilder(key);
      int count = 1;
      for (String item : previous)
        if (!item.isEmpty() && !item.equals(key) && count++ < 200) history.append(',').append(item);
      prefs.edit().putString("history", history.toString()).apply();
      save();
      update();
    } catch (RuntimeException e) {
      fail("Playback interrupted. Tap play to retry.");
    }
  }

  void load(int offset) {
    clock.removeCallbacks(idle);
    releasePlayer();
    resumeOnGain = false;
    try {
      MediaPlayer p = player = new MediaPlayer();
      if (preferred != null && !route(preferred)) preferred = null;
      p.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
      p.setAudioAttributes(
          new AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
              .build());
      p.setOnErrorListener(
          (mp, what, extra) -> {
            if (mp == player) fail("Cannot decode this track.");
            return true;
          });
      p.setOnCompletionListener(
          mp -> {
            if (mp == player) step(1, true);
          });
      p.setOnPreparedListener(
          mp -> {
            if (mp != player) return;
            ready = true;
            if (offset > 0 && offset < duration()) seek(offset);
            play();
          });
      p.setDataSource(this, current().uri());
      p.prepareAsync();
      update();
    } catch (Exception e) {
      fail("Cannot open track. Check audio access and rescan.");
    }
  }

  void fail(String message) {
    Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    stopAudio();
  }

  void save() {
    if (ready)
      prefs
          .edit()
          .putLong("last", current().id)
          .putInt("lastIndex", index)
          .putInt("position", position())
          .apply();
  }

  void pause(boolean transientLoss) {
    resumeOnGain = transientLoss && playing;
    if (!ready) {
      if (player != null) stopAudio();
      return;
    }
    if (playing) {
      try {
        player.pause();
      } catch (IllegalStateException e) {
        stopAudio();
        return;
      }
      record();
      playing = false;
      save();
    }
    if (!resumeOnGain) audio.abandonAudioFocus(focus);
    try {
      publish();
    } catch (RuntimeException e) {
      stopAudio();
      return;
    }
    stopForeground(false);

    clock.removeCallbacks(idle);
    clock.postDelayed(idle, 60000);
    update();
  }

  long startedAt, timerUntil;
  boolean afterTrack;
  android.media.audiofx.Equalizer eq;

  long listened() {
    return prefs.getLong("listenMs", 0)
        + (startedAt == 0 ? 0 : SystemClock.elapsedRealtime() - startedAt);
  }

  void record() {
    if (startedAt != 0) {
      long elapsed = SystemClock.elapsedRealtime() - startedAt;
      startedAt = 0;
      SharedPreferences.Editor e =
          prefs.edit().putLong("listenMs", prefs.getLong("listenMs", 0) + elapsed);
      Listening.split(prefs, e, elapsed, null);
      e.apply();
    }
  }

  boolean attachEq() {
    if (!ready || player == null) return false;
    if (eq != null) return true;
    try {
      eq = new android.media.audiofx.Equalizer(0, player.getAudioSessionId());
      for (short b = 0; b < eq.getNumberOfBands(); b++) {
        short[] range = eq.getBandLevelRange();
        int level = Math.max(range[0], Math.min(range[1], prefs.getInt("band" + b, 0)));
        eq.setBandLevel(b, (short) level);
      }
      eq.setEnabled(prefs.getBoolean("eq", false));
      return true;
    } catch (RuntimeException e) {
      dropEq();
      return false;
    }
  }

  void dropEq() {
    if (eq != null) {
      eq.release();
      eq = null;
    }
  }

  boolean rateChanged;

  void tempo(float speed, float pitch) {
    if (playing && ready) {
      try {
        player.setPlaybackParams(new PlaybackParams().setSpeed(speed).setPitch(pitch));
        rateChanged = speed != 1 || pitch != 1;
      } catch (RuntimeException e) {
        Toast.makeText(this, "Playback rate unsupported by this decoder", Toast.LENGTH_SHORT)
            .show();
        speed = 1;
        pitch = 1;
      }
    }
    prefs.edit().putFloat("speed", speed).putFloat("pitch", pitch).apply();
  }

  int timerMinutes = 30;
  boolean finishSong;

  void expireTimer() {
    if (timerUntil == 0) return;
    long remaining = timerUntil - SystemClock.elapsedRealtime();
    if (remaining > 0) {
      clock.postDelayed(timeout, remaining);
      return;
    }
    timerUntil = 0;
    if (finishSong && player != null) {
      afterTrack = true;
      update();
    } else {
      pause(false);
      update();
    }
  }

  void timer(int minutes, boolean finish) {
    if (minutes > 0) {
      if ((timerUntil > 0 || afterTrack) && timerMinutes == minutes && finishSong == finish) return;
      timerMinutes = minutes;
      finishSong = finish;
    }
    afterTrack = false;
    timerUntil = minutes > 0 ? SystemClock.elapsedRealtime() + minutes * 60000L : 0;
    clock.removeCallbacks(timeout);
    if (minutes > 0) clock.postDelayed(timeout, minutes * 60000L);
    else if (!playing && player != null) {
      clock.removeCallbacks(idle);
      clock.postDelayed(idle, 60000);
    }
    update();
  }

  void releasePlayer() {
    record();
    dropEq();
    rateChanged = false;
    MediaPlayer previous = player;
    player = null;
    ready = playing = false;
    if (previous != null) previous.release();
  }

  final NowCard card = new NowCard(this);

  void clearAudio() {
    card.clear();
    timerUntil = 0;
    afterTrack = false;
    clock.removeCallbacksAndMessages(null);
    resumeOnGain = false;
    audio.abandonAudioFocus(focus);
    releasePlayer();
    session.setActive(false);
    stopForeground(true);
    ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).cancel(7);
  }

  void stopAudio() {
    save();
    clearAudio();
    stopSelf();
    update();
  }

  PendingIntent command(String action) {
    return PendingIntent.getService(
        this, 0, new Intent(this, Playback.class).setAction(action), PendingIntent.FLAG_IMMUTABLE);
  }

  void publish() {
    Track t = current();
    android.graphics.Bitmap cover = card.artwork(t);
    session.setMetadata(
        new MediaMetadata.Builder()
            .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, cover)
            .putString(MediaMetadata.METADATA_KEY_TITLE, t.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, t.artist)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, duration())
            .build());
    session.setPlaybackState(
        new PlaybackState.Builder()
            .setActions(
                PlaybackState.ACTION_PLAY_PAUSE
                    | PlaybackState.ACTION_PLAY
                    | PlaybackState.ACTION_PAUSE
                    | PlaybackState.ACTION_SKIP_TO_NEXT
                    | PlaybackState.ACTION_SKIP_TO_PREVIOUS
                    | PlaybackState.ACTION_SEEK_TO
                    | PlaybackState.ACTION_STOP)
            .setState(
                playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED,
                position(),
                playing ? 1 : 0)
            .build());
    NotificationManager nm = ((NotificationManager) getSystemService(NOTIFICATION_SERVICE));
    Notification.Builder b;
    if (Build.VERSION.SDK_INT >= 26) b = Channels.builder(this, nm);
    else b = new Notification.Builder(this);
    Notification n =
        b.setSmallIcon(R.drawable.ic_status)
            .setLargeIcon(cover)
            .setColor(0xffc8103d)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setContentTitle(t.title)
            .setContentText(t.artist)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(card.open())
            .setDeleteIntent(command("stop"))
            .addAction(android.R.drawable.ic_media_previous, "Previous", command("previous"))
            .addAction(
                playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
                playing ? "Pause" : "Play",
                command("toggle"))
            .addAction(android.R.drawable.ic_media_next, "Next", command("next"))
            .setStyle(
                new Notification.MediaStyle()
                    .setMediaSession(session.getSessionToken())
                    .setShowActionsInCompactView(0, 1, 2))
            .build();
    if (Build.VERSION.SDK_INT < 31) {
      n.contentView = card.layout(t, cover, false);
      n.bigContentView = card.layout(t, cover, true);
    }
    if (playing) {
      startForeground(7, n);
    } else nm.notify(7, n);
  }

  static final class Channels {
    static Notification.Builder builder(Service s, NotificationManager nm) {
      nm.createNotificationChannel(
          new NotificationChannel("audio", "Playback", NotificationManager.IMPORTANCE_LOW));
      return new Notification.Builder(s, "audio");
    }
  }

  @Override
  public void onDestroy() {
    getContentResolver().unregisterContentObserver(muteWatcher);
    save();
    clearAudio();
    card.covers.shutdownNow();
    unregisterReceiver(unplug);
    session.release();
    super.onDestroy();
  }
}
