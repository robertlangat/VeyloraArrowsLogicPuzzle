package com.mobitech.arrovexa.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Best result for each classic level. */
@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val level: Int,
    val stars: Int,
    val bestAccuracy: Int,
    val perfect: Boolean,
    val noHints: Boolean,
    val shaped: Boolean,
    val firstCompletedAt: Long,
    val lastPlayedAt: Long,
    val plays: Int,
)

@Entity(tableName = "daily_challenges")
data class DailyChallengeEntity(
    @PrimaryKey val epochDay: Long,
    val stars: Int,
    val completedAt: Long,
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val unlockedAt: Long,
)

/**
 * Every coin, hint, undo or life ever granted, keyed by a unique reward key such as
 * `level:42` or `daily:20500`. The primary key makes each reward claimable exactly once,
 * no matter how often a screen is recreated, a callback fires or the app restarts.
 */
@Entity(tableName = "reward_transactions")
data class RewardTransactionEntity(
    @PrimaryKey val key: String,
    val source: String,
    val coins: Int,
    val hints: Int,
    val undos: Int,
    val lives: Int,
    val createdAt: Long,
)

@Entity(tableName = "wallet")
data class WalletEntity(
    @PrimaryKey val id: Int = 0,
    val coins: Int,
    val hints: Int,
    val undos: Int,
    val extraLives: Int,
    val lifetimeCoins: Int,
)

/** A resumable in-progress puzzle for one game mode. */
@Entity(tableName = "saved_games")
data class SavedGameEntity(
    @PrimaryKey val slot: String,
    val puzzleKey: String,
    val arg: Long,
    val snapshot: String,
    val updatedAt: Long,
)

@Entity(tableName = "unlocked_themes")
data class UnlockedThemeEntity(
    @PrimaryKey val themeId: String,
    val unlockedAt: Long,
)

/** Per-mode progress: completed puzzles, next index, best record and current endless run. */
@Entity(tableName = "mode_stats")
data class ModeStatsEntity(
    @PrimaryKey val mode: String,
    val completed: Int = 0,
    val nextIndex: Int = 1,
    val best: Int = 0,
    val currentRun: Int = 0,
    val runSeed: Long = 0,
)

/** Simple named counters for lifetime statistics (arrows cleared, hints used...). */
@Entity(tableName = "counters")
data class CounterEntity(
    @PrimaryKey val name: String,
    val value: Long,
)
