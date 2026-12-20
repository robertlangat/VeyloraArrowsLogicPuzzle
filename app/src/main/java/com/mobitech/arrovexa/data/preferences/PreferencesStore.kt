package com.mobitech.arrovexa.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mobitech.arrovexa.domain.models.ArrowColorOption
import com.mobitech.arrovexa.domain.models.DarkModeOption
import com.mobitech.arrovexa.domain.models.Settings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** The app-wide DataStore file. Provided to [PreferencesStore] through Hilt. */
val Context.arrovexaDataStore: DataStore<Preferences> by preferencesDataStore(name = "arrovexa_prefs")

/** Light-weight state kept in DataStore: settings, login calendar, ad pacing and boosts. */
data class MetaState(
    val lastLoginClaimDay: Long? = null,
    val lastLoginDayIndex: Int = 0,
    val loginStreak: Int = 0,
    val levelsSinceInterstitial: Int = 0,
    val lastInterstitialAt: Long = 0,
    val coinBoostUntil: Long = 0,
)

@Singleton
class PreferencesStore @Inject constructor(private val store: DataStore<Preferences>) {

    private object Keys {
        val sound = booleanPreferencesKey("sound")
        val music = booleanPreferencesKey("music")
        val vibration = booleanPreferencesKey("vibration")
        val darkMode = stringPreferencesKey("dark_mode")
        val arrowColor = stringPreferencesKey("arrow_color")
        val reducedMotion = booleanPreferencesKey("reduced_motion")
        val guideLines = booleanPreferencesKey("guide_lines")
        val language = stringPreferencesKey("language")
        val tutorialDone = booleanPreferencesKey("tutorial_done")
        val selectedTheme = stringPreferencesKey("selected_theme")
        val lastLoginClaimDay = longPreferencesKey("login_last_day")
        val lastLoginDayIndex = intPreferencesKey("login_day_index")
        val loginStreak = intPreferencesKey("login_streak")
        val levelsSinceInterstitial = intPreferencesKey("levels_since_interstitial")
        val lastInterstitialAt = longPreferencesKey("last_interstitial_at")
        val coinBoostUntil = longPreferencesKey("coin_boost_until")
    }

    val settings: Flow<Settings> = store.data.map { p ->
        Settings(
            sound = p[Keys.sound] ?: true,
            music = p[Keys.music] ?: true,
            vibration = p[Keys.vibration] ?: true,
            darkMode = p[Keys.darkMode]?.let { runCatching { DarkModeOption.valueOf(it) }.getOrNull() } ?: DarkModeOption.SYSTEM,
            arrowColor = p[Keys.arrowColor]?.let { runCatching { ArrowColorOption.valueOf(it) }.getOrNull() } ?: ArrowColorOption.THEME,
            reducedMotion = p[Keys.reducedMotion] ?: false,
            guideLines = p[Keys.guideLines] ?: true,
            language = p[Keys.language] ?: "",
            tutorialDone = p[Keys.tutorialDone] ?: false,
            selectedTheme = p[Keys.selectedTheme] ?: "classic",
        )
    }.distinctUntilChanged()

    val meta: Flow<MetaState> = store.data.map { p ->
        MetaState(
            lastLoginClaimDay = p[Keys.lastLoginClaimDay],
            lastLoginDayIndex = p[Keys.lastLoginDayIndex] ?: 0,
            loginStreak = p[Keys.loginStreak] ?: 0,
            levelsSinceInterstitial = p[Keys.levelsSinceInterstitial] ?: 0,
            lastInterstitialAt = p[Keys.lastInterstitialAt] ?: 0,
            coinBoostUntil = p[Keys.coinBoostUntil] ?: 0,
        )
    }.distinctUntilChanged()

    suspend fun currentSettings(): Settings = settings.first()
    suspend fun currentMeta(): MetaState = meta.first()

    suspend fun setSound(v: Boolean) = store.edit { it[Keys.sound] = v }
    suspend fun setMusic(v: Boolean) = store.edit { it[Keys.music] = v }
    suspend fun setVibration(v: Boolean) = store.edit { it[Keys.vibration] = v }
    suspend fun setDarkMode(v: DarkModeOption) = store.edit { it[Keys.darkMode] = v.name }
    suspend fun setArrowColor(v: ArrowColorOption) = store.edit { it[Keys.arrowColor] = v.name }
    suspend fun setReducedMotion(v: Boolean) = store.edit { it[Keys.reducedMotion] = v }
    suspend fun setGuideLines(v: Boolean) = store.edit { it[Keys.guideLines] = v }
    suspend fun setLanguage(tag: String) = store.edit { it[Keys.language] = tag }
    suspend fun setTutorialDone(v: Boolean) = store.edit { it[Keys.tutorialDone] = v }
    suspend fun setSelectedTheme(id: String) = store.edit { it[Keys.selectedTheme] = id }

    suspend fun recordLoginClaim(day: Long, dayIndex: Int, streak: Int) = store.edit {
        it[Keys.lastLoginClaimDay] = day
        it[Keys.lastLoginDayIndex] = dayIndex
        it[Keys.loginStreak] = streak
    }

    /** Counts a completed standard level towards the next interstitial and returns the new count. */
    suspend fun incrementLevelsSinceInterstitial(): Int {
        var result = 0
        store.edit {
            result = (it[Keys.levelsSinceInterstitial] ?: 0) + 1
            it[Keys.levelsSinceInterstitial] = result
        }
        return result
    }

    suspend fun markInterstitialShown(now: Long) = store.edit {
        it[Keys.levelsSinceInterstitial] = 0
        it[Keys.lastInterstitialAt] = now
    }

    suspend fun setCoinBoostUntil(until: Long) = store.edit { it[Keys.coinBoostUntil] = until }

    /** Clears progress-related values while keeping the player's settings. */
    suspend fun resetProgress() = store.edit {
        it.remove(Keys.lastLoginClaimDay)
        it.remove(Keys.lastLoginDayIndex)
        it.remove(Keys.loginStreak)
        it.remove(Keys.levelsSinceInterstitial)
        it.remove(Keys.coinBoostUntil)
        it[Keys.selectedTheme] = "classic"
    }
}
