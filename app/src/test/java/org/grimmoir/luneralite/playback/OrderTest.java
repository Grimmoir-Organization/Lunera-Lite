package org.grimmoir.luneralite.playback;

import java.util.Random;

public class OrderTest {
  public static void main(String[] args) {
    Random r = new Random(23);
    assert Order.next(0, 0, 1, false, 0, false, r) == -1;
    assert Order.next(2, 3, 1, false, 0, true, r) == -1;
    assert Order.next(2, 3, 1, false, 1, true, r) == 0;
    assert Order.next(1, 3, 1, false, 2, true, r) == 1;
    assert Order.next(0, 3, -1, false, 0, false, r) == 2;
    assert Order.next(2, 3, 1, false, 0, false, r) == 0;
    assert Order.next(0, 1, 1, true, 0, true, r) == -1;
    for (int n = 2; n < 102; n++)
      for (int i = 0; i < n; i++) {
        int k = Order.next(i, n, 1, true, 1, true, r);
        assert k >= 0 && k < n && k != i;
      }
    System.out.println("Queue checks passed");
  }
}
