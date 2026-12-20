package com.mobitech.arrovexa.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.mobitech.arrovexa.data.entities.AchievementEntity
import com.mobitech.arrovexa.data.entities.CounterEntity
import com.mobitech.arrovexa.data.entities.DailyChallengeEntity
import com.mobitech.arrovexa.data.entities.LevelProgressEntity
import com.mobitech.arrovexa.data.entities.ModeStatsEntity
import com.mobitech.arrovexa.data.entities.RewardTransactionEntity
import com.mobitech.arrovexa.data.entities.SavedGameEntity
import com.mobitech.arrovexa.data.entities.UnlockedThemeEntity
import com.mobitech.arrovexa.data.entities.WalletEntity
import com.mobitech.arrovexa.game.rules.Economy
import kotlinx.coroutines.flow.Flow

@Dao
interface LevelProgressDao {
    @Query("SELECT * FROM level_progress ORDER BY level")
    fun observeAll(): Flow<List<LevelProgressEntity>>

    @Query("SELECT * FROM level_progress WHERE level = :level")
    suspend fun get(level: Int): LevelProgressEntity?

    @Query("SELECT COALESCE(MAX(level), 0) FROM level_progress")
    fun observeHighestCompleted(): Flow<Int>

    @Query("SELECT COALESCE(MAX(level), 0) FROM level_progress")
    suspend fun highestCompleted(): Int

    @Query("SELECT COUNT(*) FROM level_progress")
    suspend fun countCompleted(): Int

    @Query("SELECT COUNT(*) FROM level_progress WHERE perfect = 1")
    suspend fun countPerfect(): Int

    @Query("SELECT COUNT(*) FROM level_progress WHERE noHints = 1")
    suspend fun countNoHints(): Int

    @Query("SELECT COUNT(*) FROM level_progress WHERE stars = 3")
    suspend fun countThreeStars(): Int

    @Query("SELECT COUNT(*) FROM level_progress WHERE shaped = 1")
    suspend fun countShaped(): Int

    @Query("SELECT COALESCE(SUM(stars), 0) FROM level_progress")
    suspend fun totalStars(): Int

    @Query("SELECT COUNT(*) FROM level_progress WHERE level BETWEEN :from AND :to")
    suspend fun countInRange(from: Int, to: Int): Int

    @Upsert
    suspend fun upsert(entity: LevelProgressEntity)

    @Query("DELETE FROM level_progress")
    suspend fun clear()
}

@Dao
interface DailyChallengeDao {
    @Query("SELECT * FROM daily_challenges")
    fun observeAll(): Flow<List<DailyChallengeEntity>>

    @Query("SELECT epochDay FROM daily_challenges")
    suspend fun completedDays(): List<Long>

    @Query("SELECT * FROM daily_challenges WHERE epochDay = :day")
    suspend fun get(day: Long): DailyChallengeEntity?

    @Upsert
    suspend fun upsert(entity: DailyChallengeEntity)

    @Query("DELETE FROM daily_challenges")
    suspend fun clear()
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievements")
    fun observeAll(): Flow<List<AchievementEntity>>

    @Query("SELECT id FROM achievements")
    suspend fun unlockedIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: AchievementEntity): Long

    @Query("DELETE FROM achievements")
    suspend fun clear()
}

@Dao
interface SavedGameDao {
    @Query("SELECT * FROM saved_games WHERE slot = :slot")
    suspend fun get(slot: String): SavedGameEntity?

    @Query("SELECT * FROM saved_games WHERE slot = :slot")
    fun observe(slot: String): Flow<SavedGameEntity?>

    @Upsert
    suspend fun upsert(entity: SavedGameEntity)

    @Query("DELETE FROM saved_games WHERE slot = :slot")
    suspend fun delete(slot: String)

    @Query("DELETE FROM saved_games")
    suspend fun clear()
}

@Dao
interface ThemeDao {
    @Query("SELECT themeId FROM unlocked_themes")
    fun observeUnlocked(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM unlocked_themes")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: UnlockedThemeEntity): Long

    @Query("DELETE FROM unlocked_themes WHERE themeId NOT IN ('classic', 'midnight')")
    suspend fun resetToFree()
}

@Dao
interface ModeStatsDao {
    @Query("SELECT * FROM mode_stats")
    fun observeAll(): Flow<List<ModeStatsEntity>>

    @Query("SELECT * FROM mode_stats WHERE mode = :mode")
    suspend fun get(mode: String): ModeStatsEntity?

    @Upsert
    suspend fun upsert(entity: ModeStatsEntity)

    @Query("DELETE FROM mode_stats")
    suspend fun clear()
}

@Dao
interface CounterDao {
    @Query("SELECT COALESCE((SELECT value FROM counters WHERE name = :name), 0)")
    suspend fun get(name: String): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: CounterEntity): Long

    @Query("UPDATE counters SET value = value + :delta WHERE name = :name")
    suspend fun add(name: String, delta: Long)

    @Query("UPDATE counters SET value = MAX(value, :candidate) WHERE name = :name")
    suspend fun max(name: String, candidate: Long)

    @Transaction
    suspend fun increment(name: String, delta: Long = 1) {
        insertIgnore(CounterEntity(name, 0))
        add(name, delta)
    }

    @Transaction
    suspend fun recordMax(name: String, candidate: Long) {
        insertIgnore(CounterEntity(name, 0))
        max(name, candidate)
    }

    @Query("DELETE FROM counters")
    suspend fun clear()
}

/**
 * Wallet and reward ledger. All balance changes run inside a transaction together with the
 * ledger entry, so a reward can never be applied twice or half-applied.
 */
@Dao
abstract class WalletDao {
    @Query("SELECT * FROM wallet WHERE id = 0")
    abstract fun observe(): Flow<WalletEntity?>

    @Query("SELECT * FROM wallet WHERE id = 0")
    abstract suspend fun get(): WalletEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertWallet(entity: WalletEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertTransaction(entity: RewardTransactionEntity): Long

    @Query("SELECT COUNT(*) FROM reward_transactions WHERE `key` = :key")
    abstract suspend fun hasTransaction(key: String): Int

    @Query(
        "UPDATE wallet SET coins = coins + :coins, hints = hints + :hints, undos = undos + :undos, " +
            "extraLives = extraLives + :lives, lifetimeCoins = lifetimeCoins + MAX(:coins, 0) WHERE id = 0",
    )
    protected abstract suspend fun adjust(coins: Int, hints: Int, undos: Int, lives: Int)

    @Query("UPDATE wallet SET hints = hints - 1 WHERE id = 0 AND hints > 0")
    protected abstract suspend fun decrementHint(): Int

    @Query("UPDATE wallet SET undos = undos - 1 WHERE id = 0 AND undos > 0")
    protected abstract suspend fun decrementUndo(): Int

    @Query("UPDATE wallet SET extraLives = extraLives - 1 WHERE id = 0 AND extraLives > 0")
    protected abstract suspend fun decrementLife(): Int

    @Query("UPDATE wallet SET coins = coins - :amount WHERE id = 0 AND coins >= :amount")
    protected abstract suspend fun deductCoins(amount: Int): Int

    @Query("DELETE FROM reward_transactions")
    protected abstract suspend fun clearTransactions()

    @Query("DELETE FROM wallet")
    protected abstract suspend fun clearWallet()

    suspend fun ensureWallet() {
        insertWallet(defaultWallet())
    }

    /** Applies [tx] once. Returns false if a reward with the same key was already granted. */
    @Transaction
    open suspend fun grantOnce(tx: RewardTransactionEntity): Boolean {
        ensureWallet()
        if (insertTransaction(tx) == -1L) return false
        adjust(tx.coins, tx.hints, tx.undos, tx.lives)
        return true
    }

    /** Spends coins for goods, atomically. Returns false if the balance is too low. */
    @Transaction
    open suspend fun purchase(tx: RewardTransactionEntity, price: Int): Boolean {
        ensureWallet()
        if (deductCoins(price) == 0) return false
        insertTransaction(tx)
        adjust(0, tx.hints, tx.undos, tx.lives)
        return true
    }

    @Transaction
    open suspend fun spendCoins(amount: Int): Boolean {
        ensureWallet()
        return deductCoins(amount) > 0
    }

    @Transaction
    open suspend fun useHint(): Boolean {
        ensureWallet()
        return decrementHint() > 0
    }

    @Transaction
    open suspend fun useUndo(): Boolean {
        ensureWallet()
        return decrementUndo() > 0
    }

    @Transaction
    open suspend fun useExtraLife(): Boolean {
        ensureWallet()
        return decrementLife() > 0
    }

    @Transaction
    open suspend fun reset() {
        clearTransactions()
        clearWallet()
        insertWallet(defaultWallet())
    }

    companion object {
        fun defaultWallet() = WalletEntity(
            id = 0,
            coins = Economy.STARTING_COINS,
            hints = Economy.STARTING_HINTS,
            undos = Economy.STARTING_UNDOS,
            extraLives = 0,
            lifetimeCoins = 0,
        )
    }
}
