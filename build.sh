#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
tools="$ANDROID_HOME/build-tools/36.0.0"
sdk="$ANDROID_HOME/platforms/android-36/android.jar"
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
mkdir "$out/classes" "$out/gen"
"$tools/aapt2" compile --dir res -o "$out/res.zip"
"$tools/aapt2" link -I "$sdk" --manifest AndroidManifest.xml --java "$out/gen" -o "$out/base.apk" "$out/res.zip"
javac -g:lines,source -encoding UTF-8 -source 8 -target 8 -bootclasspath "$sdk:$tools/core-lambda-stubs.jar" -d "$out/classes" $(find src "$out/gen" -name '*.java')
jar cf "$out/code.jar" -C "$out/classes" .
"$tools/d8" --min-api 23 --lib "$sdk" --output "$out" "$out/code.jar"
(cd "$out" && zip -q base.apk classes.dex)
mkdir -p build
"$tools/zipalign" -f 4 "$out/base.apk" build/unsigned.apk
if [ -n "${LITE_STORE:-}" ]; then
 apk=build/Lunera-Lite-1.0.1.apk
 "$tools/apksigner" sign --ks "$LITE_STORE" --ks-pass "file:$LITE_PASS_FILE" --v1-signing-enabled true --v2-signing-enabled true --out "$apk" build/unsigned.apk
 "$tools/apksigner" verify --min-sdk-version 23 --verbose --print-certs "$apk"
fi
