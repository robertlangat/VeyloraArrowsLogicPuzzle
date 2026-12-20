package com.mobitech.arrovexa.domain.usecases

import com.mobitech.arrovexa.audio.AudioManager
import com.mobitech.arrovexa.audio.Sfx
import com.mobitech.arrovexa.domain.repositories.GameRepository
import com.mobitech.arrovexa.game.rules.Achievement
import com.mobitech.arrovexa.game.rules.Achievements
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** Checks achievement conditions and broadcasts newly unlocked ones for the in-app banner. */
@Singleton
class AchievementNotifier @Inject constructor(
    private val repo: GameRepository,
    private val audio: AudioManager,
) {
    private val _unlocked = MutableSharedFlow<Achievement>(extraBufferCapacity = 16)
    val unlocked: SharedFlow<Achievement> = _unlocked.asSharedFlow()
    private val lock = Mutex()

    suspend fun check(): List<Achievement> = lock.withLock {
        val stats = repo.playerStats()
        val candidates = Achievements.all.filter { it.isUnlocked(stats) }.map { it.id }
        val fresh = repo.unlockAchievements(candidates).mapNotNull { Achievements.byId(it) }
        if (fresh.isNotEmpty()) audio.play(Sfx.ACHIEVEMENT)
        fresh.forEach { _unlocked.tryEmit(it) }
        fresh
    }
}
