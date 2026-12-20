package com.mobitech.arrovexa.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mobitech.arrovexa.R
import com.mobitech.arrovexa.domain.models.DarkModeOption

object Brand {
    val PrimaryBlue = Color(0xFF4263EB)
    val SecondaryPurple = Color(0xFF7950F2)
    val Background = Color(0xFFF8F9FC)
    val ArrowInk = Color(0xFF182230)
    val SuccessGreen = Color(0xFF20C997)
    val ErrorRed = Color(0xFFFF5252)
    val HintGold = Color(0xFFFFB800)
    val DarkBackground = Color(0xFF101828)
    val Text = Color(0xFF212529)
}

val Poppins = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_medium, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold),
)

private val base = Typography()
val ArrovexaTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = Poppins, fontWeight = FontWeight.Bold),
    displayMedium = base.displayMedium.copy(fontFamily = Poppins, fontWeight = FontWeight.Bold),
    displaySmall = base.displaySmall.copy(fontFamily = Poppins, fontWeight = FontWeight.Bold),
    headlineLarge = base.headlineLarge.copy(fontFamily = Poppins, fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontFamily = Poppins, fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontFamily = Poppins, fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontFamily = Poppins, fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontFamily = Poppins, fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontFamily = Poppins, fontWeight = FontWeight.Medium),
    bodyLarge = base.bodyLarge.copy(fontFamily = Poppins),
    bodyMedium = base.bodyMedium.copy(fontFamily = Poppins),
    bodySmall = base.bodySmall.copy(fontFamily = Poppins),
    labelLarge = base.labelLarge.copy(fontFamily = Poppins, fontWeight = FontWeight.SemiBold),
    labelMedium = base.labelMedium.copy(fontFamily = Poppins, fontWeight = FontWeight.Medium),
    labelSmall = base.labelSmall.copy(fontFamily = Poppins, fontWeight = FontWeight.Medium),
)

val NumberStyle = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Bold, fontSize = 16.sp)

private val LightColors = lightColorScheme(
    primary = Brand.PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE3FF),
    onPrimaryContainer = Color(0xFF0C1E6B),
    secondary = Brand.SecondaryPurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9E1FF),
    onSecondaryContainer = Color(0xFF2A1166),
    tertiary = Brand.HintGold,
    background = Brand.Background,
    onBackground = Brand.Text,
    surface = Color.White,
    onSurface = Brand.Text,
    surfaceVariant = Color(0xFFEEF1F8),
    onSurfaceVariant = Color(0xFF5B6475),
    outline = Color(0xFFD0D5DD),
    error = Brand.ErrorRed,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7A93FF),
    onPrimary = Color(0xFF0A1550),
    primaryContainer = Color(0xFF2A3E9E),
    onPrimaryContainer = Color(0xFFDCE3FF),
    secondary = Color(0xFFA98BFF),
    onSecondary = Color(0xFF22095C),
    secondaryContainer = Color(0xFF4A2E9E),
    onSecondaryContainer = Color(0xFFE9E1FF),
    tertiary = Brand.HintGold,
    background = Brand.DarkBackground,
    onBackground = Color(0xFFF2F4F7),
    surface = Color(0xFF1A2335),
    onSurface = Color(0xFFF2F4F7),
    surfaceVariant = Color(0xFF243049),
    onSurfaceVariant = Color(0xFFAEB7C7),
    outline = Color(0xFF3A4660),
    error = Brand.ErrorRed,
)

val LocalDarkTheme = staticCompositionLocalOf { false }

@Composable
fun ArrovexaTheme(darkMode: DarkModeOption = DarkModeOption.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (darkMode) {
        DarkModeOption.SYSTEM -> isSystemInDarkTheme()
        DarkModeOption.LIGHT -> false
        DarkModeOption.DARK -> true
    }
    CompositionLocalProvider(LocalDarkTheme provides dark) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = ArrovexaTypography,
            content = content,
        )
    }
}
