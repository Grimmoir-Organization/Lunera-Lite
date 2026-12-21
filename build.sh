#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set ANDROID_HOME to your Android SDK directory}"
tools="$ANDROID_HOME/build-tools/36.0.0"
sdk="$ANDROID_HOME/platforms/android-36/android.jar"
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
main=app/src/main
prop() { sed -n "s/^$1=//p" gradle.properties; }
id=$(prop liteId)
version=$(prop liteName)
code=$(prop liteCode)
# Resolve the same application ID and SDK metadata as the Android Gradle plugin.
sed -e "1s|>$| package=\"$id\" android:versionCode=\"$code\" android:versionName=\"$version\">\n <uses-sdk android:minSdkVersion=\"23\" android:targetSdkVersion=\"36\"/>|" \
    -e 's/${applicationId}/'"$id"'/g' "$main/AndroidManifest.xml" > "$out/AndroidManifest.xml"
mkdir "$out/classes" "$out/gen"
# Supply the version constants that Android Studio generates automatically.
cat > "$out/gen/BuildConfig.java" <<JAVA
package org.grimmoir.luneralite;
public final class BuildConfig {
    public static final String VERSION_NAME = "$version";
    public static final int VERSION_CODE = $code;
}
JAVA
"$tools/aapt2" compile --dir "$main/res" -o "$out/res.zip"
"$tools/aapt2" link -I "$sdk" --manifest "$out/AndroidManifest.xml" --custom-package org.grimmoir.luneralite --java "$out/gen" -o "$out/base.apk" "$out/res.zip"
javac -g:lines,source -encoding UTF-8 -source 8 -target 8 -bootclasspath "$sdk:$tools/core-lambda-stubs.jar" -d "$out/classes" $(find "$main/java" "$out/gen" -name '*.java')
jar cf "$out/code.jar" -C "$out/classes" .
"$tools/d8" --min-api 23 --lib "$sdk" --output "$out" "$out/code.jar"
# Use raw DEFLATE level 6 so Lite can reproduce the signed DEX entry on Android.
python3 - "$out" <<'PYZIP'
import pathlib, sys, zipfile
root = pathlib.Path(sys.argv[1])
with zipfile.ZipFile(root / 'base.apk', 'a') as apk:
    apk.writestr(zipfile.ZipInfo('classes.dex'), (root / 'classes.dex').read_bytes(),
                 compress_type=zipfile.ZIP_DEFLATED, compresslevel=6)
PYZIP
mkdir -p build
"$tools/zipalign" -f 4 "$out/base.apk" build/unsigned.apk
if [ -n "${LITE_STORE:-}" ]; then
 apk=build/Lunera-Lite-$version.apk
 "$tools/apksigner" sign --ks "$LITE_STORE" --ks-pass "file:$LITE_PASS_FILE" --v1-signing-enabled true --v2-signing-enabled true --out "$apk" build/unsigned.apk
 "$tools/apksigner" verify --min-sdk-version 23 --verbose --print-certs "$apk"
fi
