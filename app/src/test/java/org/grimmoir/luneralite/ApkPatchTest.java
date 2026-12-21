package org.grimmoir.luneralite;

import java.io.*;
import java.nio.file.Files;
import java.util.Arrays;

public final class ApkPatchTest {
  public static void main(String[] args) throws Exception {
    File base = new File(args[0]), output = new File(args[3]);
    byte[] target = Files.readAllBytes(new File(args[1]).toPath());
    byte[] patch = Files.readAllBytes(new File(args[2]).toPath());
    String digest = ApkPatch.digest(target);
    ApkPatch.apply(base, patch, 24, 25, output, target.length, digest);
    if (!Arrays.equals(target, Files.readAllBytes(output.toPath()))) throw new AssertionError();
    for (int test = 0; test < 5; test++) {
      try {
        ApkPatch.apply(test == 0 ? new File(args[1]) : base,
            test == 1 ? Arrays.copyOf(patch, patch.length / 2) : patch,
            test == 2 ? 23 : 24, test == 3 ? 26 : 25, output,
            target.length, test == 4 ? "wrong" : digest);
        throw new AssertionError("Accepted invalid case " + test);
      } catch (IOException expected) {
        // Wrong base, truncation, wrong build pair or incorrect target digest.
      }
    }
    System.out.println("Exact APK reconstruction and all five rejection checks passed");
  }
}
