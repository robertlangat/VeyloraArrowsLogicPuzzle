# Release guide

## 1. Create an upload key (once)
```bash
keytool -genkeypair -v -keystore arrovexa-upload.jks -alias arrovexa -keyalg RSA -keysize 4096 -validity 10000
```
Store the keystore and passwords in a password manager. **Never commit them** (`*.jks`, `keystore.properties`
are git-ignored). Use Play App Signing so Google holds the app signing key.

## 2. Configure signing
Either create `keystore.properties` in the project root:
```properties
storeFile=/absolute/path/arrovexa-upload.jks
storePassword=...
keyAlias=arrovexa
keyPassword=...
```
or set environment variables `ARROVEXA_KEYSTORE`, `ARROVEXA_KEYSTORE_PASSWORD`, `ARROVEXA_KEY_ALIAS`,
`ARROVEXA_KEY_PASSWORD` (for CI, decode a base64 keystore secret to a file first). Without either, release
outputs are built **unsigned**.

## 3. Configure production ads
Provide the four AdMob properties described in ADMOB_SETUP.md. Check the build log / `BuildConfig.USING_TEST_ADS`
is `false` in the release build. Publish the UMP consent messages in AdMob.

## 4. Bump the version
In `app/build.gradle.kts`: increase `versionCode` (integer, every upload) and `versionName`. Update CHANGELOG.md.

## 5. Build and verify
```bash
./gradlew clean :engine:test testDebugUnitTest lintDebug bundleRelease
```
Output: `app/build/outputs/bundle/release/app-release.aab`. The release build uses R8 code shrinking,
resource shrinking and `proguard-rules.pro`. Smoke-test a release build on a device before uploading:
```bash
./gradlew assembleRelease   # or install the AAB with bundletool
```
Check: first launch → consent (in EEA) → tutorial → play levels 1–3 → kill and relaunch mid-level (progress
resumes) → complete a level (coins) → daily challenge → themes → settings → language switch.

## 6. Screenshots
Phone screenshots are already in `branding/screenshots/`. To refresh them, run the
*Instrumented tests and screenshots* workflow, fetch the `store-screenshots` branch and run
`python3 tools/branding/make_store_screenshots.py <captures_dir>`. For tablets, capture manually with
`adb exec-out screencap -p > shot.png` on a 10" emulator.

## 7. Play Console
1. Create the app (name, default language, game, free).
2. Complete **App content**: privacy policy URL, ads declaration, content rating, target audience, data safety
   (guidance in PLAY_STORE_LISTING.md), advertising ID declaration.
3. Store listing: texts and graphics from PLAY_STORE_LISTING.md and `branding/`.
4. Testing → Internal testing → create a release, upload the AAB, add testers, roll out.
5. New personal developer accounts must run a **closed test with at least 12 testers for 14 days** before
   production access — plan for this.
6. Promote to production when ready.

## 8. After publishing
- Link the AdMob app to the Play listing and publish `app-ads.txt` (ADMOB_SETUP.md).
- Watch Android vitals (ANRs/crashes) in the Play Console.
