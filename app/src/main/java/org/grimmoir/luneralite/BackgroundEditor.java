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
import org.grimmoir.luneralite.ui.appearance.Backdrop;
import org.grimmoir.luneralite.ui.components.Glyph;

final class BackgroundEditor {
  private final Library host;

  BackgroundEditor(Library host) {
    this.host = host;
  }

  void backgroundOptions() {
    LinearLayout body = host.box(false);
    ChoiceMenu menu = new ChoiceMenu(host, "Appearance", 260);
    Dialog d = menu.actions(body);
    body.addView(
        host.item(
            "Custom image background",
            Glyph.IMAGE,
            () -> {
              d.dismiss();
              Intent intent =
                  new Intent(Intent.ACTION_OPEN_DOCUMENT)
                      .setType("image/*")
                      .addCategory(Intent.CATEGORY_OPENABLE);
              try {
                host.startActivityForResult(intent, 47);
              } catch (ActivityNotFoundException e) {
                try {
                  host.startActivityForResult(
                      new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), 47);
                } catch (ActivityNotFoundException unavailable) {
                  host.toast("No local image picker available");
                }
              }
            }));
    if (host.frame.source != null) {
      body.addView(
          host.item(
              "Edit background",
              Glyph.SORT,
              () -> {
                d.dismiss();
                editImage(new Backdrop.Crop(host.frame.source, host.prefs), false);
              }));
      body.addView(
          host.item(
              "Reset background",
              Glyph.CLOSE,
              () -> {
                d.dismiss();
                host.settings.dismiss();
                Backdrop.file(host).delete();
                host.frame = new Backdrop.Crop(null, null);
                host.wallpaper.crop = host.frame;
                host.wallpaper.invalidate();
              }));
    }
    menu.openNearTop();
  }

  void adjustment(LinearLayout panel, String name, int value, Pick action) {
    LinearLayout row = host.box(true);
    row.addView(host.label(name, 14, host.FG), host.dp(82), host.dp(44));
    host.fill(row, host.slider(value, action));
    panel.addView(row);
  }

  void editImage(Backdrop.Crop crop, boolean fresh) {
    Dialog d = new Dialog(host, android.R.style.Theme_Material_NoActionBar);
    host.dialogs.add(d);
    host.colors(d.getWindow());
    FrameLayout preview = new FrameLayout(host);
    preview.setFitsSystemWindows(true);
    Backdrop pic = new Backdrop(host, crop, host.light);
    pic.editable = true;
    preview.addView(pic);
    LinearLayout toolbar = host.box(true);
    toolbar.setBackground(host.shape(host.CARD, 20));
    toolbar.setPadding(host.dp(4), host.dp(4), host.dp(4), host.dp(4));
    toolbar.addView(host.button("Cancel", 15, d::dismiss));
    TextView caption = host.label("Wallpaper", 17, host.FG);
    caption.setGravity(Gravity.CENTER);
    caption.setTypeface(Typeface.DEFAULT_BOLD);
    host.fill(toolbar, caption);
    TextView save = host.confirm("Apply", () -> {});
    toolbar.addView(save);
    FrameLayout.LayoutParams head = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
    head.setMargins(host.dp(10), host.dp(10), host.dp(10), 0);
    preview.addView(toolbar, head);
    LinearLayout controls = host.box(false);
    controls.setBackground(host.shape(host.CARD, 22));
    controls.setPadding(host.dp(12), host.dp(8), host.dp(12), host.dp(10));
    TextView hint = host.label("Pinch to zoom   ·   Drag to position", 13, host.MUTED);
    hint.setGravity(Gravity.CENTER);
    controls.addView(hint);
    LinearLayout buttons = host.box(true);
    SeekBar zoom =
        host.slider(
            0,
            x -> {
              crop.zoom = 1 + x / 50f;
              pic.invalidate();
            });
    SeekBar dim =
        host.slider(
            crop.dim,
            x -> {
              crop.dim = x;
              pic.invalidate();
            });
    dim.setMax(90);
    zoom.setContentDescription("Zoom");
    dim.setContentDescription("Dim");
    pic.onZoom = () -> zoom.setProgress(Math.round((crop.zoom - 1) * 50));
    pic.onZoom.run();
    for (SeekBar slider : new SeekBar[] {zoom, dim}) {
      LinearLayout row = host.box(true);
      row.addView(
          host.label(slider.getContentDescription().toString(), 14, host.FG),
          host.dp(64),
          host.dp(40));
      host.fill(row, slider);
      controls.addView(row);
    }
    host.fill(
        buttons,
        host.playerScreen.option(
            "Rotate",
            Glyph.ROTATE,
            () -> {
              crop.turns = (crop.turns + 1) % 4;
              float x = crop.x;
              crop.x = 1 - crop.y;
              crop.y = x;
              pic.invalidate();
            }));
    host.fill(
        buttons,
        host.playerScreen.option(
            "Flip",
            Glyph.FLIP,
            () -> {
              crop.flip = !crop.flip;
              crop.x = 1 - crop.x;
              pic.invalidate();
            }));
    host.fill(
        buttons,
        host.playerScreen.option(
            "Reset",
            Glyph.UPDATE,
            () -> {
              crop.zoom = 1;
              crop.x = crop.y = .5f;
              crop.dim = 40;
              crop.turns = 0;
              crop.flip = false;
              dim.setProgress(40);
              pic.onZoom.run();
              pic.invalidate();
            }));
    host.fill(
        buttons,
        host.playerScreen.option(
            "Preview",
            Glyph.IMAGE,
            () -> {
              toolbar.setVisibility(View.GONE);
              controls.setVisibility(View.GONE);
              pic.editable = false;
              host.toast("Tap to return to editing");
            }));
    pic.setOnClickListener(
        v -> {
          toolbar.setVisibility(View.VISIBLE);
          controls.setVisibility(View.VISIBLE);
          pic.editable = true;
        });
    controls.addView(buttons);
    save.setOnClickListener(
        v -> {
          save.setEnabled(false);
          d.setCancelable(false);
          Runnable apply =
              () -> {
                crop.save(host.prefs);
                if (host.isDestroyed()) return;
                d.dismiss();
                if (host.settings != null) host.settings.dismiss();
                host.frame = crop;
                host.wallpaper.crop = crop;
                host.wallpaper.invalidate();
              };
          if (!fresh) {
            apply.run();
            return;
          }
          host.worker.execute(
              () -> {
                try {
                  Backdrop.store(host, crop.source);
                  host.runOnUiThread(apply);
                } catch (Exception e) {
                  host.runOnUiThread(
                      () -> {
                        save.setEnabled(true);
                        d.setCancelable(true);
                        host.toast("Unable to save background");
                      });
                }
              });
        });
    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
    lp.setMargins(host.dp(12), 0, host.dp(12), host.dp(12));
    preview.addView(controls, lp);
    d.setContentView(preview);
    d.show();
  }
}
