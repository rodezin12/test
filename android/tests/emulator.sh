#!/usr/bin/env bash
set -euo pipefail
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
if [[ ! -w /dev/kvm ]]; then
  sudo setfacl -m "u:$USER:rw" /dev/kvm
fi
export ANDROID_USER_HOME="$HOME/.android" ANDROID_AVD_HOME="$HOME/.android/avd"
export ANDROID_EMULATOR_HOME="$ANDROID_USER_HOME"
mkdir -p "$ANDROID_AVD_HOME"
IMAGE="system-images;android-34;google_apis;x86_64"
sdkmanager "$IMAGE" "emulator" >"$RUNNER_TEMP/sdk.log" || { tail -c 1200 "$RUNNER_TEMP/sdk.log"; exit 1; }
echo no | avdmanager --verbose create avd -n OverlayTest -k "$IMAGE" -d pixel_6 -p "$ANDROID_AVD_HOME/OverlayTest.avd" -f
if [ ! -s "$ANDROID_AVD_HOME/OverlayTest.ini" ] && [ -e "$ANDROID_AVD_HOME/OverlayTest.avd/config.ini" ]; then
  printf "avd.ini.encoding=UTF-8\npath=%s/OverlayTest.avd\ntarget=android-34\n" "$ANDROID_AVD_HOME" >"$ANDROID_AVD_HOME/OverlayTest.ini"
fi
avdmanager list avd
emulator -list-avds
test -s "$ANDROID_AVD_HOME/OverlayTest.avd/config.ini"
emulator -avd OverlayTest -no-window -no-audio -no-snapshot -no-boot-anim -gpu swiftshader -cores 2 -memory 3072 -no-metrics >"$RUNNER_TEMP/avd.log" 2>&1 &
pid=$!
trap 'adb emu kill >/dev/null || true' EXIT
sleep 6; kill -0 "$pid" || { tail -c 2000 "$RUNNER_TEMP/avd.log"; exit 1; }
timeout 120s adb wait-for-device || { tail -c 1800 "$RUNNER_TEMP/avd.log"; exit 1; }
for i in {1..100}; do
  if [[ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ]]; then break; fi
  kill -0 "$pid";sleep 2
done
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell wm size 1080x2400
adb shell wm density 480
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 1
adb install -r dist/*.apk
PKG=br.com.pokegio.overlay.teste
adb shell appops set "$PKG" SYSTEM_ALERT_WINDOW allow
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS
adb logcat -c
adb shell am start -W -n "$PKG/.MainActivity"
sleep 2
python3 android/tests/smoke.py || { adb logcat -d -b crash | tail -90; adb shell dumpsys window windows | grep -A18 -E 'Window #[0-9]+ Window.*(pokegio|PokeGio)' | head -68 || true; tail -c 750 "$RUNNER_TEMP/avd.log"; exit 1; }
