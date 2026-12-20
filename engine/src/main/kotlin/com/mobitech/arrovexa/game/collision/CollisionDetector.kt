package com.mobitech.arrovexa.game.collision

import com.mobitech.arrovexa.game.engine.Arrow
import com.mobitech.arrovexa.game.engine.Board
import com.mobitech.arrovexa.game.engine.Cell

/** Result of checking an arrow's forward path. */
sealed interface PathCheck {
    /** Cells (inside the bounding box) the head crosses on its way out. */
    val path: List<Cell>

    data class Clear(override val path: List<Cell>) : PathCheck

    /**
     * Blocked by [blockerId] at [blockedAt]. [freeSteps] is how many cells the head can still
     * travel before touching the obstacle: used for the nudge-and-bounce animation.
     */
    data class Blocked(
        override val path: List<Cell>,
        val blockerId: Int,
        val blockedAt: Cell,
        val freeSteps: Int,
    ) : PathCheck

    /** The forward ray runs back into the arrow's own body (an invalid layout; never generated). */
    data class SelfBlocked(override val path: List<Cell>, val blockedAt: Cell, val freeSteps: Int) : PathCheck
}

/**
 * Grid-based collision detection. The board keeps an occupancy grid where each cell holds the id
 * of the arrow covering it, or [EMPTY]. An arrow escapes by sliding its head straight forward
 * until it leaves the bounding box while the body follows the same track, so the only cells that
 * must be empty are those on the forward ray from the head (plus the arrow must not cross itself).
 */
class CollisionDetector(private val board: Board) {

    /** Every cell on the forward ray from the head to the edge of the bounding box, excluding the head. */
    fun forwardRay(arrow: Arrow): List<Cell> {
        val out = ArrayList<Cell>()
        var c = arrow.head.step(arrow.direction)
        while (board.inBounds(c)) {
            out += c
            c = c.step(arrow.direction)
        }
        return out
    }

    fun check(arrow: Arrow, occupancy: IntArray): PathCheck {
        val ray = forwardRay(arrow)
        val own = arrow.cells.toHashSet()
        for ((i, c) in ray.withIndex()) {
            if (c in own) return PathCheck.SelfBlocked(ray, c, i)
            val occ = occupancy[board.index(c)]
            if (occ != EMPTY && occ != arrow.id) return PathCheck.Blocked(ray, occ, c, i)
        }
        return PathCheck.Clear(ray)
    }

    fun canEscape(arrow: Arrow, occupancy: IntArray): Boolean = check(arrow, occupancy) is PathCheck.Clear

    companion object {
        const val EMPTY = -1

        fun buildOccupancy(board: Board, arrows: Collection<Arrow>): IntArray {
            val occ = IntArray(board.cellCount) { EMPTY }
            for (a in arrows) for (c in a.cells) {
                require(board.isPlayable(c)) { "Arrow ${a.id} leaves the playable area at $c" }
                val i = board.index(c)
                require(occ[i] == EMPTY) { "Arrows ${occ[i]} and ${a.id} overlap at $c" }
                occ[i] = a.id
            }
            return occ
        }
    }
}
