package com.mobitech.arrovexa.monetization.admob

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.mobitech.arrovexa.data.preferences.PreferencesStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Loads and shows AdMob ads. Every entry point degrades gracefully: when ads are not
 * initialised, not consented or fail to load, callers are told immediately so gameplay continues.
 * Rewards are only paid from the SDK's onUserEarnedReward callback.
 */
@Singleton
class AdsManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: PreferencesStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val sessionStart = SystemClock.elapsedRealtime()

    private val _initialized = MutableStateFlow(false)
    val initialized: StateFlow<Boolean> = _initialized.asStateFlow()

    private val _rewardedReady = MutableStateFlow(false)
    val rewardedReady: StateFlow<Boolean> = _rewardedReady.asStateFlow()

    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    private var loadingInterstitial = false
    private var loadingRewarded = false
    private var showingFullScreen = false

    /** Called once consent allows ad requests. Safe to call repeatedly. */
    fun initialize() {
        if (_initialized.value) return
        scope.launch {
            withContext(Dispatchers.IO) { runCatching { MobileAds.initialize(context) {} } }
            _initialized.value = true
            loadInterstitial()
            loadRewarded()
        }
    }

    private fun request() = AdRequest.Builder().build()

    private fun loadInterstitial() {
        if (!_initialized.value || loadingInterstitial || interstitial != null) return
        loadingInterstitial = true
        InterstitialAd.load(context, AdConfig.interstitialUnitId, request(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) {
                interstitial = ad
                loadingInterstitial = false
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                interstitial = null
                loadingInterstitial = false
            }
        })
    }

    private fun loadRewarded() {
        if (!_initialized.value || loadingRewarded || rewarded != null) return
        loadingRewarded = true
        RewardedAd.load(context, AdConfig.rewardedUnitId, request(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
                rewarded = ad
                loadingRewarded = false
                _rewardedReady.value = true
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                rewarded = null
                loadingRewarded = false
                _rewardedReady.value = false
            }
        })
    }

    /** Counts a completed standard (Classic) level towards the interstitial cadence. */
    fun onStandardLevelCompleted() {
        scope.launch { prefs.incrementLevelsSinceInterstitial() }
    }

    /**
     * Called at a natural transition (leaving the level-complete screen). Shows an interstitial if
     * one is due, loaded, outside the session grace period and the minimum interval; then calls
     * [onContinue]. Never shown during gameplay.
     */
    fun showInterstitialIfDue(activity: Activity, onContinue: () -> Unit) {
        scope.launch {
            val meta = prefs.currentMeta()
            val now = System.currentTimeMillis()
            val due = meta.levelsSinceInterstitial >= AdConfig.LEVELS_BETWEEN_INTERSTITIALS &&
                now - meta.lastInterstitialAt >= AdConfig.INTERSTITIAL_MIN_INTERVAL_MS &&
                SystemClock.elapsedRealtime() - sessionStart >= AdConfig.SESSION_GRACE_MS
            val ad = interstitial
            if (!due || ad == null || showingFullScreen || activity.isFinishing) {
                loadInterstitial()
                onContinue()
                return@launch
            }
            showingFullScreen = true
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    showingFullScreen = false
                    interstitial = null
                    scope.launch { prefs.markInterstitialShown(System.currentTimeMillis()) }
                    loadInterstitial()
                    onContinue()
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    showingFullScreen = false
                    interstitial = null
                    loadInterstitial()
                    onContinue()
                }
            }
            ad.show(activity)
        }
    }

    /**
     * Shows a rewarded ad. [onReward] runs only when the SDK reports the reward was earned;
     * [onFinished] always runs once when the ad flow ends (or immediately if no ad is ready).
     */
    fun showRewarded(activity: Activity, onReward: () -> Unit, onFinished: (earned: Boolean) -> Unit = {}) {
        val ad = rewarded
        if (ad == null || showingFullScreen || activity.isFinishing) {
            loadRewarded()
            onFinished(false)
            return
        }
        var earned = false
        showingFullScreen = true
        rewarded = null
        _rewardedReady.value = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                showingFullScreen = false
                loadRewarded()
                onFinished(earned)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                showingFullScreen = false
                loadRewarded()
                onFinished(false)
            }
        }
        ad.show(activity) {
            if (!earned) {
                earned = true
                onReward()
            }
        }
    }
}
