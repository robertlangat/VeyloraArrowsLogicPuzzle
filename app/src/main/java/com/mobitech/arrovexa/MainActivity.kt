package com.mobitech.arrovexa

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.rememberNavController
import com.mobitech.arrovexa.audio.AudioManager
import com.mobitech.arrovexa.data.preferences.PreferencesStore
import com.mobitech.arrovexa.domain.models.Settings
import com.mobitech.arrovexa.domain.usecases.AchievementNotifier
import com.mobitech.arrovexa.monetization.admob.AdsManager
import com.mobitech.arrovexa.monetization.consent.ConsentManager
import com.mobitech.arrovexa.navigation.ArrovexaNavHost
import com.mobitech.arrovexa.ui.achievements.AchievementStrings
import com.mobitech.arrovexa.ui.components.AchievementBanner
import com.mobitech.arrovexa.ui.theme.ArrovexaTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.map
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var prefs: PreferencesStore
    @Inject lateinit var audio: AudioManager
    @Inject lateinit var ads: AdsManager
    @Inject lateinit var consent: ConsentManager
    @Inject lateinit var achievements: AchievementNotifier

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Consent first; ads are only initialised when the UMP SDK allows ad requests.
        // Gameplay never waits for this.
        consent.gatherConsent(this) { canRequest -> if (canRequest) ads.initialize() }

        setContent {
            val loaded by remember { prefs.settings.map { it to true } }.collectAsState(initial = Settings() to false)
            val (settings, settingsLoaded) = loaded
            LaunchedEffect(settingsLoaded, settings.sound, settings.music, settings.vibration) {
                if (!settingsLoaded) return@LaunchedEffect
                audio.soundEnabled = settings.sound
                audio.vibrationEnabled = settings.vibration
                audio.musicEnabled = settings.music
            }
            LocalizedContent(settings.language) {
                ArrovexaTheme(settings.darkMode) {
                    Box(Modifier.fillMaxSize()) {
                        val nav = rememberNavController()
                        ArrovexaNavHost(nav, settings, settingsLoaded)
                        AchievementBanner(achievements.unlocked, { stringResource(AchievementStrings.title(it.id)) })
                    }
                }
            }
        }
    }
}

/**
 * Applies the in-app language choice to all Compose string lookups on every Android version.
 * An empty [language] follows the system language.
 */
@Composable
fun LocalizedContent(language: String, content: @Composable () -> Unit) {
    if (language.isBlank()) {
        content()
        return
    }
    val base = LocalContext.current
    val configuration = LocalConfiguration.current
    val (localizedContext, localizedConfig) = remember(language, configuration) {
        val locale = Locale.forLanguageTag(language)
        val config = Configuration(configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        val resourcesContext = base.createConfigurationContext(config)
        val wrapper: Context = object : ContextWrapper(base) {
            override fun getResources() = resourcesContext.resources
        }
        wrapper to config
    }
    CompositionLocalProvider(LocalContext provides localizedContext, LocalConfiguration provides localizedConfig) {
        content()
    }
}
