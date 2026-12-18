#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
[ -e build/source ] || bash prepare.sh
(cd build/source && bash gradlew :app:assembleUniversalFossRelease)
apk=build/source/app/build/outputs/apk/universalFoss/release/app-universal-foss-release-unsigned.apk
test -s "$apk"
if [ -n "${LITE_STORE:-}" ]; then
    tools="$ANDROID_HOME/build-tools/37.0.0"
    "$tools/apksigner" sign --ks "$LITE_STORE" --ks-pass "file:$LITE_PASS_FILE" --v1-signing-enabled true --v2-signing-enabled true --out build/Lunera-Lite-1.0.0.apk "$apk"
    "$tools/apksigner" verify --min-sdk-version 23 --verbose --print-certs build/Lunera-Lite-1.0.0.apk
fi
