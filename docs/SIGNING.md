# Signing

Android Studio signs debug builds locally. The compact build produces an unsigned APK unless both private signing paths are set. Keep signing data outside the checkout and out of workflow logs.

For a new independent fork you can create a key with the JDK. Run the following once in a private directory. Use a unique filename and keep the key and password backed up separately.

```sh
keytool -genkeypair -keystore player.p12 -storetype PKCS12 -alias player -keyalg RSA -keysize 3072 -validity 10000
```

Use a private text file containing the store password on its first line. From the repository root, substitute your private paths.

```sh
export LITE_STORE="$HOME/private/player.p12"
export LITE_PASS_FILE="$HOME/private/player-password.txt"
bash build.sh
```

The script signs `build/Lunera-Lite-<liteName>.apk` with v1 and v2 enabled and verifies it against API 23. Compare the certificate SHA-256 with your last published APK before distributing an update. Keep the same certificate for every build of that application. The original Lunera Lite key is absent from this repository.
