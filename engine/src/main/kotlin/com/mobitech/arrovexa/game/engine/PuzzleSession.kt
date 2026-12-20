package com.mobitech.arrovexa.game.engine

import com.mobitech.arrovexa.game.collision.CollisionDetector
import com.mobitech.arrovexa.game.collision.CollisionDetector.Companion.EMPTY
import com.mobitech.arrovexa.game.collision.PathCheck

/** Rules that vary by game mode. */
data class SessionRules(
    val startingLives: Int = 3,
    /** Relax mode: mistakes are counted for statistics but never cost a heart. */
    val unlimitedLives: Boolean = false,
    /** Maximum hints per puzzle, or null for no per-puzzle limit (Expert mode limits hints). */
    val hintLimit: Int? = null,
) {
    companion object {
        val CLASSIC = SessionRules()
        val RELAX = SessionRules(unlimitedLives = true)
        val EXPERT = SessionRules(hintLimit = 1)
    }
}

enum class SessionStatus { PLAYING, WON, FAILED }

sealed interface TapOutcome {
    /** The tap was ignored (arrow gone, game over, or unknown id). Nothing changed. */
    data object Ignored : TapOutcome

    data class Escaped(val arrowId: Int, val path: List<Cell>, val completed: Boolean) : TapOutcome

    data class Blocked(
        val arrowId: Int,
        /** The arrow in the way, or null when the arrow would run into its own body. */
        val blockerId: Int?,
        /** Cells the head can move before contact: drives the nudge-and-bounce animation. */
        val freeSteps: Int,
        val livesLeft: Int,
        val failed: Boolean,
    ) : TapOutcome
}

/** Everything needed to resume a puzzle exactly where the player stopped. */
data class SessionSnapshot(
    val removed: List<Int>,
    val lives: Int,
    val mistakes: Int,
    val hintsUsed: Int,
    val taps: Int,
    val successfulTaps: Int,
    val undosUsed: Int,
    val status: SessionStatus,
) {
    fun encode(): String =
        "${removed.joinToString(",")}|$lives|$mistakes|$hintsUsed|$taps|$successfulTaps|$undosUsed|${status.name}"

    companion object {
        fun decode(text: String): SessionSnapshot? = runCatching {
            val p = text.split('|')
            SessionSnapshot(
                removed = if (p[0].isBlank()) emptyList() else p[0].split(',').map { it.toInt() },
                lives = p[1].toInt(),
                mistakes = p[2].toInt(),
                hintsUsed = p[3].toInt(),
                taps = p[4].toInt(),
                successfulTaps = p[5].toInt(),
                undosUsed = p[6].toInt(),
                status = SessionStatus.valueOf(p[7]),
            )
        }.getOrNull()
    }
}

/**
 * The live state of one puzzle being played. Pure Kotlin with no Android dependencies: the UI
 * forwards taps here and animates whatever outcome comes back. All rule decisions (blocking,
 * lives, completion, undo, hints) are made here so they can be unit tested.
 */
class PuzzleSession(val puzzle: Puzzle, val rules: SessionRules = SessionRules.CLASSIC) {
    private val detector = CollisionDetector(puzzle.board)
    private val occupancy = CollisionDetector.buildOccupancy(puzzle.board, puzzle.arrows)
    private val removedFlags = BooleanArray(puzzle.arrowCount)
    private val removedOrder = ArrayList<Int>()

    var lives: Int = rules.startingLives; private set
    var mistakes: Int = 0; private set
    var hintsUsed: Int = 0; private set
    var taps: Int = 0; private set
    var successfulTaps: Int = 0; private set
    var undosUsed: Int = 0; private set
    var status: SessionStatus = SessionStatus.PLAYING; private set

    val removed: List<Int> get() = removedOrder.toList()
    val remainingCount: Int get() = puzzle.arrowCount - removedOrder.size
    val clearedFraction: Float get() = if (puzzle.arrowCount == 0) 1f else removedOrder.size.toFloat() / puzzle.arrowCount
    val accuracy: Int get() = if (taps == 0) 100 else (successfulTaps * 100 + taps / 2) / taps
    val canUndo: Boolean get() = status == SessionStatus.PLAYING && removedOrder.isNotEmpty()
    val hintsRemainingThisPuzzle: Int? get() = rules.hintLimit?.let { (it - hintsUsed).coerceAtLeast(0) }

    fun isRemoved(id: Int): Boolean = removedFlags[id]

    fun arrowIdAt(cell: Cell): Int? {
        if (!puzzle.board.inBounds(cell)) return null
        val id = occupancy[puzzle.board.index(cell)]
        return if (id == EMPTY) null else id
    }

    fun tap(arrowId: Int): TapOutcome {
        if (status != SessionStatus.PLAYING || arrowId !in puzzle.arrows.indices || removedFlags[arrowId]) {
            return TapOutcome.Ignored
        }
        val arrow = puzzle.arrows[arrowId]
        taps++
        return when (val check = detector.check(arrow, occupancy)) {
            is PathCheck.Clear -> {
                successfulTaps++
                remove(arrow)
                val done = removedOrder.size == puzzle.arrowCount
                if (done) status = SessionStatus.WON
                TapOutcome.Escaped(arrowId, check.path, done)
            }
            is PathCheck.Blocked -> registerMistake(arrowId, check.blockerId, check.freeSteps)
            is PathCheck.SelfBlocked -> registerMistake(arrowId, null, check.freeSteps)
        }
    }

    private fun registerMistake(arrowId: Int, blocker: Int?, freeSteps: Int): TapOutcome.Blocked {
        mistakes++
        if (!rules.unlimitedLives) {
            lives = (lives - 1).coerceAtLeast(0)
            if (lives == 0) status = SessionStatus.FAILED
        }
        return TapOutcome.Blocked(arrowId, blocker, freeSteps, lives, status == SessionStatus.FAILED)
    }

    private fun remove(arrow: Arrow) {
        for (c in arrow.cells) occupancy[puzzle.board.index(c)] = EMPTY
        removedFlags[arrow.id] = true
        removedOrder += arrow.id
    }

    /** Puts the most recently escaped arrow back. Its cells are guaranteed empty: nothing ever moves in. */
    fun undo(): Int? {
        if (!canUndo) return null
        val id = removedOrder.removeAt(removedOrder.size - 1)
        val arrow = puzzle.arrows[id]
        for (c in arrow.cells) {
            check(occupancy[puzzle.board.index(c)] == EMPTY) { "Undo would overlap at $c" }
            occupancy[puzzle.board.index(c)] = id
        }
        removedFlags[id] = false
        undosUsed++
        return id
    }

    /** Arrows that can escape right now. */
    fun freeArrows(): List<Int> =
        puzzle.arrows.filter { !removedFlags[it.id] && detector.canEscape(it, occupancy) }.map { it.id }

    /**
     * Recommends a safe arrow without consuming anything. Any free arrow is safe (removing arrows
     * never creates new obstacles), so prefer the one that unblocks the most other arrows.
     */
    fun suggestHint(): Int? {
        if (status != SessionStatus.PLAYING) return null
        if (rules.hintLimit != null && hintsUsed >= rules.hintLimit) return null
        val free = freeArrows()
        if (free.isEmpty()) return null
        val unblocks = IntArray(puzzle.arrowCount)
        for (a in puzzle.arrows) {
            if (removedFlags[a.id]) continue
            val c = detector.check(a, occupancy)
            if (c is PathCheck.Blocked) unblocks[c.blockerId]++
        }
        return free.maxWith(compareBy<Int> { unblocks[it] }.thenByDescending { it })
    }

    /** Records that a suggested hint was actually shown to the player. */
    fun consumeHint() {
        hintsUsed++
    }

    /** Continues a failed puzzle with one extra heart (paid with coins or a rewarded ad). */
    fun grantExtraLife(): Boolean {
        if (rules.unlimitedLives) return false
        lives++
        if (status == SessionStatus.FAILED) status = SessionStatus.PLAYING
        return true
    }

    fun snapshot(): SessionSnapshot =
        SessionSnapshot(removedOrder.toList(), lives, mistakes, hintsUsed, taps, successfulTaps, undosUsed, status)

    companion object {
        /** Rebuilds a session from a saved snapshot by replaying the removals. */
        fun restore(puzzle: Puzzle, rules: SessionRules, snap: SessionSnapshot): PuzzleSession {
            val s = PuzzleSession(puzzle, rules)
            for (id in snap.removed) {
                if (id !in puzzle.arrows.indices || s.removedFlags[id]) continue
                s.remove(puzzle.arrows[id])
            }
            s.lives = snap.lives
            s.mistakes = snap.mistakes
            s.hintsUsed = snap.hintsUsed
            s.taps = snap.taps
            s.successfulTaps = snap.successfulTaps
            s.undosUsed = snap.undosUsed
            s.status = when {
                s.removedOrder.size == puzzle.arrowCount -> SessionStatus.WON
                snap.status == SessionStatus.FAILED -> SessionStatus.FAILED
                else -> SessionStatus.PLAYING
            }
            return s
        }
    }
}
