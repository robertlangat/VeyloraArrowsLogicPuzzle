package com.mobitech.arrovexa.game.engine

/**
 * Geometry for snake-like motion. An arrow moves along a "track": its own body from tail to head
 * followed by the straight line the head travels in its facing direction. At offset `s` (in cells,
 * may be fractional) the body covers track positions `s .. s + length - 1`, so every segment
 * follows the arrowhead around the corners it already occupied.
 */
object ArrowPath {

    /** Track long enough for the whole arrow to leave the bounding box. */
    fun exitTrack(arrow: Arrow, board: Board): List<Cell> {
        val steps = distanceToEdge(arrow, board) + arrow.length + 1
        val out = ArrayList<Cell>(arrow.length + steps)
        out += arrow.cells
        var c = arrow.head
        repeat(steps) {
            c = c.step(arrow.direction)
            out += c
        }
        return out
    }

    /** Cells between the head and the outside of the bounding box. */
    fun distanceToEdge(arrow: Arrow, board: Board): Int = when (arrow.direction) {
        Direction.UP -> arrow.head.y
        Direction.DOWN -> board.height - 1 - arrow.head.y
        Direction.LEFT -> arrow.head.x
        Direction.RIGHT -> board.width - 1 - arrow.head.x
    }

    /** Offset at which the tail has fully left the board. */
    fun exitDistance(arrow: Arrow, board: Board): Int = distanceToEdge(arrow, board) + arrow.length

    /**
     * Point at fractional index [t] along [track] (cell coordinates, cell centre = integer + 0.5).
     * Returns x, y packed in a pair of floats.
     */
    fun pointAt(track: List<Cell>, t: Float): Pair<Float, Float> {
        if (t <= 0f) return track[0].x + 0.5f to track[0].y + 0.5f
        val i = t.toInt().coerceAtMost(track.size - 2)
        val f = (t - i).coerceIn(0f, 1f)
        val a = track[i]
        val b = track[i + 1]
        return (a.x + (b.x - a.x) * f + 0.5f) to (a.y + (b.y - a.y) * f + 0.5f)
    }
}
