package com.mobitech.arrovexa.game

import com.mobitech.arrovexa.game.levels.ModePuzzles
import com.mobitech.arrovexa.game.rules.Achievements
import com.mobitech.arrovexa.game.rules.DailyChallengeRules
import com.mobitech.arrovexa.game.rules.DailyLoginRules
import com.mobitech.arrovexa.game.rules.Economy
import com.mobitech.arrovexa.game.rules.PlayerStats
import com.mobitech.arrovexa.game.rules.StarRating
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {

    @Test
    fun starRatings() {
        assertEquals(3, StarRating.stars(mistakes = 0, hintsUsed = 0))
        assertEquals(2, StarRating.stars(mistakes = 0, hintsUsed = 2))
        assertEquals(2, StarRating.stars(mistakes = 1, hintsUsed = 0))
        assertEquals(2, StarRating.stars(mistakes = 1, hintsUsed = 3))
        assertEquals(1, StarRating.stars(mistakes = 2, hintsUsed = 0))
        assertEquals(1, StarRating.stars(mistakes = 5, hintsUsed = 1))
    }

    @Test
    fun levelRewards() {
        assertEquals(20, Economy.classicLevelCoins(0))
        assertEquals(10, Economy.classicLevelCoins(1))
        assertEquals(10, Economy.classicLevelCoins(2))
        assertEquals(50, Economy.DAILY_CHALLENGE)
        assertEquals(30, Economy.EXPERT_PUZZLE)
        assertEquals(100, Economy.CHAPTER_COMPLETE)
        assertEquals(5, Economy.STARTING_HINTS)
    }

    @Test
    fun loginCalendarAdvancesResetsAndWraps() {
        assertEquals(1, DailyLoginRules.claimableDay(null, 0, 100))
        assertNull(DailyLoginRules.claimableDay(100, 1, 100)) // already claimed today
        assertEquals(2, DailyLoginRules.claimableDay(99, 1, 100))
        assertEquals(1, DailyLoginRules.claimableDay(97, 3, 100)) // missed a day
        assertEquals(1, DailyLoginRules.claimableDay(99, 7, 100)) // wraps after day 7
        assertEquals(200, DailyLoginRules.rewardFor(7).coins)
        assertTrue(DailyLoginRules.rewardFor(7).special)
        assertEquals(2, DailyLoginRules.rewardFor(4).hints)
        assertEquals(3, DailyLoginRules.rewardFor(6).hints)
        assertEquals(listOf(20, 30, 50, 0, 100, 0, 200), DailyLoginRules.schedule.map { it.coins })
    }

    @Test
    fun dailyChallengeStreaksAndTrophies() {
        val done = setOf(10L, 11L, 12L, 14L, 15L)
        assertEquals(2, DailyChallengeRules.currentStreak(done, 15))
        assertEquals(2, DailyChallengeRules.currentStreak(done, 16)) // today not played yet
        assertEquals(0, DailyChallengeRules.currentStreak(done, 17))
        assertEquals(3, DailyChallengeRules.longestStreak(done))
        assertTrue(DailyChallengeRules.monthComplete(10L..12L, done))
        assertFalse(DailyChallengeRules.monthComplete(10L..15L, done))
        assertFalse(DailyChallengeRules.isPlayable(18, 17))
    }

    @Test
    fun dailyDifficultyRisesThroughTheWeek() {
        // 1970-01-05 (epoch day 4) was a Monday
        assertEquals(0, ModePuzzles.dayOfWeek(4))
        assertEquals(6, ModePuzzles.dayOfWeek(10))
        assertTrue(ModePuzzles.dailyDifficulty(10) > ModePuzzles.dailyDifficulty(4))
    }

    @Test
    fun achievementsUnlockAtTheirTargets() {
        assertTrue(Achievements.all.size >= 30)
        assertEquals(Achievements.all.size, Achievements.all.map { it.id }.toSet().size)
        val none = Achievements.newlyUnlocked(PlayerStats(), emptySet())
        assertTrue(none.isEmpty())
        val first = Achievements.newlyUnlocked(PlayerStats(levelsCompleted = 1), emptySet()).map { it.id }
        assertEquals(listOf("first_escape"), first)
        val ten = Achievements.newlyUnlocked(PlayerStats(levelsCompleted = 10), setOf("first_escape")).map { it.id }
        assertEquals(listOf("getting_started"), ten)
        // the two free themes never count as unlocking a new one
        assertFalse(Achievements.byId("first_theme")!!.isUnlocked(PlayerStats(themesUnlocked = 2, themesPurchased = 0)))
        assertTrue(Achievements.byId("first_theme")!!.isUnlocked(PlayerStats(themesUnlocked = 3, themesPurchased = 1)))
        val collector = Achievements.byId("collector")!!
        assertFalse(collector.isUnlocked(PlayerStats(themesUnlocked = 9)))
        assertTrue(collector.isUnlocked(PlayerStats(themesUnlocked = 10)))
        assertTrue(Achievements.byId("coin_master")!!.isUnlocked(PlayerStats(lifetimeCoins = 10_000)))
        assertTrue(Achievements.byId("daily_champion")!!.isUnlocked(PlayerStats(bestDailyStreak = 7)))
    }
}
