package com.mobitech.arrovexa.game.rules

/** Star rating for a completed puzzle. */
object StarRating {
    /**
     * 3 stars: no mistakes and no hints.
     * 2 stars: at most one mistake (hints allowed).
     * 1 star: two or more mistakes.
     */
    fun stars(mistakes: Int, hintsUsed: Int): Int = when {
        mistakes == 0 && hintsUsed == 0 -> 3
        mistakes <= 1 -> 2
        else -> 1
    }
}

/** Coin rewards and shop prices. */
object Economy {
    const val LEVEL_COMPLETE = 10
    const val LEVEL_PERFECT_TOTAL = 20
    const val DAILY_CHALLENGE = 50
    const val EXPERT_PUZZLE = 30
    const val REWARDED_AD = 50
    const val CHAPTER_COMPLETE = 100
    const val ENDLESS_PUZZLE = 5
    const val RELAX_PUZZLE = 0

    const val PRICE_HINT = 50
    const val PRICE_HINT_PACK_5 = 200
    const val PRICE_UNDO = 30
    const val PRICE_EXTRA_LIFE = 100
    const val PRICE_THEME_BASIC = 300
    const val PRICE_THEME_PREMIUM = 500
    const val PRICE_THEME_EXCLUSIVE = 1000

    const val STARTING_HINTS = 5
    const val STARTING_UNDOS = 3
    const val STARTING_COINS = 0

    /** Rewarded-ad hint bundle size. */
    const val AD_HINTS = 2

    /** Earn a free hint every this many first-time classic clears. */
    const val FREE_HINT_EVERY_LEVELS = 10

    fun classicLevelCoins(mistakes: Int): Int = if (mistakes == 0) LEVEL_PERFECT_TOTAL else LEVEL_COMPLETE
}

/** What a daily login reward contains. */
data class LoginReward(val day: Int, val coins: Int, val hints: Int, val special: Boolean = false)

/**
 * Seven-day rotating login calendar. Missing a day resets the cycle to day 1; claiming on day 7
 * wraps back to day 1 the next day.
 */
object DailyLoginRules {
    val schedule: List<LoginReward> = listOf(
        LoginReward(1, 20, 0),
        LoginReward(2, 30, 0),
        LoginReward(3, 50, 0),
        LoginReward(4, 0, 2),
        LoginReward(5, 100, 0),
        LoginReward(6, 0, 3),
        LoginReward(7, 200, 1, special = true),
    )

    /** Which calendar day (1..7) can be claimed today, or null if today's reward was already claimed. */
    fun claimableDay(lastClaimEpochDay: Long?, lastClaimedDay: Int, today: Long): Int? = when {
        lastClaimEpochDay == null -> 1
        lastClaimEpochDay >= today -> null
        lastClaimEpochDay == today - 1 -> if (lastClaimedDay >= 7) 1 else lastClaimedDay + 1
        else -> 1
    }

    fun rewardFor(day: Int): LoginReward = schedule[(day - 1).coerceIn(0, 6)]
}

/** Streak and trophy helpers for the daily challenge calendar. Days are epoch days. */
object DailyChallengeRules {
    /** Consecutive completed days ending today (or yesterday, if today is not done yet). */
    fun currentStreak(completed: Set<Long>, today: Long): Int {
        var day = if (today in completed) today else today - 1
        var n = 0
        while (day in completed) {
            n++
            day--
        }
        return n
    }

    fun longestStreak(completed: Set<Long>): Int {
        var best = 0
        for (d in completed) {
            if (d - 1 in completed) continue
            var n = 0
            var x = d
            while (x in completed) { n++; x++ }
            if (n > best) best = n
        }
        return best
    }

    /** A month's trophy is earned when every day of that month has been completed. */
    fun monthComplete(monthDays: LongRange, completed: Set<Long>): Boolean = monthDays.all { it in completed }

    /** Players may only play days that have already started; future days stay locked. */
    fun isPlayable(day: Long, today: Long): Boolean = day <= today
}
