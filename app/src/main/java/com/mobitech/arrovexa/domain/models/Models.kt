package com.mobitech.arrovexa.domain.models

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.mobitech.arrovexa.R
import com.mobitech.arrovexa.game.engine.Difficulty
import com.mobitech.arrovexa.game.engine.SessionRules

enum class GameMode(@StringRes val title: Int, val rules: SessionRules, val savesProgress: Boolean = true) {
    CLASSIC(R.string.mode_classic, SessionRules.CLASSIC),
    DAILY(R.string.mode_daily, SessionRules.CLASSIC),
    RELAX(R.string.mode_relax, SessionRules.RELAX),
    EXPERT(R.string.mode_expert, SessionRules.EXPERT),
    ENDLESS(R.string.mode_endless, SessionRules.CLASSIC),
    ;

    /** Slot used for the resumable saved game of this mode. */
    val saveSlot: String get() = name.lowercase()
}

enum class DarkModeOption(@StringRes val label: Int) {
    SYSTEM(R.string.dark_mode_system),
    LIGHT(R.string.dark_mode_light),
    DARK(R.string.dark_mode_dark),
}

enum class ArrowColorOption(@StringRes val label: Int, val color: Color?) {
    THEME(R.string.arrow_color_theme, null),
    INK(R.string.arrow_color_ink, Color(0xFF182230)),
    BLUE(R.string.arrow_color_blue, Color(0xFF4263EB)),
    PURPLE(R.string.arrow_color_purple, Color(0xFF7950F2)),
    TEAL(R.string.arrow_color_teal, Color(0xFF0CA678)),
    CORAL(R.string.arrow_color_coral, Color(0xFFF06548)),
}

data class Language(val tag: String, @StringRes val label: Int)

val SupportedLanguages = listOf(
    Language("", R.string.language_system),
    Language("en", R.string.language_english),
    Language("es", R.string.language_spanish),
    Language("fr", R.string.language_french),
    Language("sw", R.string.language_swahili),
)

data class Settings(
    val sound: Boolean = true,
    val music: Boolean = true,
    val vibration: Boolean = true,
    val darkMode: DarkModeOption = DarkModeOption.SYSTEM,
    val arrowColor: ArrowColorOption = ArrowColorOption.THEME,
    val reducedMotion: Boolean = false,
    val guideLines: Boolean = true,
    val language: String = "",
    val tutorialDone: Boolean = false,
    val selectedTheme: String = "classic",
)

data class Wallet(
    val coins: Int = 0,
    val hints: Int = 0,
    val undos: Int = 0,
    val extraLives: Int = 0,
    val lifetimeCoins: Int = 0,
)

/** Daily login reward state for the home screen dialog. */
data class LoginRewardState(val claimableDay: Int?, val lastClaimedDay: Int, val streak: Int)

@StringRes
fun Difficulty.labelRes(): Int = when (this) {
    Difficulty.BEGINNER -> R.string.difficulty_beginner
    Difficulty.EASY -> R.string.difficulty_easy
    Difficulty.NORMAL -> R.string.difficulty_normal
    Difficulty.INTERMEDIATE -> R.string.difficulty_intermediate
    Difficulty.HARD -> R.string.difficulty_hard
    Difficulty.EXPERT -> R.string.difficulty_expert
    Difficulty.MASTER -> R.string.difficulty_master
    Difficulty.GRANDMASTER -> R.string.difficulty_grandmaster
}

fun Difficulty.color(): Color = when (this) {
    Difficulty.BEGINNER -> Color(0xFF20C997)
    Difficulty.EASY -> Color(0xFF51CF66)
    Difficulty.NORMAL -> Color(0xFF4263EB)
    Difficulty.INTERMEDIATE -> Color(0xFF5C7CFA)
    Difficulty.HARD -> Color(0xFF7950F2)
    Difficulty.EXPERT -> Color(0xFFF59F00)
    Difficulty.MASTER -> Color(0xFFF76707)
    Difficulty.GRANDMASTER -> Color(0xFFE03131)
}

@StringRes
fun shapeLabelRes(id: String): Int? = when (id) {
    "heart" -> R.string.shape_heart
    "star" -> R.string.shape_star
    "butterfly" -> R.string.shape_butterfly
    "flower" -> R.string.shape_flower
    "cat" -> R.string.shape_cat
    "fish" -> R.string.shape_fish
    "diamond" -> R.string.shape_diamond
    "circle" -> R.string.shape_circle
    "mountain" -> R.string.shape_mountain
    "rocket" -> R.string.shape_rocket
    "hexagon" -> R.string.shape_hexagon
    "ring" -> R.string.shape_ring
    "cross" -> R.string.shape_cross
    "hourglass" -> R.string.shape_hourglass
    "wave" -> R.string.shape_wave
    "letter_a" -> R.string.shape_letter_a
    "letter_x" -> R.string.shape_letter_x
    "digit_7" -> R.string.shape_digit_7
    "digit_8" -> R.string.shape_digit_8
    else -> null
}
