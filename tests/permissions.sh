set -euo pipefail
sed -n '15,29p;31,/^shot welcome/p' tests/base.sh|sed 's/adb install -r -g/adb install/;s/org.grimmoir.lunera.WelcomeActivity/.Library/' >/tmp/init.sh
source /tmp/init.sh
tap Deny
tap 'Allow music access.*'
tap Allow
tap Music
tap Apply
tap Settings
tap 'Software Update'
tap 'Check for updates'
sleep 12
shot update
adb shell uiautomator dump /sdcard/view.xml
adb exec-out cat /sdcard/view.xml >/tmp/status.xml
grep -oE '.{0,15}(latest version|reach GitHub).{0,25}' /tmp/status.xml
grep -q 'latest version' /tmp/status.xml
if adb logcat -d -b crash|grep -q FATAL;then exit 1;fi
