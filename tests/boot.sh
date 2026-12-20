#!/bin/bash
set -euo pipefail
export ANDROID_AVD_HOME="$HOME/.android/avd"
mkdir -p "$ANDROID_AVD_HOME"
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/emulator:$PATH"
sudo setfacl -m u:"$USER":rw /dev/kvm
target="system-images;android-$API;default;$ABI"
if [ "$API" = 30 ];then target="system-images;android-30;google_apis;x86_64";fi
sdkmanager "platform-tools" "$target" "emulator" > /tmp/sdk.log || { tail -c 1300 /tmp/sdk.log; exit 1; }
echo no | avdmanager create avd --name lite --package "$target"
sed -i -E "/^hw.lcd.(height|width|density) *=/d" "$ANDROID_AVD_HOME/lite.avd/config.ini"
printf "\nhw.lcd.width=1080\nhw.lcd.height=1920\nhw.lcd.density=480\n" >> "$ANDROID_AVD_HOME/lite.avd/config.ini"
emulator -avd lite -skin 1080x1920 -no-window -noaudio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 1024 > /tmp/emulator.log 2>&1 &
trap 'tail -6 /tmp/emulator.log; timeout 10 adb logcat -d -b crash |head -90; timeout 10 adb logcat -d |grep -E "AndroidRuntime|FATAL|CrashHandler|NoSuchMethod|NoClassDefFound|VerifyError|linker:|UnsatisfiedLink" | tail -70' EXIT
