package com.mobitech.arrovexa

import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2

/**
 * Fresh CI emulators often show "System UI / Launcher isn't responding" dialogs that cover the app.
 * These helpers dismiss them while waiting for the app's own UI.
 */
object SystemDialogs {
    private val buttons = listOf("Wait", "OK", "Close app", "Got it")

    fun dismiss(device: UiDevice) {
        val anr = device.findObject(By.textContains("isn't responding")) ?: device.findObject(By.textContains("keeps stopping"))
        if (anr != null) {
            buttons.firstNotNullOfOrNull { device.findObject(By.text(it)) }?.click()
            Thread.sleep(500)
        }
    }

    fun waitForAny(device: UiDevice, texts: List<String>, timeout: Long): UiObject2? {
        val end = System.currentTimeMillis() + timeout
        while (System.currentTimeMillis() < end) {
            dismiss(device)
            for (t in texts) device.findObject(By.text(t))?.let { return it }
            Thread.sleep(400)
        }
        return null
    }

    fun waitFor(device: UiDevice, text: String, timeout: Long): UiObject2? = waitForAny(device, listOf(text), timeout)
}
