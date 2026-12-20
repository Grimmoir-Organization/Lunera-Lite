#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
pkg=org/grimmoir/luneralite
javac -d "$out" app/src/main/java/$pkg/{playback/Order,lyrics/LyricLines}.java \
  app/src/test/java/$pkg/{playback/OrderTest,lyrics/LyricLinesTest}.java
java -ea -cp "$out" org.grimmoir.luneralite.playback.OrderTest
java -ea -cp "$out" org.grimmoir.luneralite.lyrics.LyricLinesTest
