set -euo pipefail
source tests/fixtures.sh
mkdir sample
cp -r src res build.sh AndroidManifest.xml sample/
(
cd sample
sed -i 's/BUILD=17/BUILD=15/' src/org/grimmoir/luneralite/Updates.java
sed -i 's/versionCode="17"/versionCode="15"/' AndroidManifest.xml
sdkmanager "platforms;android-36" "build-tools;36.0.0" >/tmp/android.log
bash build.sh
keytool -genkeypair -keystore /tmp/test.p12 -alias test -storepass android -keyalg RSA -validity 2 -dname CN=Test
"$ANDROID_HOME/build-tools/36.0.0/apksigner" sign --ks /tmp/test.p12 --ks-pass pass:android --out ../app.apk build/unsigned.apk
)
adb install -g app.apk
adb shell am start -W -n "$PKG/.Library"
sleep 13
sed -n '/^shot(){/,/^shot welcome/p' tests/fixtures.sh >/tmp/ui.sh
source /tmp/ui.sh
adb shell dumpsys notification|grep "$PKG" || true
tap Later
adb shell am force-stop "$PKG"
adb shell am start -W -n "$PKG/.Library"
sleep 5
tap Settings
tap "Software Update"
tap 'Check for updates'
sleep 6
tap Later
