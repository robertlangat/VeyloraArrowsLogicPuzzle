package com.mobitech.arrovexa.monetization.consent

import android.app.Activity
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Google User Messaging Platform (UMP) consent handling for GDPR / US state privacy laws. */
@Singleton
class ConsentManager @Inject constructor() {
    private var info: ConsentInformation? = null
    private val _privacyOptionsRequired = MutableStateFlow(false)
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    val canRequestAds: Boolean get() = info?.canRequestAds() == true

    /**
     * Requests the latest consent status and shows the consent form when required.
     * [onReady] is always invoked exactly once, whether or not consent could be gathered,
     * so gameplay is never blocked by consent or network problems.
     */
    fun gatherConsent(activity: Activity, onReady: (canRequestAds: Boolean) -> Unit) {
        val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
        info = consentInfo
        var done = false
        fun finish() {
            if (done) return
            done = true
            _privacyOptionsRequired.value =
                consentInfo.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
            onReady(consentInfo.canRequestAds())
        }
        val params = ConsentRequestParameters.Builder().setTagForUnderAgeOfConsent(false).build()
        consentInfo.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { finish() }
            },
            { finish() },
        )
        // Consent obtained in a previous session allows ads immediately.
        if (consentInfo.canRequestAds()) finish()
    }

    fun showPrivacyOptions(activity: Activity, onDone: () -> Unit = {}) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { onDone() }
    }
}
