#!/usr/bin/env bash
# Pass two compact APKs. Build codes below are test fixture identifiers.
set -euo pipefail
root=$(cd "$(dirname "$0")/.." && pwd)
old=$(realpath "$1")
new=$(realpath "$2")
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
cd "$out"
pkg=org/grimmoir/luneralite
python3 "$root/scripts/make_patch.py" 24 "$old" 25 "$new"
javac -d . "$root/app/src/main/java/$pkg/ApkPatch.java" "$root/app/src/test/java/$pkg/ApkPatchTest.java"
java -cp . org.grimmoir.luneralite.ApkPatchTest "$old" "$new" Lunera-Lite-24-25.ldp rebuilt.apk
