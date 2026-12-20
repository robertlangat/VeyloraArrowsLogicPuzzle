package com.mobitech.arrovexa

import com.mobitech.arrovexa.domain.repositories.Reward
import com.mobitech.arrovexa.game.rules.Economy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ThemesAndLoginTest {
    private lateinit var env: TestEnv

    @Before
    fun setUp() {
        env = TestEnv()
    }

    @After
    fun tearDown() = env.close()

    @Test
    fun freeThemesAreAlwaysUnlocked() = runBlocking {
        val unlocked = env.repo.unlockedThemes.first()
        assertTrue("classic" in unlocked && "midnight" in unlocked)
    }

    @Test
    fun themeUnlockCostsCoinsAndSelectionPersists() = runBlocking {
        assertFalse(env.repo.unlockTheme("ocean", Economy.PRICE_THEME_BASIC))
        env.repo.grant(Reward("gift", "test", coins = 350))
        assertTrue(env.repo.unlockTheme("ocean", Economy.PRICE_THEME_BASIC))
        assertEquals(50, env.repo.wallet.first().coins)
        assertTrue("ocean" in env.repo.unlockedThemes.first())
        env.prefs.setSelectedTheme("ocean")
        assertEquals("ocean", env.prefs.currentSettings().selectedTheme)
        // unlocking again is free and changes nothing
        assertTrue(env.repo.unlockTheme("ocean", 0))
        assertEquals(50, env.repo.wallet.first().coins)
    }

    @Test
    fun freshLookNeedsABoughtTheme() = runBlocking {
        assertTrue(env.achievements.check().none { it.id == "first_theme" })
        env.repo.grant(Reward("gift", "test", coins = 300))
        env.repo.unlockTheme("forest", Economy.PRICE_THEME_BASIC)
        assertTrue(env.achievements.check().any { it.id == "first_theme" })
    }

    @Test
    fun settingsPersist() = runBlocking {
        env.prefs.setSound(false)
        env.prefs.setReducedMotion(true)
        env.prefs.setLanguage("sw")
        val s = env.prefs.currentSettings()
        assertFalse(s.sound)
        assertTrue(s.reducedMotion)
        assertEquals("sw", s.language)
    }

    @Test
    fun loginRewardIsClaimableOncePerDay() = runBlocking {
        val day1 = env.login.claim()
        assertNotNull(day1)
        assertEquals(1, day1!!.day)
        assertNull(env.login.claim())
        assertEquals(20, env.repo.wallet.first().coins)

        env.time.day += 1
        assertEquals(2, env.login.claim()!!.day)
        assertEquals(50, env.repo.wallet.first().coins)

        env.time.day += 2 // missed a day
        assertEquals(1, env.login.claim()!!.day)
    }

    @Test
    fun resetClearsProgressButKeepsSettings() = runBlocking {
        env.prefs.setMusic(false)
        env.repo.grant(Reward("gift", "test", coins = 999))
        env.repo.resetAllProgress()
        assertEquals(0, env.repo.wallet.first().coins)
        assertEquals(Economy.STARTING_HINTS, env.repo.wallet.first().hints)
        assertFalse(env.prefs.currentSettings().music)
        // a reward granted before the reset can be earned again afterwards
        assertTrue(env.repo.grant(Reward("gift", "test", coins = 1)))
    }
}
