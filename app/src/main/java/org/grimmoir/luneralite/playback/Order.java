package org.grimmoir.luneralite.playback;

import java.util.Random;

public final class Order {
  public static int next(
      int index,
      int size,
      int direction,
      boolean shuffle,
      int repeat,
      boolean completed,
      Random random) {
    if (size == 0) return -1;
    if (completed && repeat == 2) return index;
    if (shuffle && size > 1) return (index + 1 + random.nextInt(size - 1)) % size;
    if (completed && index == size - 1 && repeat == 0) return -1;
    return (index + direction + size) % size;
  }
}
