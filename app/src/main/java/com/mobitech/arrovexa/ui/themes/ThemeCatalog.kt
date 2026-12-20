package com.mobitech.arrovexa.ui.themes

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.mobitech.arrovexa.R
import com.mobitech.arrovexa.game.rules.Economy

enum class ThemeTier(val price: Int, @StringRes val label: Int) {
    FREE(0, R.string.theme_tier_free),
    BASIC(Economy.PRICE_THEME_BASIC, R.string.theme_tier_basic),
    PREMIUM(Economy.PRICE_THEME_PREMIUM, R.string.theme_tier_premium),
    EXCLUSIVE(Economy.PRICE_THEME_EXCLUSIVE, R.string.theme_tier_exclusive),
}

enum class BoardEffect { NONE, GLOW, STARS }

/** Colours used to paint the puzzle board for one visual theme. */
data class BoardPalette(
    val background: Color,
    val backgroundAccent: Color,
    val board: Color,
    val dot: Color,
    val arrow: Color,
    /** Optional per-arrow colours (Candy). When set, arrows cycle through these. */
    val arrowCycle: List<Color> = emptyList(),
    val effect: BoardEffect = BoardEffect.NONE,
    val isDark: Boolean = false,
) {
    fun arrowColor(id: Int): Color = if (arrowCycle.isEmpty()) arrow else arrowCycle[id % arrowCycle.size]
}

data class GameTheme(
    val id: String,
    @StringRes val name: Int,
    @StringRes val description: Int,
    val tier: ThemeTier,
    val palette: BoardPalette,
)

object ThemeCatalog {
    val CLASSIC = GameTheme(
        "classic", R.string.theme_classic, R.string.theme_classic_desc, ThemeTier.FREE,
        BoardPalette(Color(0xFFF8F9FC), Color(0xFFEEF1F8), Color(0xFFFFFFFF), Color(0xFFD5DAE3), Color(0xFF182230)),
    )

    /** Board palette used by Classic while the app is in dark mode. */
    val CLASSIC_DARK = BoardPalette(
        Color(0xFF101828), Color(0xFF162036), Color(0xFF1A2335), Color(0xFF334058), Color(0xFFF2F4F7), isDark = true,
    )

    val all: List<GameTheme> = listOf(
        CLASSIC,
        GameTheme(
            "midnight", R.string.theme_midnight, R.string.theme_midnight_desc, ThemeTier.FREE,
            BoardPalette(Color(0xFF0B1220), Color(0xFF111A2E), Color(0xFF151F35), Color(0xFF2B3753), Color(0xFFFFFFFF), isDark = true),
        ),
        GameTheme(
            "ocean", R.string.theme_ocean, R.string.theme_ocean_desc, ThemeTier.BASIC,
            BoardPalette(Color(0xFFE3F4FA), Color(0xFFC5E9F5), Color(0xFFF4FBFE), Color(0xFF9FD3E6), Color(0xFF0B5E8A)),
        ),
        GameTheme(
            "forest", R.string.theme_forest, R.string.theme_forest_desc, ThemeTier.BASIC,
            BoardPalette(Color(0xFFF4F1E6), Color(0xFFE6E0C8), Color(0xFFFBF9F2), Color(0xFFCBD3B4), Color(0xFF2B6E3F)),
        ),
        GameTheme(
            "sunset", R.string.theme_sunset, R.string.theme_sunset_desc, ThemeTier.BASIC,
            BoardPalette(Color(0xFFFFEDE3), Color(0xFFFFD6E0), Color(0xFFFFF7F2), Color(0xFFF5C2B0), Color(0xFFD9480F)),
        ),
        GameTheme(
            "lavender", R.string.theme_lavender, R.string.theme_lavender_desc, ThemeTier.BASIC,
            BoardPalette(Color(0xFFF3F0FF), Color(0xFFE5DBFF), Color(0xFFFCFBFF), Color(0xFFD0C4F5), Color(0xFF5F3DC4)),
        ),
        GameTheme(
            "neon", R.string.theme_neon, R.string.theme_neon_desc, ThemeTier.PREMIUM,
            BoardPalette(
                Color(0xFF07070F), Color(0xFF10102A), Color(0xFF0D0D1C), Color(0xFF24244A), Color(0xFF39FFD6),
                arrowCycle = listOf(Color(0xFF39FFD6), Color(0xFFFF4FD8), Color(0xFF7DF9FF), Color(0xFFB4FF39)),
                effect = BoardEffect.GLOW, isDark = true,
            ),
        ),
        GameTheme(
            "golden", R.string.theme_golden, R.string.theme_golden_desc, ThemeTier.PREMIUM,
            BoardPalette(Color(0xFF0E0C08), Color(0xFF1B160C), Color(0xFF15120B), Color(0xFF3C321C), Color(0xFFE9C46A),
                effect = BoardEffect.GLOW, isDark = true),
        ),
        GameTheme(
            "candy", R.string.theme_candy, R.string.theme_candy_desc, ThemeTier.PREMIUM,
            BoardPalette(
                Color(0xFFFFF5FA), Color(0xFFFFE3F1), Color(0xFFFFFFFF), Color(0xFFF3CFE1), Color(0xFFE64980),
                arrowCycle = listOf(Color(0xFFE64980), Color(0xFF4DABF7), Color(0xFF51CF66), Color(0xFFFCC419), Color(0xFF9775FA), Color(0xFFFF922B)),
            ),
        ),
        GameTheme(
            "galaxy", R.string.theme_galaxy, R.string.theme_galaxy_desc, ThemeTier.EXCLUSIVE,
            BoardPalette(Color(0xFF140B2E), Color(0xFF2A1458), Color(0xFF1B1040), Color(0xFF3D2A75), Color(0xFFEDE7FF),
                effect = BoardEffect.STARS, isDark = true),
        ),
    )

    fun byId(id: String): GameTheme = all.firstOrNull { it.id == id } ?: CLASSIC

    /** Board palette for a theme id, respecting dark mode for the Classic theme. */
    fun palette(id: String, darkUi: Boolean): BoardPalette {
        val theme = byId(id)
        return if (theme.id == "classic" && darkUi) CLASSIC_DARK else theme.palette
    }
}
