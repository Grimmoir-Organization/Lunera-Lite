"""Screen compiled method references for newer platform APIs. No device required."""
import os, re, subprocess, xml.etree.ElementTree as ET, zipfile
from pathlib import Path
home=Path(os.environ['ANDROID_HOME'])
tools=home/'build-tools/36.0.0'
apk=Path('build/unsigned.apk')
with zipfile.ZipFile(apk) as z:
    assert z.testzip() is None
    assert not any(name.endswith('.so') for name in z.namelist())
    assert z.read('classes.dex')[:8]==b'dex\n035\0'
meta=subprocess.check_output([tools/'aapt','dump','badging',apk],text=True)
config = dict(line.split("=", 1) for line in Path("gradle.properties").read_text().splitlines() if line.startswith("lite") and "=" in line)
assert "sdkVersion:'23'" in meta
assert f"package: name='{config['liteId']}'" in meta
assert f"versionCode='{config['liteCode']}'" in meta
assert f"versionName='{config['liteName']}'" in meta
assert 'android.permission.INTERNET' in meta
api=ET.parse(home/'platforms/android-36/data/api-versions.xml')
classes={c.get('name'):c for c in api.findall('class')}
def level(owner,method):
    c=classes.get(owner)
    if c is None:return 0
    base=int(c.get('since','1'))
    for m in c.findall('method'):
        if m.get('name')==method:return max(base,int(m.get('since','1')))
    return max([base]+[level(x.get('name'),method) for x in c.findall('extends')])
dex=subprocess.check_output([tools/'dexdump','-d',apk],text=True)
methods=set(re.findall(r'invoke-\S+ .*?\}, L([^;]+);\.([^:]+):(\S+)',dex))
assert len(methods)>100
for owner,name,args in sorted(methods):
    v=level(owner,name+args)
    if v>23:
        if owner=="android/media/MediaPlayer" and name in ("setPreferredDevice","getRoutedDevice") and v==28:continue
        if owner=="android/provider/MediaStore" and name=="createDeleteRequest" and v==30:continue
        if owner=='android/content/ContentResolver' and name=='loadThumbnail' and v==29:continue
        print('Review guarded API',v,owner,name)
        assert owner in ['android/content/pm/PackageManager','android/app/NotificationChannel','android/app/Notification$Builder','android/app/NotificationManager','android/content/Context','android/app/Service']
print('Static APK checks passed.',len(methods),'distinct method references scanned.')
