package com.mobitech.arrovexa

import android.graphics.Point
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Walks through the real app on a device and captures store screenshots into
 * Android/data/<package>/files/screenshots. Also acts as a navigation smoke test.
 */
@RunWith(AndroidJUnit4::class)
class StoreScreenshotTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val dir = File(instrumentation.targetContext.getExternalFilesDir(null), "screenshots").apply { mkdirs() }

    private fun shot(name: String, settle: Long = 1200) {
        Thread.sleep(settle)
        device.takeScreenshot(File(dir, "$name.png"))
    }

    private fun waitText(text: String, timeout: Long = 20_000) =
        SystemDialogs.waitFor(device, text, timeout).also { assertNotNull("'$text' not found", it) }!!

    private fun clickText(text: String) {
        SystemDialogs.dismiss(device)
        waitText(text).click()
    }

    /** Goes back one screen (in-app back arrow when present) and waits for [expected]. */
    private fun backTo(expected: String) {
        SystemDialogs.dismiss(device)
        val arrow = device.findObject(By.desc("Back"))
        if (arrow != null) arrow.click() else device.pressBack()
        waitText(expected, 30_000)
    }

    @Test
    fun captureStoreScreens() {
        ActivityScenario.launch(MainActivity::class.java).use {
            // splash
            SystemDialogs.dismiss(device)
            shot("00_splash", 700)
            val skip = SystemDialogs.waitFor(device, "Skip", 20_000)
            if (skip != null) {
                shot("01_tutorial", 300)
                skip.click()
            }
            waitText("Play")
            shot("02_home")

            clickText("Play")
            waitText("Hint")
            shot("03_level_1", 1500)
            backTo("Game modes")

            clickText("Game modes")
            waitText("Endless")
            shot("04_game_modes")
            clickText("Expert")
            waitText("Hint", 30_000)
            shot("05_expert_board", 2000)
            // pinch-free zoom check: double check the board is interactive by tapping its centre
            val size = Point(device.displayWidth, device.displayHeight)
            SystemDialogs.dismiss(device)
            device.click(size.x / 2, size.y / 2)
            shot("06_expert_after_tap", 1200)
            backTo("Relax")

            clickText("Relax")
            waitText("Hint", 30_000)
            shot("07_relax_board", 2000)
            backTo("Endless")
            backTo("Game modes")

            clickText("Daily Challenge")
            waitText("Today's challenge")
            shot("08_daily_calendar")
            backTo("Themes")

            clickText("Themes")
            waitText("Midnight")
            shot("09_themes")
            backTo("Achievements")

            clickText("Achievements")
            waitText("First Escape")
            shot("10_achievements")
            backTo("Levels")

            clickText("Levels")
            waitText("Chapter 1")
            shot("11_levels")
            backTo("Shop")

            clickText("Shop")
            waitText("Power-ups")
            shot("12_shop")
            backTo("Settings")

            clickText("Settings")
            waitText("Sound effects")
            shot("13_settings")
        }
    }
}
