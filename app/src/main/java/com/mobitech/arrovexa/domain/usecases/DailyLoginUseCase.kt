package com.mobitech.arrovexa.domain.usecases

import com.mobitech.arrovexa.data.preferences.PreferencesStore
import com.mobitech.arrovexa.data.repository.Counters
import com.mobitech.arrovexa.domain.models.LoginRewardState
import com.mobitech.arrovexa.domain.repositories.GameRepository
import com.mobitech.arrovexa.domain.repositories.Reward
import com.mobitech.arrovexa.game.rules.DailyLoginRules
import com.mobitech.arrovexa.game.rules.LoginReward
import com.mobitech.arrovexa.utils.TimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class DailyLoginUseCase @Inject constructor(
    private val prefs: PreferencesStore,
    private val repo: GameRepository,
    private val achievements: AchievementNotifier,
    private val time: TimeProvider,
) {
    val state: Flow<LoginRewardState> = prefs.meta.map { m ->
        LoginRewardState(
            claimableDay = DailyLoginRules.claimableDay(m.lastLoginClaimDay, m.lastLoginDayIndex, time.today()),
            lastClaimedDay = m.lastLoginDayIndex,
            streak = m.loginStreak,
        )
    }

    /** Claims today's reward once. Returns the reward, or null if already claimed today. */
    suspend fun claim(): LoginReward? {
        val today = time.today()
        val meta = prefs.currentMeta()
        val day = DailyLoginRules.claimableDay(meta.lastLoginClaimDay, meta.lastLoginDayIndex, today) ?: return null
        val reward = DailyLoginRules.rewardFor(day)
        val extraUndos = if (reward.special) 3 else 0
        val granted = repo.grant(
            Reward("login:$today", "login", coins = reward.coins, hints = reward.hints, undos = extraUndos),
        )
        if (!granted) return null
        val streak = if (meta.lastLoginClaimDay == today - 1) meta.loginStreak + 1 else 1
        prefs.recordLoginClaim(today, day, streak)
        repo.recordMaxCounter(Counters.LOGIN_STREAK_BEST, streak.toLong())
        achievements.check()
        return reward
    }
}
