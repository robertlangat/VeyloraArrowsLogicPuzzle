package com.mobitech.arrovexa.domain.repositories

import com.mobitech.arrovexa.data.entities.DailyChallengeEntity
import com.mobitech.arrovexa.data.entities.LevelProgressEntity
import com.mobitech.arrovexa.data.entities.ModeStatsEntity
import com.mobitech.arrovexa.data.entities.SavedGameEntity
import com.mobitech.arrovexa.domain.models.GameMode
import com.mobitech.arrovexa.domain.models.Wallet
import com.mobitech.arrovexa.game.engine.Puzzle
import com.mobitech.arrovexa.game.rules.PlayerStats
import kotlinx.coroutines.flow.Flow

/** Loads puzzles for every game mode. Implementations must do heavy work off the main thread. */
interface PuzzleSource {
    suspend fun classic(level: Int): Puzzle
    suspend fun daily(epochDay: Long): Puzzle
    suspend fun relax(index: Int): Puzzle
    suspend fun expert(index: Int): Puzzle
    suspend fun endless(runSeed: Long, step: Int): Puzzle
    suspend fun tutorial(): Puzzle
}

/** A reward to be granted once under a unique key. */
data class Reward(val key: String, val source: String, val coins: Int = 0, val hints: Int = 0, val undos: Int = 0, val lives: Int = 0)

interface GameRepository {
    val wallet: Flow<Wallet>
    val levelProgress: Flow<List<LevelProgressEntity>>
    val highestCompletedLevel: Flow<Int>
    val dailyChallenges: Flow<List<DailyChallengeEntity>>
    val unlockedAchievements: Flow<List<String>>
    val unlockedThemes: Flow<List<String>>
    val modeStats: Flow<List<ModeStatsEntity>>

    suspend fun grant(reward: Reward): Boolean
    suspend fun purchase(key: String, price: Int, hints: Int = 0, undos: Int = 0, lives: Int = 0): Boolean
    suspend fun spendCoins(amount: Int): Boolean
    suspend fun useHint(): Boolean
    suspend fun useUndo(): Boolean
    suspend fun useExtraLife(): Boolean
    suspend fun unlockTheme(themeId: String, price: Int): Boolean

    suspend fun levelProgress(level: Int): LevelProgressEntity?
    suspend fun saveLevelProgress(entity: LevelProgressEntity)
    suspend fun countCompletedInRange(range: IntRange): Int
    suspend fun saveDailyResult(epochDay: Long, stars: Int)
    suspend fun dailyCompletedDays(): Set<Long>

    suspend fun modeStats(mode: GameMode): ModeStatsEntity
    suspend fun saveModeStats(entity: ModeStatsEntity)

    suspend fun savedGame(mode: GameMode): SavedGameEntity?
    fun observeSavedGame(mode: GameMode): Flow<SavedGameEntity?>
    suspend fun saveGame(mode: GameMode, puzzleKey: String, arg: Long, snapshot: String)
    suspend fun clearSavedGame(mode: GameMode)

    suspend fun incrementCounter(name: String, delta: Long = 1)
    suspend fun recordMaxCounter(name: String, value: Long)
    suspend fun counter(name: String): Long

    suspend fun playerStats(): PlayerStats
    suspend fun unlockAchievements(ids: List<String>): List<String>

    suspend fun resetAllProgress()
}
