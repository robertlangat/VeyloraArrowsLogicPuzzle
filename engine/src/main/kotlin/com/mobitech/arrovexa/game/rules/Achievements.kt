package com.mobitech.arrovexa.game.rules

/** Aggregate player statistics that achievements are measured against. */
data class PlayerStats(
    val levelsCompleted: Int = 0,
    val perfectLevels: Int = 0,
    val noHintLevels: Int = 0,
    val threeStarLevels: Int = 0,
    val totalStars: Int = 0,
    val chaptersCompleted: Int = 0,
    val arrowsCleared: Int = 0,
    val dailyCompleted: Int = 0,
    val bestDailyStreak: Int = 0,
    val monthlyTrophies: Int = 0,
    val expertCompleted: Int = 0,
    val relaxCompleted: Int = 0,
    val endlessBest: Int = 0,
    /** All owned themes, including the free ones. */
    val themesUnlocked: Int = 2,
    /** Themes bought with coins (excludes free themes). */
    val themesPurchased: Int = 0,
    val totalThemes: Int = 10,
    val coins: Int = 0,
    val lifetimeCoins: Int = 0,
    val hintsUsed: Int = 0,
    val loginStreakBest: Int = 0,
    val undosUsed: Int = 0,
    val comebacks: Int = 0,
    val shapeLevelsCompleted: Int = 0,
)

enum class AchievementCategory { PROGRESS, SKILL, DAILY, MODES, COLLECTION }

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val category: AchievementCategory,
    val target: Int,
    val progress: (PlayerStats) -> Int,
) {
    fun isUnlocked(stats: PlayerStats): Boolean = progress(stats) >= target
    fun progressFraction(stats: PlayerStats): Float = (progress(stats).toFloat() / target).coerceIn(0f, 1f)
}

object Achievements {
    private fun a(id: String, title: String, desc: String, cat: AchievementCategory, target: Int, p: (PlayerStats) -> Int) =
        Achievement(id, title, desc, cat, target, p)

    val all: List<Achievement> = listOf(
        a("first_escape", "First Escape", "Complete the first level.", AchievementCategory.PROGRESS, 1) { it.levelsCompleted },
        a("getting_started", "Getting Started", "Complete 10 levels.", AchievementCategory.PROGRESS, 10) { it.levelsCompleted },
        a("warming_up", "Warming Up", "Complete 25 levels.", AchievementCategory.PROGRESS, 25) { it.levelsCompleted },
        a("half_century", "Half Century", "Complete 50 levels.", AchievementCategory.PROGRESS, 50) { it.levelsCompleted },
        a("arrow_master", "Arrow Master", "Complete 100 levels.", AchievementCategory.PROGRESS, 100) { it.levelsCompleted },
        a("pathfinder", "Pathfinder", "Complete 250 levels.", AchievementCategory.PROGRESS, 250) { it.levelsCompleted },
        a("puzzle_genius", "Puzzle Genius", "Complete 500 levels.", AchievementCategory.PROGRESS, 500) { it.levelsCompleted },
        a("arrovexa_legend", "Arrovexa Legend", "Complete 1,000 levels.", AchievementCategory.PROGRESS, 1000) { it.levelsCompleted },
        a("chapter_one", "Chapter Closed", "Complete a full chapter.", AchievementCategory.PROGRESS, 1) { it.chaptersCompleted },
        a("bookworm", "Bookworm", "Complete 10 chapters.", AchievementCategory.PROGRESS, 10) { it.chaptersCompleted },
        a("arrow_sweeper", "Arrow Sweeper", "Clear 1,000 arrows.", AchievementCategory.PROGRESS, 1000) { it.arrowsCleared },
        a("arrow_storm", "Arrow Storm", "Clear 25,000 arrows.", AchievementCategory.PROGRESS, 25000) { it.arrowsCleared },
        a("perfect_mind", "Perfect Mind", "Complete 10 levels without mistakes.", AchievementCategory.SKILL, 10) { it.perfectLevels },
        a("flawless", "Flawless", "Complete 100 levels without mistakes.", AchievementCategory.SKILL, 100) { it.perfectLevels },
        a("no_help_needed", "No Help Needed", "Complete 20 levels without hints.", AchievementCategory.SKILL, 20) { it.noHintLevels },
        a("star_collector", "Star Collector", "Earn 100 stars.", AchievementCategory.SKILL, 100) { it.totalStars },
        a("star_hoarder", "Star Hoarder", "Earn 1,000 stars.", AchievementCategory.SKILL, 1000) { it.totalStars },
        a("triple_threat", "Triple Threat", "Earn three stars on 50 levels.", AchievementCategory.SKILL, 50) { it.threeStarLevels },
        a("comeback", "Never Give Up", "Win a level after using an extra life.", AchievementCategory.SKILL, 1) { it.comebacks },
        a("silhouette", "Silhouette Seeker", "Complete 10 shaped puzzles.", AchievementCategory.SKILL, 10) { it.shapeLevelsCompleted },
        a("daily_first", "Daily Habit", "Complete your first daily challenge.", AchievementCategory.DAILY, 1) { it.dailyCompleted },
        a("daily_champion", "Daily Champion", "Complete seven consecutive daily challenges.", AchievementCategory.DAILY, 7) { it.bestDailyStreak },
        a("daily_devotee", "Daily Devotee", "Complete 30 daily challenges.", AchievementCategory.DAILY, 30) { it.dailyCompleted },
        a("monthly_champion", "Monthly Champion", "Complete every daily challenge in a month.", AchievementCategory.DAILY, 1) { it.monthlyTrophies },
        a("loyal_player", "Loyal Player", "Log in seven days in a row.", AchievementCategory.DAILY, 7) { it.loginStreakBest },
        a("expert_initiate", "Expert Initiate", "Complete an Expert Mode puzzle.", AchievementCategory.MODES, 1) { it.expertCompleted },
        a("expert_elite", "Expert Elite", "Complete 25 Expert Mode puzzles.", AchievementCategory.MODES, 25) { it.expertCompleted },
        a("zen_mind", "Zen Mind", "Complete 10 Relax Mode puzzles.", AchievementCategory.MODES, 10) { it.relaxCompleted },
        a("endless_runner", "Endless Runner", "Clear 10 puzzles in one Endless run.", AchievementCategory.MODES, 10) { it.endlessBest },
        a("endless_legend", "Endless Legend", "Clear 30 puzzles in one Endless run.", AchievementCategory.MODES, 30) { it.endlessBest },
        a("first_theme", "Fresh Look", "Unlock a new theme.", AchievementCategory.COLLECTION, 1) { it.themesPurchased },
        a("collector", "Collector", "Unlock all themes.", AchievementCategory.COLLECTION, 10) { it.themesUnlocked },
        a("coin_saver", "Coin Saver", "Hold 1,000 coins.", AchievementCategory.COLLECTION, 1000) { it.coins },
        a("coin_master", "Coin Master", "Accumulate 10,000 coins.", AchievementCategory.COLLECTION, 10000) { it.lifetimeCoins },
    )

    fun byId(id: String): Achievement? = all.firstOrNull { it.id == id }

    /** Ids that are unlocked by [stats] but not yet in [alreadyUnlocked]. */
    fun newlyUnlocked(stats: PlayerStats, alreadyUnlocked: Set<String>): List<Achievement> =
        all.filter { it.id !in alreadyUnlocked && it.isUnlocked(stats) }
}
