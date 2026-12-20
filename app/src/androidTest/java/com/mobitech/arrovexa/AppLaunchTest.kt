package com.mobitech.arrovexa

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppLaunchTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun packageNameIsCorrect() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        assertTrue(ctx.packageName.startsWith("com.mobitech.arrovexa"))
    }

    @Test
    fun splashShowsTheGameName() {
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Arrovexa").fetchSemanticsNodes().isNotEmpty() }
        assertEquals(true, compose.onAllNodesWithText("Arrovexa").fetchSemanticsNodes().isNotEmpty())
    }
}
