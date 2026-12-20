package com.mobitech.arrovexa.game.solver

import com.mobitech.arrovexa.game.collision.CollisionDetector
import com.mobitech.arrovexa.game.collision.CollisionDetector.Companion.EMPTY
import com.mobitech.arrovexa.game.engine.Arrow
import com.mobitech.arrovexa.game.engine.Board
import com.mobitech.arrovexa.game.engine.Puzzle

/**
 * Result of solving a puzzle.
 *
 * @property order a full removal order when solvable, otherwise the arrows that could be removed
 * @property depth number of "waves" needed if every free arrow is removed at once each round;
 *   a good measure of how deep the blocking dependencies run
 * @property initialFree how many arrows can escape on the very first move
 * @property stuck arrows left behind when no free arrow remains (a circular blocking dependency)
 */
data class SolveResult(
    val solvable: Boolean,
    val order: List<Int>,
    val depth: Int,
    val initialFree: Int,
    val stuck: List<Int>,
    val averageChoices: Double,
)

data class ValidationReport(val valid: Boolean, val problems: List<String>, val solve: SolveResult?) {
    override fun toString(): String = if (valid) "valid" else problems.joinToString("; ")
}

/**
 * Independent solver. Because removing an arrow can only ever free cells, an arrow that can escape
 * stays escapable until it is removed. Removing free arrows greedily therefore always reaches the
 * goal if any solution exists, and a puzzle is unsolvable exactly when it contains arrows that
 * block each other in a cycle. This solver does not share code with the generator.
 */
object PuzzleSolver {

    fun solve(board: Board, arrows: List<Arrow>, alreadyRemoved: Set<Int> = emptySet()): SolveResult {
        val detector = CollisionDetector(board)
        val live = arrows.filter { it.id !in alreadyRemoved }
        val occ = CollisionDetector.buildOccupancy(board, live)
        val remaining = live.toMutableList()
        val order = ArrayList<Int>(live.size)
        var depth = 0
        var initialFree = -1
        var choiceSum = 0L
        while (remaining.isNotEmpty()) {
            val wave = remaining.filter { detector.canEscape(it, occ) }
            if (initialFree < 0) initialFree = wave.size
            if (wave.isEmpty()) break
            choiceSum += wave.size
            depth++
            for (a in wave) {
                for (c in a.cells) occ[board.index(c)] = EMPTY
                order += a.id
            }
            remaining.removeAll(wave.toSet())
        }
        return SolveResult(
            solvable = remaining.isEmpty(),
            order = order,
            depth = depth,
            initialFree = initialFree.coerceAtLeast(0),
            stuck = remaining.map { it.id },
            averageChoices = if (depth == 0) 0.0 else choiceSum.toDouble() / depth,
        )
    }

    fun solve(puzzle: Puzzle): SolveResult = solve(puzzle.board, puzzle.arrows)

    /** Arrows that can escape right now. */
    fun freeArrows(board: Board, arrows: List<Arrow>, occupancy: IntArray): List<Arrow> {
        val detector = CollisionDetector(board)
        return arrows.filter { detector.canEscape(it, occupancy) }
    }

    /** Full structural validation used before any level is published. */
    fun validate(puzzle: Puzzle): ValidationReport {
        val problems = ArrayList<String>()
        val board = puzzle.board
        if (puzzle.arrows.isEmpty()) problems += "puzzle has no arrows"
        val seen = IntArray(board.cellCount) { EMPTY }
        for (a in puzzle.arrows) {
            for (c in a.cells) {
                if (!board.isPlayable(c)) {
                    problems += "arrow ${a.id} sits outside the playable area at $c"
                    continue
                }
                val i = board.index(c)
                if (seen[i] != EMPTY) problems += "arrows ${seen[i]} and ${a.id} overlap at $c"
                seen[i] = a.id
            }
            var c = a.head.step(a.direction)
            val own = a.cells.toHashSet()
            while (board.inBounds(c)) {
                if (c in own) {
                    problems += "arrow ${a.id} points back into its own body"
                    break
                }
                c = c.step(a.direction)
            }
        }
        if (problems.isNotEmpty()) return ValidationReport(false, problems, null)
        val result = solve(puzzle)
        if (!result.solvable) problems += "circular blocking dependency among arrows ${result.stuck}"
        if (puzzle.arrowCount !in puzzle.difficulty.minArrows..puzzle.difficulty.maxArrows) {
            problems += "arrow count ${puzzle.arrowCount} outside ${puzzle.difficulty} range"
        }
        return ValidationReport(problems.isEmpty(), problems, result)
    }
}
