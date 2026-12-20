package com.mobitech.arrovexa

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppLaunchTest {
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    @Test
    fun packageNameIsCorrect() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        assertTrue(ctx.packageName.startsWith("com.mobitech.arrovexa"))
    }

    @Test
    fun appStartsAndReachesTutorialOrHome() {
        ActivityScenario.launch(MainActivity::class.java).use {
            val reached = device.wait(Until.findObject(By.text("Skip")), 15_000)
                ?: device.wait(Until.findObject(By.text("Play")), 15_000)
            assertNotNull("Neither the tutorial nor the home screen appeared", reached)
        }
    }
}
