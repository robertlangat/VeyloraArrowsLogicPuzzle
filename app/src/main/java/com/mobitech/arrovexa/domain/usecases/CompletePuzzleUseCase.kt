package com.mobitech.arrovexa.domain.usecases

import com.mobitech.arrovexa.data.entities.LevelProgressEntity
import com.mobitech.arrovexa.data.preferences.PreferencesStore
import com.mobitech.arrovexa.data.repository.Counters
import com.mobitech.arrovexa.domain.models.GameMode
import com.mobitech.arrovexa.domain.repositories.GameRepository
import com.mobitech.arrovexa.domain.repositories.Reward
import com.mobitech.arrovexa.game.engine.Puzzle
import com.mobitech.arrovexa.game.levels.LevelCatalog
import com.mobitech.arrovexa.game.rules.Achievement
import com.mobitech.arrovexa.game.rules.DailyChallengeRules
import com.mobitech.arrovexa.game.rules.Economy
import com.mobitech.arrovexa.game.rules.StarRating
import com.mobitech.arrovexa.utils.Dates
import com.mobitech.arrovexa.utils.TimeProvider
import javax.inject.Inject

/** Statistics of a finished puzzle, as reported by the game session. */
data class PuzzleOutcome(
    val mode: GameMode,
    val arg: Long,
    val puzzle: Puzzle,
    val mistakes: Int,
    val hintsUsed: Int,
    val accuracy: Int,
    val usedExtraLife: Boolean,
    val runSeed: Long = 0,
)

data class CompletionResult(
    val stars: Int,
    val coins: Int,
    val accuracy: Int,
    val firstClear: Boolean,
    val chapterBonus: Int,
    val bonusHints: Int,
    val monthlyTrophy: Boolean,
    val boosted: Boolean,
    val rewardKey: String?,
    val newAchievements: List<Achievement>,
    /** Argument for the "next" button (next level, next index, next endless step). */
    val nextArg: Long?,
)

/**
 * Applies everything that happens when a puzzle is cleared: star rating, coins, chapter bonus,
 * free hints, mode records, daily trophies and achievements. Every payout goes through a unique
 * reward key, so replays, screen rotation or a repeated call can never pay twice.
 */
class CompletePuzzleUseCase @Inject constructor(
    private val repo: GameRepository,
    private val prefs: PreferencesStore,
    private val achievements: AchievementNotifier,
    private val time: TimeProvider,
) {
    suspend operator fun invoke(o: PuzzleOutcome): CompletionResult {
        val stars = StarRating.stars(o.mistakes, o.hintsUsed)
        val boosted = prefs.currentMeta().coinBoostUntil > time.now()
        val mult = if (boosted) 2 else 1
        var coins = 0
        var chapterBonus = 0
        var bonusHints = 0
        var trophy = false
        var firstClear = false
        var rewardKey: String? = null
        var nextArg: Long? = null

        repo.incrementCounter(Counters.ARROWS_CLEARED, o.puzzle.arrowCount.toLong())
        repo.incrementCounter(Counters.PUZZLES_PLAYED)
        if (o.usedExtraLife) repo.incrementCounter(Counters.COMEBACKS)

        when (o.mode) {
            GameMode.CLASSIC -> {
                val level = o.arg.toInt()
                val prev = repo.levelProgress(level)
                firstClear = prev == null
                val now = time.now()
                repo.saveLevelProgress(
                    LevelProgressEntity(
                        level = level,
                        stars = maxOf(stars, prev?.stars ?: 0),
                        bestAccuracy = maxOf(o.accuracy, prev?.bestAccuracy ?: 0),
                        perfect = (prev?.perfect ?: false) || o.mistakes == 0,
                        noHints = (prev?.noHints ?: false) || o.hintsUsed == 0,
                        shaped = o.puzzle.shape.isNotEmpty(),
                        firstCompletedAt = prev?.firstCompletedAt ?: now,
                        lastPlayedAt = now,
                        plays = (prev?.plays ?: 0) + 1,
                    ),
                )
                rewardKey = "level:$level"
                val levelCoins = Economy.classicLevelCoins(o.mistakes) * mult
                if (repo.grant(Reward(rewardKey, "level", coins = levelCoins))) coins += levelCoins
                // a free hint for every 10 first-time clears
                if (firstClear && level % Economy.FREE_HINT_EVERY_LEVELS == 0 &&
                    repo.grant(Reward("freehint:$level", "progress", hints = 1))
                ) bonusHints += 1
                // chapter completion bonus
                val chapter = LevelCatalog.chapterOf(level)
                val range = LevelCatalog.chapterRange(chapter)
                if (repo.countCompletedInRange(range) == range.count() &&
                    repo.grant(Reward("chapter:$chapter", "chapter", coins = Economy.CHAPTER_COMPLETE))
                ) chapterBonus = Economy.CHAPTER_COMPLETE
                nextArg = (level + 1).toLong()
            }
            GameMode.DAILY -> {
                val day = o.arg
                repo.saveDailyResult(day, stars)
                rewardKey = "daily:$day"
                val c = Economy.DAILY_CHALLENGE * mult
                if (repo.grant(Reward(rewardKey, "daily", coins = c))) {
                    coins += c
                    firstClear = true
                }
                val month = Dates.monthOf(day)
                if (DailyChallengeRules.monthComplete(Dates.monthDays(month), repo.dailyCompletedDays()) &&
                    repo.grant(Reward("trophy:${Dates.monthKey(month)}", "trophy", coins = 500, hints = 3))
                ) {
                    trophy = true
                    coins += 500
                    bonusHints += 3
                }
            }
            GameMode.EXPERT -> {
                val index = o.arg.toInt()
                val stats = repo.modeStats(GameMode.EXPERT)
                rewardKey = "expert:$index"
                val c = Economy.EXPERT_PUZZLE * mult
                if (repo.grant(Reward(rewardKey, "expert", coins = c))) {
                    coins += c
                    firstClear = true
                    val completed = stats.completed + 1
                    repo.saveModeStats(stats.copy(completed = completed, nextIndex = maxOf(stats.nextIndex, index + 1)))
                    if (completed % 10 == 0 &&
                        repo.grant(Reward("expertmilestone:$completed", "expert", coins = 100, hints = 3))
                    ) {
                        coins += 100
                        bonusHints += 3
                    }
                }
                nextArg = (index + 1).toLong()
            }
            GameMode.RELAX -> {
                val index = o.arg.toInt()
                val stats = repo.modeStats(GameMode.RELAX)
                if (index >= stats.nextIndex - 1) {
                    repo.saveModeStats(stats.copy(completed = stats.completed + 1, nextIndex = index + 1))
                }
                nextArg = (index + 1).toLong()
            }
            GameMode.ENDLESS -> {
                val step = o.arg.toInt()
                val stats = repo.modeStats(GameMode.ENDLESS)
                val run = step + 1
                repo.saveModeStats(
                    stats.copy(
                        completed = stats.completed + 1,
                        currentRun = run,
                        best = maxOf(stats.best, run),
                        nextIndex = step + 1,
                        runSeed = o.runSeed,
                    ),
                )
                rewardKey = "endless:${o.runSeed}:$step"
                val c = Economy.ENDLESS_PUZZLE * mult
                if (repo.grant(Reward(rewardKey, "endless", coins = c))) coins += c
                nextArg = (step + 1).toLong()
            }
        }
        val fresh = achievements.check()
        return CompletionResult(
            stars = stars,
            coins = coins + chapterBonus,
            accuracy = o.accuracy,
            firstClear = firstClear,
            chapterBonus = chapterBonus,
            bonusHints = bonusHints,
            monthlyTrophy = trophy,
            boosted = boosted,
            rewardKey = rewardKey,
            newAchievements = fresh,
            nextArg = nextArg,
        )
    }
}
