package org.grimmoir.luneralite.lyrics;

import java.util.*;
import java.util.regex.*;

public final class LyricLines {
  private static final Pattern TIME =
      Pattern.compile("\\[(\\d{1,3}):([0-5]\\d)(?:[.:](\\d{1,3}))?\\]");
  public final TreeMap<Integer, Integer> offsets = new TreeMap<>();
  public final String text;

  public LyricLines(String source) {
    TreeMap<Integer, String> lines = new TreeMap<>();
    for (String row : source.split("\\r?\\n")) {
      Matcher m = TIME.matcher(row);
      if (!m.find()) continue;
      String words = m.replaceAll("").trim();
      if (words.isEmpty()) continue;
      m.reset();
      while (m.find() && lines.size() < 4000) {
        String part = m.group(3);
        int ms = part == null ? 0 : Integer.parseInt((part + "000").substring(0, 3));
        lines.put(
            Integer.parseInt(m.group(1)) * 60000 + Integer.parseInt(m.group(2)) * 1000 + ms, words);
      }
    }
    StringBuilder joined = new StringBuilder();
    for (Map.Entry<Integer, String> entry : lines.entrySet()) {
      if (joined.length() + entry.getValue().length() > 131072) break;
      offsets.put(entry.getKey(), joined.length());
      joined.append(entry.getValue()).append('\n');
    }
    text = offsets.isEmpty() ? source : joined.toString();
  }

  public int lineAt(int ms) {
    Map.Entry<Integer, Integer> row = offsets.floorEntry(ms);
    return row == null ? -1 : row.getValue();
  }
}
