package com.mobitech.arrovexa.data.repository

import com.mobitech.arrovexa.data.database.ArrovexaDatabase
import com.mobitech.arrovexa.data.entities.AchievementEntity
import com.mobitech.arrovexa.data.entities.DailyChallengeEntity
import com.mobitech.arrovexa.data.entities.LevelProgressEntity
import com.mobitech.arrovexa.data.entities.ModeStatsEntity
import com.mobitech.arrovexa.data.entities.RewardTransactionEntity
import com.mobitech.arrovexa.data.entities.SavedGameEntity
import com.mobitech.arrovexa.data.entities.UnlockedThemeEntity
import com.mobitech.arrovexa.data.preferences.PreferencesStore
import com.mobitech.arrovexa.domain.models.GameMode
import com.mobitech.arrovexa.domain.models.Wallet
import com.mobitech.arrovexa.domain.repositories.GameRepository
import com.mobitech.arrovexa.domain.repositories.Reward
import com.mobitech.arrovexa.game.levels.LevelCatalog
import com.mobitech.arrovexa.game.rules.DailyChallengeRules
import com.mobitech.arrovexa.game.rules.PlayerStats
import com.mobitech.arrovexa.ui.themes.ThemeCatalog
import com.mobitech.arrovexa.utils.Dates
import com.mobitech.arrovexa.utils.TimeProvider
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

object Counters {
    const val ARROWS_CLEARED = "arrows_cleared"
    const val HINTS_USED = "hints_used"
    const val UNDOS_USED = "undos_used"
    const val COMEBACKS = "comebacks"
    const val LOGIN_STREAK_BEST = "login_streak_best"
    const val PUZZLES_PLAYED = "puzzles_played"
}

@Singleton
class RoomGameRepository @Inject constructor(
    private val db: ArrovexaDatabase,
    private val prefs: PreferencesStore,
    private val time: TimeProvider,
) : GameRepository {
    private val walletDao = db.walletDao()

    override val wallet: Flow<Wallet> = walletDao.observe().map { w ->
        if (w == null) Wallet() else Wallet(w.coins, w.hints, w.undos, w.extraLives, w.lifetimeCoins)
    }
    override val levelProgress = db.levelProgressDao().observeAll()
    override val highestCompletedLevel = db.levelProgressDao().observeHighestCompleted()
    override val dailyChallenges = db.dailyChallengeDao().observeAll()
    override val unlockedAchievements: Flow<List<String>> = db.achievementDao().observeAll().map { l -> l.map { it.id } }
    override val unlockedThemes: Flow<List<String>> = db.themeDao().observeUnlocked().map { (it + FREE_THEMES).distinct() }
    override val modeStats = db.modeStatsDao().observeAll()

    private fun tx(r: Reward) = RewardTransactionEntity(r.key, r.source, r.coins, r.hints, r.undos, r.lives, time.now())

    override suspend fun grant(reward: Reward): Boolean = walletDao.grantOnce(tx(reward))

    override suspend fun purchase(key: String, price: Int, hints: Int, undos: Int, lives: Int): Boolean =
        walletDao.purchase(tx(Reward("$key:${time.now()}", "shop", -price, hints, undos, lives)), price)

    override suspend fun spendCoins(amount: Int): Boolean = walletDao.spendCoins(amount)
    override suspend fun useHint(): Boolean = walletDao.useHint()
    override suspend fun useUndo(): Boolean = walletDao.useUndo()
    override suspend fun useExtraLife(): Boolean = walletDao.useExtraLife()

    override suspend fun unlockTheme(themeId: String, price: Int): Boolean = db.withTransaction {
        if (themeId in FREE_THEMES) return@withTransaction true
        if (price > 0 && !walletDao.spendCoins(price)) return@withTransaction false
        db.themeDao().insert(UnlockedThemeEntity(themeId, time.now()))
        true
    }

    override suspend fun levelProgress(level: Int) = db.levelProgressDao().get(level)
    override suspend fun saveLevelProgress(entity: LevelProgressEntity) = db.levelProgressDao().upsert(entity)
    override suspend fun countCompletedInRange(range: IntRange): Int = db.levelProgressDao().countInRange(range.first, range.last)

    override suspend fun saveDailyResult(epochDay: Long, stars: Int) {
        val existing = db.dailyChallengeDao().get(epochDay)
        if (existing == null || existing.stars < stars) {
            db.dailyChallengeDao().upsert(DailyChallengeEntity(epochDay, stars, existing?.completedAt ?: time.now()))
        }
    }

    override suspend fun dailyCompletedDays(): Set<Long> = db.dailyChallengeDao().completedDays().toSet()

    override suspend fun modeStats(mode: GameMode): ModeStatsEntity =
        db.modeStatsDao().get(mode.name) ?: ModeStatsEntity(mode.name)

    override suspend fun saveModeStats(entity: ModeStatsEntity) = db.modeStatsDao().upsert(entity)

    override suspend fun savedGame(mode: GameMode) = db.savedGameDao().get(mode.saveSlot)
    override fun observeSavedGame(mode: GameMode) = db.savedGameDao().observe(mode.saveSlot)

    override suspend fun saveGame(mode: GameMode, puzzleKey: String, arg: Long, snapshot: String) =
        db.savedGameDao().upsert(SavedGameEntity(mode.saveSlot, puzzleKey, arg, snapshot, time.now()))

    override suspend fun clearSavedGame(mode: GameMode) = db.savedGameDao().delete(mode.saveSlot)

    override suspend fun incrementCounter(name: String, delta: Long) = db.counterDao().increment(name, delta)
    override suspend fun recordMaxCounter(name: String, value: Long) = db.counterDao().recordMax(name, value)
    override suspend fun counter(name: String): Long = db.counterDao().get(name)

    override suspend fun playerStats(): PlayerStats {
        val lp = db.levelProgressDao()
        val days = dailyCompletedDays()
        val highest = lp.highestCompleted()
        val chapters = (1..LevelCatalog.chapterCount).count { c ->
            val r = LevelCatalog.chapterRange(c)
            r.last <= highest && lp.countInRange(r.first, r.last) == LevelCatalog.LEVELS_PER_CHAPTER
        }
        val months = days.map { Dates.monthOf(it) }.distinct().count { m ->
            DailyChallengeRules.monthComplete(Dates.monthDays(m), days)
        }
        val w = walletDao.get()
        val modes = db.modeStatsDao()
        return PlayerStats(
            levelsCompleted = lp.countCompleted(),
            perfectLevels = lp.countPerfect(),
            noHintLevels = lp.countNoHints(),
            threeStarLevels = lp.countThreeStars(),
            totalStars = lp.totalStars(),
            chaptersCompleted = chapters,
            arrowsCleared = counter(Counters.ARROWS_CLEARED).toInt(),
            dailyCompleted = days.size,
            bestDailyStreak = DailyChallengeRules.longestStreak(days),
            monthlyTrophies = months,
            expertCompleted = modes.get(GameMode.EXPERT.name)?.completed ?: 0,
            relaxCompleted = modes.get(GameMode.RELAX.name)?.completed ?: 0,
            endlessBest = modes.get(GameMode.ENDLESS.name)?.best ?: 0,
            themesUnlocked = (db.themeDao().count() + FREE_THEMES.size).coerceAtMost(ThemeCatalog.all.size),
            themesPurchased = db.themeDao().count(),
            totalThemes = ThemeCatalog.all.size,
            coins = w?.coins ?: 0,
            lifetimeCoins = w?.lifetimeCoins ?: 0,
            hintsUsed = counter(Counters.HINTS_USED).toInt(),
            loginStreakBest = counter(Counters.LOGIN_STREAK_BEST).toInt(),
            undosUsed = counter(Counters.UNDOS_USED).toInt(),
            comebacks = counter(Counters.COMEBACKS).toInt(),
            shapeLevelsCompleted = lp.countShaped(),
        )
    }

    override suspend fun unlockAchievements(ids: List<String>): List<String> {
        val now = time.now()
        return ids.filter { db.achievementDao().insert(AchievementEntity(it, now)) != -1L }
    }

    override suspend fun resetAllProgress() {
        db.withTransaction {
            db.levelProgressDao().clear()
            db.dailyChallengeDao().clear()
            db.achievementDao().clear()
            db.savedGameDao().clear()
            db.modeStatsDao().clear()
            db.counterDao().clear()
            db.themeDao().resetToFree()
            walletDao.reset()
        }
        prefs.resetProgress()
    }

    companion object {
        val FREE_THEMES = listOf("classic", "midnight")
    }
}
