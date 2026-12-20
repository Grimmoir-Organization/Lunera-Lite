package org.grimmoir.luneralite;

import android.app.Application;
import android.os.Build;
import java.io.*;

public final class Diagnostics extends Application {
  static volatile String action = "Launch";
  static final String FILE = "failure.log";

  @Override
  public void onCreate() {
    super.onCreate();
    Thread.UncaughtExceptionHandler system = Thread.getDefaultUncaughtExceptionHandler();
    Thread.setDefaultUncaughtExceptionHandler(
        (thread, error) -> {
          Throwable original = error;
          try (PrintWriter out = new PrintWriter(openFileOutput(FILE, MODE_PRIVATE))) {
            out.println(
                "Lunera Lite " + BuildConfig.VERSION_NAME + " (build " + BuildConfig.VERSION_CODE + ") / API "
                    + Build.VERSION.SDK_INT
                    + " / "
                    + Build.MODEL);
            out.println("Last action: " + action);
            for (int depth = 0; error != null && depth < 5; depth++, error = error.getCause()) {
              out.println(error.getClass().getName());
              int i = 0;
              for (StackTraceElement frame : error.getStackTrace()) {
                if (i++ < 6 || frame.getClassName().startsWith("org.grimmoir.")) out.println(frame);
              }
            }
          } catch (Throwable ignored) {
          } finally {
            system.uncaughtException(thread, original);
          }
        });
  }
}
