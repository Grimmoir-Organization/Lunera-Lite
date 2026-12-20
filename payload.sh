set -euo pipefail
while read -r part; do
  [[ "$part" =~ ^[0-9a-f]{40}$ ]]
  gh api "repos/$GH_REPO/git/blobs/$part" -H 'Accept: application/vnd.github.raw+json' >> app.apk < /dev/null
done <parts
sha256sum -c check.txt
tools=$(find "$ANDROID_HOME/build-tools" -name apksigner | sort -V | tail -1)
"$tools" verify --print-certs app.apk >cert.txt
grep -F 'certificate SHA-256 digest: 1852c4a54629160756c218eff3ec3bb316667b8a2f3e4de25943909ec0491dc0' cert.txt
"$(dirname "$tools")/aapt2" dump badging app.apk >badging.txt
grep -F "package: name='org.grimmoir.luneralite'" badging.txt | grep -F "versionName='1.0.0'"|grep -F "versionCode='16'"
grep -Ei "^(min)?sdkVersion:'23'" badging.txt
