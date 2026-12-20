# AdMob setup

The app ships with **Google's public test IDs**. Debug builds always use them. Release builds use your
production IDs when all four are provided, and otherwise fall back to test IDs (`BuildConfig.USING_TEST_ADS = true`).

## Where the IDs live
`app/build.gradle.kts` reads four Gradle properties (or matching environment variables):

| Gradle property | Environment variable | Example |
|---|---|---|
| `arrovexa.admob.appId` | `ARROVEXA_ADMOB_APPID` | `ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY` |
| `arrovexa.admob.bannerId` | `ARROVEXA_ADMOB_BANNERID` | `ca-app-pub-XXXXXXXXXXXXXXXX/1111111111` |
| `arrovexa.admob.interstitialId` | `ARROVEXA_ADMOB_INTERSTITIALID` | `ca-app-pub-XXXXXXXXXXXXXXXX/2222222222` |
| `arrovexa.admob.rewardedId` | `ARROVEXA_ADMOB_REWARDEDID` | `ca-app-pub-XXXXXXXXXXXXXXXX/3333333333` |

Put them in `~/.gradle/gradle.properties` on your build machine (never in the repository), or pass them
with `-P` flags, or store them as GitHub Actions secrets exposed as the environment variables above.
The values are injected into `AndroidManifest.xml` (app ID) and `BuildConfig` (unit IDs); runtime code reads
them only through `monetization/admob/AdConfig.kt`.

## Create the ad units
1. In AdMob, add an Android app with package `com.mobitech.arrovexa` (link it to the Play listing once published).
2. Create three ad units: **Adaptive banner**, **Interstitial**, **Rewarded** (reward: 1 item, any name).
3. Copy the app ID and unit IDs into the properties above.

## Placement rules implemented
| Format | Where | Rules (see `AdConfig` / `AdsManager`) |
|---|---|---|
| Banner (anchored adaptive) | Home and Level selection, bottom | Never on the gameplay screen, so it cannot overlap game controls |
| Interstitial | When leaving the level-complete screen in Classic | After every 4 completed standard levels, at least 120 s apart, never in the first 90 s of a session, never during play, skipped if not loaded |
| Rewarded | Failed screen (extra life), level complete (double coins), out-of-hints dialog, shop (coins, hints, 30-minute double-coin boost) | Always optional; reward paid only from `onUserEarnedReward`; each offer uses a unique ledger key so callbacks can't pay twice |

A level can always be restarted without watching an ad, and the whole game works offline.

## Consent (UMP)
`ConsentManager` requests consent information on every launch and shows the Google consent form when required
(EEA/UK/Switzerland and regulated US states). Ads are initialised only when `canRequestAds()` is true.
When the privacy options entry point is required, **Settings → Privacy choices** appears.

Before publishing, in AdMob → **Privacy & messaging**:
1. Create a **European regulations** (GDPR) message for the app.
2. Create a **US states regulations** message if you serve US users.
3. Publish the messages.

For testing consent on a device, add the device's hashed ID via `ConsentDebugSettings` temporarily (do not ship it).

## Child-directed settings
If you target children in the Play Console, set `RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE`
(and an appropriate max ad content rating) in `AdsManager.initialize()` and update the privacy policy.

## app-ads.txt
1. In AdMob → Apps → *Arrovexa* → **app-ads.txt**, copy the line, which looks like
   `google.com, pub-XXXXXXXXXXXXXXXX, DIRECT, f08c47fec0942fa0`.
2. Publish it at the root of the developer website listed in your Play Console store listing:
   `https://<your-domain>/app-ads.txt` (plain text, HTTP 200, no redirects to another domain).
3. Make sure the Play listing's **Website** field uses that exact domain. AdMob verifies within ~24 hours.
