package com.mobitech.arrovexa.game.generator

import com.mobitech.arrovexa.game.engine.Arrow
import com.mobitech.arrovexa.game.engine.Board
import com.mobitech.arrovexa.game.engine.Cell
import com.mobitech.arrovexa.game.engine.Difficulty
import com.mobitech.arrovexa.game.engine.Direction
import com.mobitech.arrovexa.game.engine.Puzzle
import com.mobitech.arrovexa.game.solver.PuzzleSolver
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Tunable knobs for one generated puzzle. */
data class GeneratorParams(
    val difficulty: Difficulty,
    /** Desired number of arrows; the result is guaranteed to fall inside the difficulty's range. */
    val targetArrows: Int,
    val minLength: Int,
    val maxLength: Int,
    /** 0 = arrows run straight, 1 = arrows turn at almost every step. */
    val windiness: Double,
    /** 0..1: how strongly new arrows are placed across the escape paths of older ones (deeper chains). */
    val blockBias: Double,
    val shape: Shape? = null,
) {
    init {
        require(minLength >= 2 && maxLength >= minLength)
        require(targetArrows in difficulty.minArrows..difficulty.maxArrows)
    }

    companion object {
        /**
         * Standard parameters for a difficulty tier. [progress] in 0..1 moves from the easy end of the
         * tier to the hard end, so difficulty rises smoothly level by level.
         */
        fun forTier(difficulty: Difficulty, progress: Double, rng: SeededRandom, shape: Shape? = null): GeneratorParams {
            val p = progress.coerceIn(0.0, 1.0)
            val span = difficulty.maxArrows - difficulty.minArrows
            val jitter = (rng.nextDouble() - 0.5) * 0.2
            val target = (difficulty.minArrows + span * (0.15 + 0.7 * (p + jitter).coerceIn(0.0, 1.0)))
                .roundToInt().coerceIn(difficulty.minArrows, difficulty.maxArrows)
            return when (difficulty) {
                Difficulty.BEGINNER -> GeneratorParams(difficulty, target, 2, 3, 0.08, 0.2 + 0.3 * p, shape)
                Difficulty.EASY -> GeneratorParams(difficulty, target, 2, 4, 0.18, 0.4 + 0.2 * p, shape)
                Difficulty.NORMAL -> GeneratorParams(difficulty, target, 2, 5, 0.26, 0.55 + 0.2 * p, shape)
                Difficulty.INTERMEDIATE -> GeneratorParams(difficulty, target, 2, 6, 0.32, 0.65 + 0.15 * p, shape)
                Difficulty.HARD -> GeneratorParams(difficulty, target, 2, 7, 0.38, 0.75 + 0.1 * p, shape)
                Difficulty.EXPERT -> GeneratorParams(difficulty, target, 3, 8, 0.45, 0.8 + 0.1 * p, shape)
                Difficulty.MASTER -> GeneratorParams(difficulty, target, 3, 9, 0.5, 0.85 + 0.1 * p, shape)
                Difficulty.GRANDMASTER -> GeneratorParams(difficulty, target, 3, 10, 0.55, 0.9 + 0.1 * p, shape)
            }
        }
    }
}

/**
 * Generates puzzles by reverse construction.
 *
 * Arrows are added one at a time in the reverse of a valid removal order. A new arrow is accepted
 * only if its forward ray (head to the edge of the board) is completely empty at the moment it is
 * placed. Its body may freely cover the rays of arrows that were placed earlier: those arrows are
 * removed later in the solution, after the new arrow has already escaped. Consequently the reverse
 * placement order is always a valid solution, circular dependencies can never form, and the
 * dependency chains created by bodies crossing older rays are what make a puzzle hard.
 *
 * Every candidate is still checked by the independent [PuzzleSolver] before it is returned.
 */
class PuzzleGenerator {

    fun generate(seed: Long, params: GeneratorParams, key: String = "seed:$seed"): Puzzle {
        val rng = SeededRandom(seed)
        val avgLen = estimateAverageLength(params)
        var area = params.targetArrows * avgLen / 0.82
        var best: Puzzle? = null
        var bestScore = Double.NEGATIVE_INFINITY
        var valid = 0
        for (attempt in 0 until 40) {
            val board = sizeBoard(area, params.shape, rng)
            val arrows = fill(board, params, rng)
            val n = arrows.size
            val d = params.difficulty
            if (n < d.minArrows) {
                area *= (params.targetArrows.toDouble() / max(1, n)).coerceIn(1.05, 1.8)
                continue
            }
            if (n > d.maxArrows) {
                area *= (params.targetArrows.toDouble() / n).coerceIn(0.55, 0.95)
                continue
            }
            val puzzle = Puzzle(key, board, arrows, d, params.shape?.id ?: "")
            val report = PuzzleSolver.validate(puzzle)
            if (!report.valid) continue
            val s = report.solve!!
            val density = arrows.sumOf { it.length }.toDouble() / board.playableCount
            val closeness = 1.0 - kotlin.math.abs(n - params.targetArrows).toDouble() / (d.maxArrows - d.minArrows + 1)
            val score = s.depth * 2.0 * params.blockBias - s.initialFree.toDouble() / n * 6.0 +
                density * 4.0 + closeness * 3.0
            if (score > bestScore) {
                bestScore = score
                best = puzzle
            }
            valid++
            if (valid >= 3) break
            // nudge towards the target count for the next candidate
            area *= (params.targetArrows.toDouble() / n).coerceIn(0.85, 1.15)
        }
        if (best == null && params.shape != null) {
            // The silhouette cannot hold this many arrows nicely: fall back to a plain board.
            return generate(seed, params.copy(shape = null), key)
        }
        return best ?: throw IllegalStateException("Could not generate a puzzle for seed $seed with $params")
    }

    private fun estimateAverageLength(p: GeneratorParams): Double =
        (p.minLength + p.maxLength) / 2.0 * 0.9

    private fun sizeBoard(area: Double, shape: Shape?, rng: SeededRandom): Board {
        val aspect = 1.0 + rng.nextDouble() * 0.35 // height / width, portrait friendly
        val box = if (shape == null) area else area / shape.measuredFill
        var w = sqrt(box / aspect).roundToInt().coerceIn(3, 40)
        var h = (w * aspect).roundToInt().coerceIn(3, 48)
        if (shape != null) {
            val minSide = if (area >= 60) 8 else 6
            w = max(w, minSide)
            h = max(h, minSide + 1)
        }
        if (w * h < 6) h = max(h, 3)
        return shape?.board(w, h) ?: Board(w, h)
    }

    /**
     * Dense "partition and peel" construction.
     *
     * 1. Partition the playable cells into snake-shaped bodies with random walks (no orientation yet).
     * 2. Peel: repeatedly pick a remaining body that has an end whose forward ray is empty of every
     *    other remaining body, orient its arrowhead at that end and remove it. The peel order is, by
     *    construction, a valid solution, so circular dependencies can never be produced.
     * 3. If no body can be peeled, split one so that a new end can escape, or as a last resort drop
     *    the smallest body (leaving an empty hole).
     *
     * Bodies deep inside the board can only leave after everything in front of them has gone,
     * which produces long dependency chains and few initial choices on large boards.
     */
    internal fun fill(board: Board, p: GeneratorParams, rng: SeededRandom): List<Arrow> {
        val owner = IntArray(board.cellCount) { -1 }
        val bodies = ArrayList<MutableList<Cell>?>()

        fun free(c: Cell) = board.isPlayable(c) && owner[board.index(c)] < 0

        // 1. partition
        val order = IntArray(board.cellCount) { it }
        rng.shuffle(order)
        for (i in order) {
            val start = board.cellAt(i)
            if (!free(start)) continue
            val len = rng.nextInt(p.minLength, p.maxLength)
            val path = ArrayList<Cell>(len)
            path += start
            owner[i] = bodies.size
            var dir = Direction.entries[rng.nextInt(4)]
            while (path.size < len) {
                val cur = path.last()
                val options = Direction.entries.filter { free(cur.step(it)) }
                if (options.isEmpty()) break
                dir = if (dir in options && !rng.chance(p.windiness)) dir else options[rng.nextInt(options.size)]
                val n = cur.step(dir)
                owner[board.index(n)] = bodies.size
                path += n
            }
            if (path.size == 1) {
                // attach a lonely cell to the end of a neighbouring body when possible
                owner[i] = -1
                for (d in Direction.entries) {
                    val n = start.step(d)
                    if (!board.inBounds(n)) continue
                    val o = owner[board.index(n)]
                    if (o < 0) continue
                    val b = bodies[o] ?: continue
                    if (b.size >= p.maxLength + 1) continue
                    if (b.last() == n) { b.add(start); owner[i] = o; break }
                    if (b.first() == n) { b.add(0, start); owner[i] = o; break }
                }
                continue
            }
            bodies += path
        }

        // 2. peel
        val alive = MutableList(bodies.size) { true }
        val result = ArrayList<List<Cell>>()

        fun rayClear(cells: List<Cell>): Boolean {
            val head = cells.last()
            val dir = Direction.between(cells[cells.size - 2], head)
            var c = head.step(dir)
            while (board.inBounds(c)) {
                if (owner[board.index(c)] >= 0) return false
                c = c.step(dir)
            }
            return true
        }

        fun orient(b: List<Cell>): List<Cell>? {
            val fwd = rayClear(b)
            val rev = rayClear(b.asReversed())
            return when {
                fwd && rev -> if (rng.chance(0.5)) b else b.asReversed().toList()
                fwd -> b
                rev -> b.asReversed().toList()
                else -> null
            }
        }

        fun release(id: Int) {
            for (c in bodies[id]!!) owner[board.index(c)] = -1
            alive[id] = false
        }

        var remaining = bodies.size
        while (remaining > 0) {
            val ids = (0 until bodies.size).filter { alive[it] }.toMutableList()
            rng.shuffle(ids)
            var peeled = false
            for (id in ids) {
                val oriented = orient(bodies[id]!!) ?: continue
                release(id)
                result += oriented
                remaining--
                peeled = true
                break
            }
            if (peeled) continue
            // 3. stuck: try splitting a body so one half can leave
            var split = false
            for (id in ids) {
                val b = bodies[id]!!
                if (b.size < 4) continue
                for (k in 2..b.size - 2) {
                    val left = b.subList(0, k).toList()
                    val right = b.subList(k, b.size).toList()
                    // temporarily mark the halves as separate owners
                    val newId = bodies.size
                    for (c in right) owner[board.index(c)] = newId
                    val ok = orient(left) != null || orient(right) != null
                    if (ok) {
                        bodies[id] = left.toMutableList()
                        bodies += right.toMutableList()
                        alive += true
                        split = true
                        break
                    }
                    for (c in right) owner[board.index(c)] = id
                }
                if (split) break
            }
            if (split) {
                remaining++
                continue
            }
            // last resort: drop the smallest body, leaving a hole
            val victim = ids.minBy { bodies[it]!!.size }
            release(victim)
            remaining--
        }

        val sorted = result.sortedWith(compareBy({ it.last().y }, { it.last().x }))
        return sorted.mapIndexed { i, cells -> Arrow(i, cells) }
    }
}
