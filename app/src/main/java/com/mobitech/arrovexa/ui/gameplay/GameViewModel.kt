package com.mobitech.arrovexa.ui.gameplay

import android.app.Activity
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mobitech.arrovexa.R
import com.mobitech.arrovexa.audio.AudioManager
import com.mobitech.arrovexa.audio.Haptic
import com.mobitech.arrovexa.audio.MusicTrack
import com.mobitech.arrovexa.audio.Sfx
import com.mobitech.arrovexa.data.preferences.PreferencesStore
import com.mobitech.arrovexa.data.repository.Counters
import com.mobitech.arrovexa.domain.models.GameMode
import com.mobitech.arrovexa.domain.models.Settings
import com.mobitech.arrovexa.domain.models.Wallet
import com.mobitech.arrovexa.domain.repositories.GameRepository
import com.mobitech.arrovexa.domain.repositories.PuzzleSource
import com.mobitech.arrovexa.domain.repositories.Reward
import com.mobitech.arrovexa.domain.usecases.CompletePuzzleUseCase
import com.mobitech.arrovexa.domain.usecases.CompletionResult
import com.mobitech.arrovexa.domain.usecases.PuzzleOutcome
import com.mobitech.arrovexa.game.animation.BoardEvent
import com.mobitech.arrovexa.game.engine.Cell
import com.mobitech.arrovexa.game.engine.Puzzle
import com.mobitech.arrovexa.game.engine.PuzzleSession
import com.mobitech.arrovexa.game.engine.SessionSnapshot
import com.mobitech.arrovexa.game.engine.SessionStatus
import com.mobitech.arrovexa.game.engine.TapOutcome
import com.mobitech.arrovexa.game.rules.Economy
import com.mobitech.arrovexa.monetization.admob.AdsManager
import com.mobitech.arrovexa.utils.TimeProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import kotlin.math.floor
import kotlin.random.Random

/** Dialog asking the player how to get more of a consumable. */
enum class OutOfStock { HINTS, UNDOS }

data class GameUiState(
    val loading: Boolean = true,
    val error: Boolean = false,
    val mode: GameMode = GameMode.CLASSIC,
    val arg: Long = 1,
    val puzzle: Puzzle? = null,
    val removed: Set<Int> = emptySet(),
    val lives: Int = 3,
    val maxLives: Int = 3,
    val unlimitedLives: Boolean = false,
    val remaining: Int = 0,
    val total: Int = 0,
    val status: SessionStatus = SessionStatus.PLAYING,
    val hintArrow: Int? = null,
    val hintsLeftThisPuzzle: Int? = null,
    val canUndo: Boolean = false,
    val completion: CompletionResult? = null,
    val coinsDoubled: Boolean = false,
    val showFailed: Boolean = false,
    val outOfStock: OutOfStock? = null,
    val messageRes: Int? = null,
    val runStep: Int = 0,
    val bestRun: Int = 0,
    val usedExtraLife: Boolean = false,
) {
    val progress: Float get() = if (total == 0) 0f else (total - remaining).toFloat() / total
}

@HiltViewModel
class GameViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val source: PuzzleSource,
    private val repo: GameRepository,
    private val prefs: PreferencesStore,
    private val completePuzzle: CompletePuzzleUseCase,
    private val audio: AudioManager,
    val ads: AdsManager,
    private val time: TimeProvider,
) : ViewModel() {

    private val mode: GameMode = runCatching { GameMode.valueOf(savedState.get<String>("mode") ?: "CLASSIC") }
        .getOrDefault(GameMode.CLASSIC)
    private val requestedArg: Long = savedState.get<Long>("arg") ?: 1L

    private val _state = MutableStateFlow(GameUiState(mode = mode))
    val state: StateFlow<GameUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<BoardEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<BoardEvent> = _events.asSharedFlow()

    val wallet: StateFlow<Wallet> = repo.wallet.stateIn(viewModelScope, SharingStarted.Eagerly, Wallet())
    val settings: StateFlow<Settings> = prefs.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    private var session: PuzzleSession? = null
    private var arg: Long = requestedArg
    private var runSeed: Long = 0
    private var completionHandled = false
    private var usedExtraLife = false
    private val blockedAt = HashMap<Int, Long>()

    init {
        audio.setTrack(if (mode == GameMode.RELAX) MusicTrack.RELAX else MusicTrack.MAIN)
        load()
    }

    private fun load() = viewModelScope.launch {
        _state.update { it.copy(loading = true, error = false) }
        try {
            arg = resolveArg()
            val puzzle = when (mode) {
                GameMode.CLASSIC -> source.classic(arg.toInt())
                GameMode.DAILY -> source.daily(arg)
                GameMode.RELAX -> source.relax(arg.toInt())
                GameMode.EXPERT -> source.expert(arg.toInt())
                GameMode.ENDLESS -> source.endless(runSeed, arg.toInt())
            }
            val saved = repo.savedGame(mode)
            val restored = saved?.takeIf { it.puzzleKey == puzzle.key }?.let { SessionSnapshot.decode(it.snapshot) }
            val s = if (restored != null) PuzzleSession.restore(puzzle, mode.rules, restored) else PuzzleSession(puzzle, mode.rules)
            session = s
            completionHandled = false
            usedExtraLife = false
            val best = if (mode == GameMode.ENDLESS) repo.modeStats(GameMode.ENDLESS).best else 0
            _state.update {
                it.copy(loading = false, puzzle = puzzle, arg = arg, completion = null, coinsDoubled = false,
                    showFailed = s.status == SessionStatus.FAILED, hintArrow = null, runStep = arg.toInt(), bestRun = best)
            }
            publish()
            _events.tryEmit(BoardEvent.Reset)
            if (restored == null) persist()
            if (s.status == SessionStatus.WON) onWon()
        } catch (t: Throwable) {
            _state.update { it.copy(loading = false, error = true) }
        }
    }

    private suspend fun resolveArg(): Long = when (mode) {
        GameMode.CLASSIC -> requestedArg.coerceAtLeast(1)
        GameMode.DAILY -> requestedArg
        GameMode.RELAX, GameMode.EXPERT ->
            if (requestedArg > 0) requestedArg else repo.modeStats(mode).nextIndex.toLong().coerceAtLeast(1)
        GameMode.ENDLESS -> {
            val stats = repo.modeStats(GameMode.ENDLESS)
            val saved = repo.savedGame(GameMode.ENDLESS)
            if (requestedArg == CONTINUE_RUN && stats.runSeed != 0L && (saved != null || stats.currentRun > 0)) {
                runSeed = stats.runSeed
                saved?.arg ?: stats.nextIndex.toLong()
            } else if (requestedArg >= 0 && stats.runSeed != 0L) {
                runSeed = stats.runSeed
                requestedArg
            } else {
                newRun()
                0L
            }
        }
    }

    private suspend fun newRun() {
        runSeed = Random.nextLong().let { if (it == 0L) 1L else it }
        val stats = repo.modeStats(GameMode.ENDLESS)
        repo.saveModeStats(stats.copy(runSeed = runSeed, currentRun = 0, nextIndex = 0))
        repo.clearSavedGame(GameMode.ENDLESS)
    }

    private fun publish() {
        val s = session ?: return
        _state.update {
            it.copy(
                removed = s.removed.toSet(),
                lives = s.lives,
                maxLives = mode.rules.startingLives,
                unlimitedLives = mode.rules.unlimitedLives,
                remaining = s.remainingCount,
                total = s.puzzle.arrowCount,
                status = s.status,
                canUndo = s.canUndo,
                hintsLeftThisPuzzle = s.hintsRemainingThisPuzzle,
                usedExtraLife = usedExtraLife,
            )
        }
    }

    private fun persist() {
        val s = session ?: return
        val snap = s.snapshot().encode()
        val key = s.puzzle.key
        val a = arg
        viewModelScope.launch {
            withContext(NonCancellable) { repo.saveGame(mode, key, a, snap) }
        }
    }

    /** Tap at fractional board coordinates. Picks the arrow under the finger, forgiving near misses. */
    fun onTap(x: Float, y: Float) {
        val s = session ?: return
        if (s.status != SessionStatus.PLAYING || _state.value.loading) return
        val id = pickArrow(s, x, y) ?: return
        val now = time.now()
        val last = blockedAt[id]
        if (last != null && now - last < BLOCK_COOLDOWN_MS) return
        when (val out = s.tap(id)) {
            is TapOutcome.Escaped -> {
                audio.play(Sfx.ESCAPE)
                audio.vibrate(Haptic.LIGHT)
                _events.tryEmit(BoardEvent.Escaped(id))
                if (_state.value.hintArrow == id) _state.update { it.copy(hintArrow = null) }
                publish()
                persist()
                if (out.completed) onWon()
            }
            is TapOutcome.Blocked -> {
                blockedAt[id] = now
                audio.play(Sfx.BLOCKED)
                if (!mode.rules.unlimitedLives) audio.play(Sfx.HEART_LOSS, 0.7f)
                audio.vibrate(Haptic.HEAVY)
                _events.tryEmit(BoardEvent.Blocked(id, out.blockerId, out.freeSteps))
                publish()
                persist()
                if (out.failed) {
                    viewModelScope.launch {
                        delay(750)
                        _state.update { it.copy(showFailed = true) }
                    }
                }
            }
            TapOutcome.Ignored -> Unit
        }
    }

    private fun pickArrow(s: PuzzleSession, x: Float, y: Float): Int? {
        val cx = floor(x).toInt()
        val cy = floor(y).toInt()
        s.arrowIdAt(Cell(cx, cy))?.let { return it }
        var best: Int? = null
        var bestDist = NEAR_MISS_RADIUS * NEAR_MISS_RADIUS
        for (dy in -1..1) for (dx in -1..1) {
            val c = Cell(cx + dx, cy + dy)
            val id = s.arrowIdAt(c) ?: continue
            val ex = c.x + 0.5f - x
            val ey = c.y + 0.5f - y
            val d = ex * ex + ey * ey
            if (d < bestDist) {
                bestDist = d
                best = id
            }
        }
        return best
    }

    fun onHint() {
        val s = session ?: return
        if (s.status != SessionStatus.PLAYING || _state.value.hintArrow != null) return
        val suggestion = s.suggestHint()
        if (suggestion == null) {
            val res = if (mode.rules.hintLimit != null && s.hintsUsed >= mode.rules.hintLimit!!) {
                R.string.hint_limit_reached
            } else {
                R.string.hint_none
            }
            _state.update { it.copy(messageRes = res) }
            return
        }
        viewModelScope.launch {
            val paid = mode == GameMode.RELAX || repo.useHint()
            if (!paid) {
                _state.update { it.copy(outOfStock = OutOfStock.HINTS) }
                return@launch
            }
            s.consumeHint()
            repo.incrementCounter(Counters.HINTS_USED)
            audio.play(Sfx.HINT)
            audio.vibrate(Haptic.MEDIUM)
            _state.update { it.copy(hintArrow = suggestion) }
            publish()
            persist()
        }
    }

    fun onUndo() {
        val s = session ?: return
        if (!s.canUndo) return
        viewModelScope.launch {
            val paid = mode == GameMode.RELAX || repo.useUndo()
            if (!paid) {
                _state.update { it.copy(outOfStock = OutOfStock.UNDOS) }
                return@launch
            }
            val id = s.undo() ?: return@launch
            repo.incrementCounter(Counters.UNDOS_USED)
            audio.play(Sfx.SELECT)
            _events.tryEmit(BoardEvent.Restored(id))
            // a restored arrow may sit in front of the hinted one, so the hint no longer applies
            _state.update { it.copy(hintArrow = null) }
            publish()
            persist()
        }
    }

    fun onRestart() {
        val s = session ?: return
        if (mode == GameMode.ENDLESS && s.status == SessionStatus.FAILED) {
            startNewEndlessRun()
            return
        }
        session = PuzzleSession(s.puzzle, mode.rules)
        completionHandled = false
        usedExtraLife = false
        blockedAt.clear()
        audio.play(Sfx.CLICK)
        _state.update { it.copy(hintArrow = null, completion = null, showFailed = false, coinsDoubled = false) }
        _events.tryEmit(BoardEvent.Reset)
        publish()
        persist()
    }

    fun startNewEndlessRun() {
        viewModelScope.launch {
            newRun()
            arg = 0
            loadArgDirect()
        }
    }

    private suspend fun loadArgDirect() {
        val puzzle = source.endless(runSeed, arg.toInt())
        session = PuzzleSession(puzzle, mode.rules)
        completionHandled = false
        usedExtraLife = false
        val best = repo.modeStats(GameMode.ENDLESS).best
        _state.update {
            it.copy(puzzle = puzzle, arg = arg, completion = null, showFailed = false, hintArrow = null, runStep = arg.toInt(),
                bestRun = best, coinsDoubled = false)
        }
        _events.tryEmit(BoardEvent.Reset)
        publish()
        persist()
    }

    /** Endless: continue to the next puzzle of the same run without leaving the screen. */
    fun nextEndless() {
        if (mode != GameMode.ENDLESS) return
        viewModelScope.launch {
            arg += 1
            _state.update { it.copy(loading = true) }
            loadArgDirect()
            _state.update { it.copy(loading = false) }
        }
    }

    fun dismissMessage() = _state.update { it.copy(messageRes = null) }
    fun dismissOutOfStock() = _state.update { it.copy(outOfStock = null) }

    /** Buys a consumable with coins from the out-of-stock dialog, then uses it. */
    fun buyAndUse(kind: OutOfStock) {
        viewModelScope.launch {
            val ok = when (kind) {
                OutOfStock.HINTS -> repo.purchase("shop:hint", Economy.PRICE_HINT, hints = 1)
                OutOfStock.UNDOS -> repo.purchase("shop:undo", Economy.PRICE_UNDO, undos = 1)
            }
            _state.update { it.copy(outOfStock = null, messageRes = if (ok) null else R.string.not_enough_coins) }
            if (ok) {
                audio.play(Sfx.COIN)
                if (kind == OutOfStock.HINTS) onHint() else onUndo()
            }
        }
    }

    fun watchAdForHints(activity: Activity) {
        val key = "ad:hints:${UUID.randomUUID()}"
        ads.showRewarded(activity, onReward = {
            viewModelScope.launch {
                repo.grant(Reward(key, "ad", hints = Economy.AD_HINTS))
                audio.play(Sfx.HINT)
            }
        }) { earned ->
            _state.update { it.copy(outOfStock = null, messageRes = if (earned) R.string.reward_hints_added else R.string.ad_unavailable) }
        }
    }

    // ---- failure / extra life ----

    private fun applyExtraLife() {
        val s = session ?: return
        if (s.grantExtraLife()) {
            usedExtraLife = true
            blockedAt.clear()
            _state.update { it.copy(showFailed = false) }
            publish()
            persist()
        }
    }

    /** Continue using an owned extra life, or by paying coins. */
    fun continueWithLife() {
        viewModelScope.launch {
            val ok = repo.useExtraLife() || repo.spendCoins(Economy.PRICE_EXTRA_LIFE)
            if (ok) {
                audio.play(Sfx.COIN)
                applyExtraLife()
            } else {
                _state.update { it.copy(messageRes = R.string.not_enough_coins) }
            }
        }
    }

    fun watchAdForLife(activity: Activity) {
        ads.showRewarded(activity, onReward = { viewModelScope.launch { applyExtraLife() } }) { earned ->
            if (!earned) _state.update { it.copy(messageRes = R.string.ad_unavailable) }
        }
    }

    // ---- completion ----

    private fun onWon() {
        if (completionHandled) return
        completionHandled = true
        val s = session ?: return
        viewModelScope.launch {
            val outcome = PuzzleOutcome(mode, arg, s.puzzle, s.mistakes, s.hintsUsed, s.accuracy, usedExtraLife, runSeed)
            val result = withContext(NonCancellable) {
                val r = completePuzzle(outcome)
                repo.clearSavedGame(mode)
                r
            }
            if (mode == GameMode.CLASSIC) ads.onStandardLevelCompleted()
            delay(650)
            audio.play(Sfx.LEVEL_COMPLETE)
            audio.vibrate(Haptic.SUCCESS)
            if (result.coins > 0) {
                delay(400)
                audio.play(Sfx.COIN)
            }
            _state.update { it.copy(completion = result) }
        }
    }

    fun watchAdToDoubleCoins(activity: Activity) {
        val result = _state.value.completion ?: return
        val key = result.rewardKey ?: return
        val base = result.coins - result.chapterBonus - if (result.monthlyTrophy) 500 else 0
        if (base <= 0 || _state.value.coinsDoubled) return
        ads.showRewarded(activity, onReward = {
            viewModelScope.launch {
                if (repo.grant(Reward("double:$key", "ad", coins = base))) {
                    audio.play(Sfx.COIN)
                    _state.update { it.copy(coinsDoubled = true) }
                }
            }
        }) { earned ->
            if (!earned) _state.update { it.copy(messageRes = R.string.ad_unavailable) }
        }
    }

    /** Leaving the completion screen is a natural break, so an interstitial may be shown here. */
    fun leaveCompletion(activity: Activity?, then: () -> Unit) {
        if (mode == GameMode.CLASSIC && activity != null) ads.showInterstitialIfDue(activity, then) else then()
    }

    fun clickSound() = audio.play(Sfx.CLICK)

    fun setSound(v: Boolean) = viewModelScope.launch { prefs.setSound(v) }
    fun setMusic(v: Boolean) = viewModelScope.launch { prefs.setMusic(v) }
    fun setVibration(v: Boolean) = viewModelScope.launch { prefs.setVibration(v) }
    fun setGuideLines(v: Boolean) = viewModelScope.launch { prefs.setGuideLines(v) }

    companion object {
        const val CONTINUE_RUN = -1L
        const val NEW_RUN = -2L
        private const val BLOCK_COOLDOWN_MS = 450L
        private const val NEAR_MISS_RADIUS = 0.85f
    }
}
