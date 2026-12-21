#!/usr/bin/env bash
# Disposable API 23 emulator. Exercise the real selector, reconstruction, verifier
# and installer with local HTTP response fixtures in a temporary build only.
set -euo pipefail
source scripts/device/fixtures.sh
root=$(mktemp -d)
cp -r app build.sh gradle.properties scripts "$root/"
cd "$root"
unset LITE_STORE LITE_PASS_FILE
tools="$ANDROID_HOME/build-tools/36.0.0"
keytool -genkeypair -keystore test.p12 -alias test -storepass android -keyalg RSA -validity 2 -dname CN=Test
python3 - <<'PY'
from pathlib import Path
p=next(Path('app').rglob('Updates.java'))
s=p.read_text()
i=s.index('    HttpURLConnection h =')
j=s.index('  static Release find',i)
s=s[:i]+'''    String file=url.equals(API)?"feed":url.contains(".ldp")?"delta":"full";
    android.util.Log.i("LiteFixture",file);
    File f=new File("/sdcard/Download/"+file);
    if(!f.exists() && file.equals("feed")){out.write("[]".getBytes());return;}
    try(InputStream in=new FileInputStream(f)){
      byte[] data=new byte[16384];
      int n;
      while((n=in.read(data))!=-1){limit-=n;if(limit<0)throw new IOException();out.write(data,0,n);}
    }
  }

'''+s[j:]
p.write_text(s)
PY
sign(){
  bash build.sh
  "$tools/apksigner" sign --ks test.p12 --ks-pass pass:android --out "$1" build/unsigned.apk
}
from=$(sed -n 's/^liteCode=//p' gradle.properties)
to=$((from+1))
sign old.apk
sed -i "s/^liteCode=.*/liteCode=$to/;s/^liteName=.*/liteName=1.1.1.1/" gradle.properties
sign next.apk
python3 scripts/make_patch.py "$from" old.apk "$to" next.apk
python3 - "$from" "$to" "$TEST" <<'PY'
import base64,hashlib,json,sys,pathlib
src,build,test=sys.argv[1:]
tag=f"v1.1.1.1-build.{build}"
assets=[]
for name,local,fixture in [(f"Lunera-Lite-{src}-{build}.ldp",f"Lunera-Lite-{src}-{build}.ldp","delta"),("Lunera-Lite-1.1.1.1.apk","next.apk","full")]:
    data=pathlib.Path(local).read_bytes()
    assets.append(dict(name=name,browser_download_url=f"https://github.com/Grimmoir-Organization/Lunera-Lite/releases/download/{tag}/{name}",size=len(data),digest="sha256:"+hashlib.sha256(data).hexdigest()))
    if test=="fallback" and fixture=="delta":
        data=bytes([data[0]^1])+data[1:]
    pathlib.Path(fixture).write_text(json.dumps(dict(encoding="base64",content=base64.b64encode(data).decode())))
pathlib.Path("feed").write_text(json.dumps([dict(tag_name=tag,assets=assets)]))
PY
adb install -g old.apk
adb shell settings put secure install_non_market_apps 1
prepare_library
tap Music
tap Apply
tap Settings
tap 'Software Update'
adb push delta full feed /sdcard/Download/
tap 'Check for updates'
tap 'Update & install'
sleep 6
adb logcat -d -s LiteFixture:I > /tmp/transfers
cat /tmp/transfers
grep -q 'delta' /tmp/transfers
if [ "$TEST" = fallback ]; then grep -q full /tmp/transfers
elif grep -q full /tmp/transfers; then exit 1; fi
tap 'Install|Next'
sleep 6
adb shell dumpsys package "$PKG" | grep "versionCode=$to "
adb shell am start -W -n "$PKG/.Library"
sleep 3
tap OK
tap 'Check(.wav)?'
adb shell dumpsys media_session | grep 'PlaybackState.*state=3'
