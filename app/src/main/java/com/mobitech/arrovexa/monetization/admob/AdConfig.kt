package com.mobitech.arrovexa.monetization.admob

import com.mobitech.arrovexa.BuildConfig

/**
 * Central AdMob configuration. Unit IDs are injected per build type from app/build.gradle.kts:
 * debug builds always use Google's public test IDs; release builds use the production IDs
 * supplied through Gradle properties (see ADMOB_SETUP.md) and fall back to test IDs otherwise.
 */
object AdConfig {
    val bannerUnitId: String get() = BuildConfig.AD_BANNER_ID
    val interstitialUnitId: String get() = BuildConfig.AD_INTERSTITIAL_ID
    val rewardedUnitId: String get() = BuildConfig.AD_REWARDED_ID
    val usingTestAds: Boolean get() = BuildConfig.USING_TEST_ADS

    /** Show an interstitial after this many completed standard levels. */
    const val LEVELS_BETWEEN_INTERSTITIALS = 4

    /** Minimum gap between two interstitials. */
    const val INTERSTITIAL_MIN_INTERVAL_MS = 120_000L

    /** No interstitial during the first part of a session, so one never appears on app open. */
    const val SESSION_GRACE_MS = 90_000L
}

/** What a rewarded ad pays out. */
enum class RewardPlacement { EXTRA_LIFE, HINTS, DOUBLE_COINS, FREE_COINS, COIN_BOOST }
