package com.mobitech.arrovexa

import com.mobitech.arrovexa.domain.models.GameMode
import com.mobitech.arrovexa.domain.repositories.Reward
import com.mobitech.arrovexa.domain.usecases.PuzzleOutcome
import com.mobitech.arrovexa.game.engine.PuzzleSession
import com.mobitech.arrovexa.game.engine.SessionRules
import com.mobitech.arrovexa.game.engine.SessionSnapshot
import com.mobitech.arrovexa.game.levels.HandcraftedLevels
import com.mobitech.arrovexa.game.levels.LevelCatalog
import com.mobitech.arrovexa.game.rules.Economy
import com.mobitech.arrovexa.game.solver.PuzzleSolver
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
class PersistenceAndRewardsTest {
    private lateinit var env: TestEnv

    @Before
    fun setUp() {
        env = TestEnv()
    }

    @After
    fun tearDown() = env.close()

    private fun outcome(level: Int, mistakes: Int = 0, hints: Int = 0) = PuzzleOutcome(
        mode = GameMode.CLASSIC,
        arg = level.toLong(),
        puzzle = HandcraftedLevels.level(minOf(level, HandcraftedLevels.count)),
        mistakes = mistakes,
        hintsUsed = hints,
        accuracy = 100,
        usedExtraLife = false,
    )

    @Test
    fun newPlayersStartWithFiveHints() = runBlocking {
        env.db.walletDao().ensureWallet()
        val w = env.repo.wallet.first()
        assertEquals(Economy.STARTING_HINTS, w.hints)
        assertEquals(Economy.STARTING_UNDOS, w.undos)
        assertEquals(0, w.coins)
    }

    @Test
    fun sameRewardKeyIsGrantedOnlyOnce() = runBlocking {
        assertTrue(env.repo.grant(Reward("ad:abc", "ad", coins = 50)))
        assertFalse(env.repo.grant(Reward("ad:abc", "ad", coins = 50)))
        assertFalse(env.repo.grant(Reward("ad:abc", "ad", coins = 50)))
        assertEquals(50, env.repo.wallet.first().coins)
        assertEquals(50, env.repo.wallet.first().lifetimeCoins)
    }

    @Test
    fun replayingALevelDoesNotPayTwice() = runBlocking {
        val first = env.complete(outcome(1))
        assertEquals(Economy.LEVEL_PERFECT_TOTAL, first.coins)
        assertTrue(first.firstClear)
        val second = env.complete(outcome(1))
        assertEquals(0, second.coins)
        assertFalse(second.firstClear)
        assertEquals(Economy.LEVEL_PERFECT_TOTAL, env.repo.wallet.first().coins)
    }

    @Test
    fun bestStarRatingIsKept() = runBlocking {
        assertEquals(1, env.complete(outcome(2, mistakes = 2)).stars)
        assertEquals(Economy.LEVEL_COMPLETE, env.repo.wallet.first().coins)
        assertEquals(3, env.complete(outcome(2)).stars)
        assertEquals(3, env.repo.levelProgress(2)!!.stars)
        env.complete(outcome(2, mistakes = 3))
        assertEquals(3, env.repo.levelProgress(2)!!.stars)
    }

    @Test
    fun chapterBonusIsPaidOnceWhenAChapterIsFinished() = runBlocking {
        var bonus = 0
        for (l in 1..LevelCatalog.LEVELS_PER_CHAPTER) bonus += env.complete(outcome(l, mistakes = 1)).chapterBonus
        assertEquals(Economy.CHAPTER_COMPLETE, bonus)
        assertEquals(0, env.complete(outcome(5)).chapterBonus)
        val expected = LevelCatalog.LEVELS_PER_CHAPTER * Economy.LEVEL_COMPLETE + Economy.CHAPTER_COMPLETE
        assertEquals(expected, env.repo.wallet.first().coins)
        // free hints every 10 first-time clears: levels 10 and 20
        assertEquals(Economy.STARTING_HINTS + 2, env.repo.wallet.first().hints)
    }

    @Test
    fun dailyChallengeRewardCannotBeClaimedTwice() = runBlocking {
        val o = outcome(1).copy(mode = GameMode.DAILY, arg = 20_300L)
        assertEquals(Economy.DAILY_CHALLENGE, env.complete(o).coins)
        assertEquals(0, env.complete(o).coins)
        assertEquals(setOf(20_300L), env.repo.dailyCompletedDays())
    }

    @Test
    fun firstLevelUnlocksFirstEscapeAchievement() = runBlocking {
        val r = env.complete(outcome(1))
        assertTrue(r.newAchievements.any { it.id == "first_escape" })
        assertTrue("first_escape" in env.repo.unlockedAchievements.first())
        // already unlocked: not reported again
        assertTrue(env.complete(outcome(2)).newAchievements.none { it.id == "first_escape" })
    }

    @Test
    fun unfinishedPuzzleIsRestoredExactly() = runBlocking {
        val puzzle = LevelCatalog.generate(42)
        val session = PuzzleSession(puzzle, SessionRules.CLASSIC)
        PuzzleSolver.solve(puzzle).order.take(4).forEach { session.tap(it) }
        session.consumeHint()
        env.repo.saveGame(GameMode.CLASSIC, puzzle.key, 42, session.snapshot().encode())

        val saved = env.repo.savedGame(GameMode.CLASSIC)
        assertNotNull(saved)
        assertEquals(puzzle.key, saved!!.puzzleKey)
        val restored = PuzzleSession.restore(puzzle, SessionRules.CLASSIC, SessionSnapshot.decode(saved.snapshot)!!)
        assertEquals(session.removed, restored.removed)
        assertEquals(session.lives, restored.lives)
        assertEquals(session.hintsUsed, restored.hintsUsed)

        env.repo.clearSavedGame(GameMode.CLASSIC)
        assertNull(env.repo.savedGame(GameMode.CLASSIC))
    }

    @Test
    fun consumablesNeverGoNegative() = runBlocking {
        env.db.walletDao().ensureWallet()
        repeat(Economy.STARTING_HINTS) { assertTrue(env.repo.useHint()) }
        assertFalse(env.repo.useHint())
        assertEquals(0, env.repo.wallet.first().hints)
        assertFalse(env.repo.useExtraLife())
        assertFalse(env.repo.purchase("shop:hint", Economy.PRICE_HINT, hints = 1))
        env.repo.grant(Reward("gift", "test", coins = 60))
        assertTrue(env.repo.purchase("shop:hint", Economy.PRICE_HINT, hints = 1))
        assertEquals(10, env.repo.wallet.first().coins)
        assertEquals(1, env.repo.wallet.first().hints)
    }
}
