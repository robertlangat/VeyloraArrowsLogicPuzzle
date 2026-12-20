#!/usr/bin/env bash
# Runs inside the emulator: installs the app, captures screenshots, then runs all instrumentation tests.
set -x
mkdir -p logs screenshots
adb shell input keyevent 82
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS
sleep 20
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 1
./gradlew --no-daemon installDebug installDebugAndroidTest 2>&1 | tee logs/install.log
adb shell am instrument -w -e class com.mobitech.arrovexa.StoreScreenshotTest \
  com.mobitech.arrovexa.debug.test/androidx.test.runner.AndroidJUnitRunner 2>&1 | tee logs/screenshots.log
adb pull /sdcard/Android/data/com.mobitech.arrovexa.debug/files/screenshots/. screenshots/ 2>&1 | tee -a logs/screenshots.log
ls -la screenshots
./gradlew --no-daemon connectedDebugAndroidTest 2>&1 | tee logs/connected.log
exit 0
