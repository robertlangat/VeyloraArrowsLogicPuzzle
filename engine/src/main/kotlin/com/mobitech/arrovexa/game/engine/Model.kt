package com.mobitech.arrovexa.game.engine

/** The four directions an arrowhead can face. Screen coordinates: y grows downwards. */
enum class Direction(val dx: Int, val dy: Int, val symbol: Char) {
    UP(0, -1, 'U'),
    DOWN(0, 1, 'D'),
    LEFT(-1, 0, 'L'),
    RIGHT(1, 0, 'R');

    val opposite: Direction
        get() = when (this) {
            UP -> DOWN
            DOWN -> UP
            LEFT -> RIGHT
            RIGHT -> LEFT
        }

    companion object {
        fun fromSymbol(c: Char): Direction = entries.firstOrNull { it.symbol == c }
            ?: throw IllegalArgumentException("Unknown direction symbol '$c'")

        /** Direction of a unit step between two orthogonally adjacent cells. */
        fun between(from: Cell, to: Cell): Direction {
            val dx = to.x - from.x
            val dy = to.y - from.y
            return entries.firstOrNull { it.dx == dx && it.dy == dy }
                ?: throw IllegalArgumentException("Cells $from and $to are not adjacent")
        }
    }
}

/** A grid coordinate. Cells may lie outside the board while an arrow animates away. */
data class Cell(val x: Int, val y: Int) {
    fun step(d: Direction, n: Int = 1): Cell = Cell(x + d.dx * n, y + d.dy * n)
    fun isAdjacentTo(o: Cell): Boolean = kotlin.math.abs(x - o.x) + kotlin.math.abs(y - o.y) == 1
    override fun toString(): String = "($x,$y)"
}

/**
 * An arrow is an ordered chain of orthogonally adjacent cells running from its tail to its head.
 * The arrowhead faces along the last segment, so the body always flows into the head.
 */
class Arrow(val id: Int, val cells: List<Cell>) {
    init {
        require(cells.size >= 2) { "Arrow $id must span at least two cells" }
        for (i in 1 until cells.size) {
            require(cells[i - 1].isAdjacentTo(cells[i])) { "Arrow $id body is not contiguous at index $i" }
        }
        require(cells.toSet().size == cells.size) { "Arrow $id body overlaps itself" }
    }

    val head: Cell get() = cells.last()
    val tail: Cell get() = cells.first()
    val length: Int get() = cells.size
    val direction: Direction = Direction.between(cells[cells.size - 2], cells.last())

    /** Number of direction changes along the body: 0 = straight, 1 = L, 2 = U/zigzag, more = winding. */
    val turns: Int by lazy {
        var t = 0
        for (i in 2 until cells.size) {
            if (Direction.between(cells[i - 2], cells[i - 1]) != Direction.between(cells[i - 1], cells[i])) t++
        }
        t
    }

    /** Compact encoding: tail cell followed by the move list, e.g. `3,4:RRDL`. */
    fun encode(): String = buildString {
        append(tail.x).append(',').append(tail.y).append(':')
        for (i in 1 until cells.size) append(Direction.between(cells[i - 1], cells[i]).symbol)
    }

    override fun equals(other: Any?): Boolean = other is Arrow && other.id == id && other.cells == cells
    override fun hashCode(): Int = id * 31 + cells.hashCode()
    override fun toString(): String = "Arrow#$id[${encode()}]"

    companion object {
        fun decode(id: Int, text: String): Arrow {
            val (start, moves) = text.split(':', limit = 2)
            val (sx, sy) = start.split(',').map { it.trim().toInt() }
            val cells = ArrayList<Cell>(moves.length + 1)
            var c = Cell(sx, sy)
            cells += c
            for (m in moves) {
                c = c.step(Direction.fromSymbol(m))
                cells += c
            }
            return Arrow(id, cells)
        }
    }
}

/**
 * The playfield: a rectangular bounding box with an optional mask that carves out a silhouette
 * (heart, star, rocket...). Arrows may only sit on mask cells, but escape rays travel through
 * masked-out holes freely until they leave the bounding box.
 */
class Board(val width: Int, val height: Int, private val mask: BooleanArray? = null) {
    init {
        require(width in 2..64 && height in 2..64) { "Board size out of range: ${width}x$height" }
        require(mask == null || mask.size == width * height) { "Mask size mismatch" }
    }

    fun inBounds(c: Cell): Boolean = c.x in 0 until width && c.y in 0 until height
    fun inBounds(x: Int, y: Int): Boolean = x in 0 until width && y in 0 until height
    fun isPlayable(c: Cell): Boolean = inBounds(c) && (mask == null || mask[index(c)])
    fun isPlayable(x: Int, y: Int): Boolean = inBounds(x, y) && (mask == null || mask[y * width + x])
    fun index(c: Cell): Int = c.y * width + c.x
    fun cellAt(index: Int): Cell = Cell(index % width, index / width)
    val cellCount: Int get() = width * height
    val playableCount: Int by lazy { if (mask == null) width * height else mask.count { it } }
    val hasMask: Boolean get() = mask != null

    fun maskString(): String = if (mask == null) "" else buildString {
        for (y in 0 until height) {
            if (y > 0) append('/')
            for (x in 0 until width) append(if (mask[y * width + x]) '#' else '.')
        }
    }

    companion object {
        fun fromMaskString(width: Int, height: Int, text: String): Board {
            if (text.isBlank()) return Board(width, height, null)
            val rows = text.split('/')
            require(rows.size == height) { "Mask has ${rows.size} rows, expected $height" }
            val m = BooleanArray(width * height)
            rows.forEachIndexed { y, row ->
                require(row.length == width) { "Mask row $y has ${row.length} columns, expected $width" }
                row.forEachIndexed { x, ch -> m[y * width + x] = ch == '#' }
            }
            return Board(width, height, m)
        }
    }
}

enum class Difficulty(val label: String, val minArrows: Int, val maxArrows: Int) {
    BEGINNER("Beginner", 3, 8),
    EASY("Easy", 8, 15),
    NORMAL("Normal", 15, 25),
    INTERMEDIATE("Intermediate", 25, 40),
    HARD("Hard", 40, 60),
    EXPERT("Expert", 60, 80),
    MASTER("Master", 80, 120),
    GRANDMASTER("Grandmaster", 120, 180);
}

/** An immutable puzzle definition. */
class Puzzle(
    val key: String,
    val board: Board,
    val arrows: List<Arrow>,
    val difficulty: Difficulty,
    val shape: String = "",
) {
    init {
        arrows.forEachIndexed { i, a -> require(a.id == i) { "Arrow ids must be 0..n-1 in order" } }
    }

    val arrowCount: Int get() = arrows.size

    /** Order-independent fingerprint of the layout used to detect duplicates. */
    val fingerprint: String by lazy {
        val body = arrows.map { it.encode() }.sorted().joinToString(";")
        "${board.width}x${board.height}|${board.maskString()}|$body"
    }
}
