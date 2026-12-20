package com.mobitech.arrovexa.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.mobitech.arrovexa.domain.models.GameMode
import com.mobitech.arrovexa.domain.models.Settings
import com.mobitech.arrovexa.ui.achievements.AchievementsScreen
import com.mobitech.arrovexa.ui.challenges.DailyChallengeScreen
import com.mobitech.arrovexa.ui.gameplay.GameScreen
import com.mobitech.arrovexa.ui.home.HomeScreen
import com.mobitech.arrovexa.ui.levels.LevelSelectScreen
import com.mobitech.arrovexa.ui.modes.ModesScreen
import com.mobitech.arrovexa.ui.onboarding.OnboardingScreen
import com.mobitech.arrovexa.ui.settings.DocumentScreen
import com.mobitech.arrovexa.ui.settings.SettingsScreen
import com.mobitech.arrovexa.ui.shop.ShopScreen
import com.mobitech.arrovexa.ui.splash.SplashScreen
import com.mobitech.arrovexa.ui.themes.ThemesScreen

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val GAME = "game/{mode}/{arg}"
    const val LEVELS = "levels"
    const val MODES = "modes"
    const val DAILY = "daily"
    const val ACHIEVEMENTS = "achievements"
    const val THEMES = "themes"
    const val SHOP = "shop"
    const val SETTINGS = "settings"
    const val DOCUMENT = "document/{doc}"

    fun game(mode: GameMode, arg: Long) = "game/${mode.name}/$arg"
    fun document(doc: String) = "document/$doc"
}

@Composable
fun ArrovexaNavHost(nav: NavHostController, settings: Settings, settingsLoaded: Boolean) {
    val duration = if (settings.reducedMotion) 0 else 280
    NavHost(
        navController = nav,
        startDestination = Routes.SPLASH,
        enterTransition = {
            fadeIn(tween(duration)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(duration)) { it / 6 }
        },
        exitTransition = { fadeOut(tween(duration)) },
        popEnterTransition = { fadeIn(tween(duration)) },
        popExitTransition = {
            fadeOut(tween(duration)) + slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(duration)) { it / 6 }
        },
    ) {
        fun openGame(mode: GameMode, arg: Long) = nav.navigate(Routes.game(mode, arg)) { launchSingleTop = true }

        composable(Routes.SPLASH) {
            var done by remember { mutableStateOf(false) }
            SplashScreen(reducedMotion = settings.reducedMotion) { done = true }
            LaunchedEffect(done, settingsLoaded) {
                if (done && settingsLoaded) {
                    val next = if (settings.tutorialDone) Routes.HOME else Routes.ONBOARDING
                    nav.navigate(next) { popUpTo(Routes.SPLASH) { inclusive = true } }
                }
            }
        }
        composable(Routes.ONBOARDING) {
            OnboardingScreen(onDone = {
                if (nav.previousBackStackEntry != null) {
                    nav.popBackStack()
                } else {
                    nav.navigate(Routes.HOME) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
                }
            })
        }
        composable(Routes.HOME) {
            HomeScreen(
                onPlay = { openGame(GameMode.CLASSIC, it.toLong()) },
                onDaily = { nav.navigate(Routes.DAILY) },
                onModes = { nav.navigate(Routes.MODES) },
                onLevels = { nav.navigate(Routes.LEVELS) },
                onAchievements = { nav.navigate(Routes.ACHIEVEMENTS) },
                onThemes = { nav.navigate(Routes.THEMES) },
                onShop = { nav.navigate(Routes.SHOP) },
                onSettings = { nav.navigate(Routes.SETTINGS) },
            )
        }
        composable(
            Routes.GAME,
            arguments = listOf(
                navArgument("mode") { type = NavType.StringType },
                navArgument("arg") { type = NavType.LongType },
            ),
        ) {
            GameScreen(
                onBack = { nav.popBackStack() },
                onNavigateNext = { mode, arg ->
                    nav.navigate(Routes.game(mode, arg)) {
                        popUpTo(Routes.GAME) { inclusive = true }
                    }
                },
                onHome = { nav.popBackStack(Routes.HOME, inclusive = false) },
                onShop = { nav.navigate(Routes.SHOP) },
            )
        }
        composable(Routes.LEVELS) {
            LevelSelectScreen(onBack = { nav.popBackStack() }, onPlay = { openGame(GameMode.CLASSIC, it.toLong()) })
        }
        composable(Routes.MODES) {
            ModesScreen(
                onBack = { nav.popBackStack() },
                onPlay = { mode, arg -> openGame(mode, arg) },
                onDaily = { nav.navigate(Routes.DAILY) },
            )
        }
        composable(Routes.DAILY) {
            DailyChallengeScreen(onBack = { nav.popBackStack() }, onPlay = { openGame(GameMode.DAILY, it) })
        }
        composable(Routes.ACHIEVEMENTS) { AchievementsScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.THEMES) { ThemesScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.SHOP) { ShopScreen(onBack = { nav.popBackStack() }, onThemes = { nav.navigate(Routes.THEMES) }) }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { nav.popBackStack() },
                onReplayTutorial = { nav.navigate(Routes.ONBOARDING) },
                onOpenDocument = { nav.navigate(Routes.document(it)) },
            )
        }
        composable(Routes.DOCUMENT, arguments = listOf(navArgument("doc") { type = NavType.StringType })) { entry ->
            DocumentScreen(entry.arguments?.getString("doc") ?: "privacy", onBack = { nav.popBackStack() })
        }
    }
}
