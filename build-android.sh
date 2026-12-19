#!/usr/bin/env bash
set -euo pipefail
: "${ANDROID_HOME:?Defina ANDROID_HOME}"
if [[ -n "${JAVA_HOME_17_X64:-}" ]]; then
  export JAVA_HOME="$JAVA_HOME_17_X64" PATH="$JAVA_HOME_17_X64/bin:$PATH"
fi
BT="$ANDROID_HOME/build-tools/35.0.0"
JAR="$ANDROID_HOME/platforms/android-35/android.jar"
WD="$(mktemp -d)"
trap 'rm -rf -- "$WD"' EXIT
mkdir -p "$WD"/{generated,classes,dex,tests} dist
javac -d "$WD/tests" android/src/Zones.java android/tests/ZonesTest.java
java -cp "$WD/tests" br.com.pokegio.overlay.teste.ZonesTest
"$BT/aapt2" compile --dir android/res -o "$WD/resources.zip"
"$BT/aapt2" link -I "$JAR" --manifest android/AndroidManifest.xml --java "$WD/generated" -o "$WD/unsigned.apk" "$WD/resources.zip"
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$JAR" -d "$WD/classes" android/src/*.java "$WD/generated/br/com/pokegio/overlay/teste/R.java"
jar cf "$WD/app.jar" -C "$WD/classes" .
"$BT/d8" --lib "$JAR" --min-api 26 --output "$WD/dex" "$WD/app.jar"
zip -q -j "$WD/unsigned.apk" "$WD/dex/classes.dex"
"$BT/zipalign" -f 4 "$WD/unsigned.apk" "$WD/aligned.apk"
APK=PokeGio-Overlay-0.1.0-teste.apk
export KEY_PASS="$(openssl rand -hex 24)"
keytool -genkeypair -keystore "$WD/test.p12" -alias teste -storepass:env KEY_PASS -keypass:env KEY_PASS -keyalg RSA -keysize 2048 -validity 3650 -dname "CN=PokeGio Overlay Test" -noprompt
"$BT/apksigner" sign --ks "$WD/test.p12" --ks-pass env:KEY_PASS --ks-key-alias teste --v4-signing-enabled false --out "dist/$APK" "$WD/aligned.apk"
unset KEY_PASS
"$BT/apksigner" verify --verbose --print-certs "dist/$APK"
"$BT/zipalign" -c 4 "dist/$APK"
unzip -tq "dist/$APK"
"$BT/aapt" dump badging "dist/$APK" | tee "$WD/badging"
grep -q "launchable-activity: name='br.com.pokegio.overlay.teste.MainActivity'" "$WD/badging"
if grep -q 'android.permission.INTERNET' "$WD/badging"; then exit 1; fi
(cd dist && sha256sum "$APK" | tee "$APK.sha256")
