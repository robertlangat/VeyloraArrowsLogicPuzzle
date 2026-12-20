package com.mobitech.arrovexa.game.generator

import com.mobitech.arrovexa.game.engine.Board
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Silhouette masks for special puzzle boards. Each shape is either an implicit function sampled at
 * cell centres (scales to any size) or a small original pixel template scaled with nearest
 * neighbour sampling. The [fill] factor is roughly the fraction of the bounding box that is
 * playable, which the generator uses to size the board.
 */
sealed class Shape(val id: String, val displayName: String, val fill: Double) {
    abstract fun contains(x: Int, y: Int, w: Int, h: Int): Boolean

    /** Measured fraction of the bounding box that is playable (sampled once at 48x56). */
    val measuredFill: Double by lazy {
        var n = 0
        for (y in 0 until 56) for (x in 0 until 48) if (contains(x, y, 48, 56)) n++
        n / (48.0 * 56.0)
    }

    fun board(w: Int, h: Int): Board {
        val m = BooleanArray(w * h)
        for (y in 0 until h) for (x in 0 until w) m[y * w + x] = contains(x, y, w, h)
        return Board(w, h, m)
    }

    /** Implicit shape on normalised coordinates in [-1, 1] (y grows downwards). */
    class Implicit(id: String, name: String, fill: Double, val f: (Double, Double) -> Boolean) : Shape(id, name, fill) {
        override fun contains(x: Int, y: Int, w: Int, h: Int): Boolean {
            val nx = (x + 0.5) / w * 2.0 - 1.0
            val ny = (y + 0.5) / h * 2.0 - 1.0
            return f(nx, ny)
        }
    }

    /** Pixel template, `#` = playable. */
    class Template(id: String, name: String, fill: Double, rows: List<String>) : Shape(id, name, fill) {
        private val tw = rows.maxOf { it.length }
        private val th = rows.size
        private val grid = rows.map { it.padEnd(tw, '.') }
        override fun contains(x: Int, y: Int, w: Int, h: Int): Boolean {
            val tx = ((x + 0.5) * tw / w).toInt().coerceIn(0, tw - 1)
            val ty = ((y + 0.5) * th / h).toInt().coerceIn(0, th - 1)
            return grid[ty][tx] == '#'
        }
    }
}

object ShapeMasks {
    private fun polarR(nx: Double, ny: Double) = sqrt(nx * nx + ny * ny)
    private fun theta(nx: Double, ny: Double) = atan2(-ny, nx)

    val HEART = Shape.Implicit("heart", "Heart", 0.62) { nx, ny ->
        val x = nx * 1.22
        val y = -ny * 1.25 + 0.22
        val a = x * x + y * y - 1
        a * a * a - x * x * y * y * y <= 0
    }

    val STAR = Shape.Implicit("star", "Star", 0.5) { nx, ny ->
        val r = polarR(nx, ny * 1.02 - 0.06)
        val t = theta(nx, ny * 1.02 - 0.06) - PI / 2
        val seg = 2 * PI / 5
        var a = ((t % seg) + seg) % seg
        if (a > seg / 2) a = seg - a
        val k = a / (seg / 2)
        r <= 1.02 * (1 - k) + 0.5 * k
    }

    val CIRCLE = Shape.Implicit("circle", "Circle", 0.78) { nx, ny -> nx * nx + ny * ny <= 1.04 }

    val DIAMOND = Shape.Implicit("diamond", "Diamond", 0.55) { nx, ny -> abs(nx) + abs(ny) <= 1.08 }

    val RING = Shape.Implicit("ring", "Ring", 0.6) { nx, ny ->
        val r = polarR(nx, ny)
        r <= 1.04 && r >= 0.42
    }

    val HEXAGON = Shape.Implicit("hexagon", "Hexagon", 0.72) { nx, ny ->
        abs(ny) <= 0.95 && abs(nx) * 0.95 + abs(ny) * 0.5 <= 0.98
    }

    val FLOWER = Shape.Implicit("flower", "Flower", 0.62) { nx, ny ->
        val r = polarR(nx, ny)
        val t = theta(nx, ny)
        r <= 0.5 + 0.52 * abs(cos(2.5 * t))
    }

    val BUTTERFLY = Shape.Implicit("butterfly", "Butterfly", 0.6) { nx, ny ->
        fun disc(cx: Double, cy: Double, r: Double, sx: Double = 1.0) =
            ((nx - cx) / sx) * ((nx - cx) / sx) + (ny - cy) * (ny - cy) <= r * r
        abs(nx) <= 0.12 && ny in -0.75..0.85 ||
            disc(-0.48, -0.38, 0.56) || disc(0.48, -0.38, 0.56) ||
            disc(-0.42, 0.48, 0.44) || disc(0.42, 0.48, 0.44)
    }

    val MOUNTAIN = Shape.Implicit("mountain", "Mountains", 0.55) { nx, ny ->
        val peaks = maxOf(0.98 - 1.55 * abs(nx + 0.28), 0.72 - 1.45 * abs(nx - 0.5), 0.18)
        ny >= 1 - 2 * peaks
    }

    val WAVE = Shape.Implicit("wave", "Wave", 0.6) { nx, ny ->
        abs(ny - 0.42 * sin(PI * nx * 1.4)) <= 0.5
    }

    val CROSS = Shape.Implicit("cross", "Cross", 0.56) { nx, ny ->
        abs(nx) <= 0.36 || abs(ny) <= 0.36
    }

    val HOURGLASS = Shape.Implicit("hourglass", "Hourglass", 0.6) { nx, ny ->
        abs(nx) <= abs(ny) * 0.9 + 0.22
    }

    val ROCKET = Shape.Template(
        "rocket", "Rocket", 0.5,
        listOf(
            "....##....",
            "...####...",
            "..######..",
            "..######..",
            "..######..",
            "..######..",
            "..######..",
            ".########.",
            "##########",
            "###.##.###",
            "##..##..##",
            "....##....",
        ),
    )

    val CAT = Shape.Template(
        "cat", "Cat", 0.62,
        listOf(
            "##......##",
            "###....###",
            "##########",
            "##########",
            "##########",
            "##########",
            ".########.",
            "..######..",
            ".########.",
            "##########",
            "##########",
            ".###..###.",
        ),
    )

    val FISH = Shape.Template(
        "fish", "Fish", 0.6,
        listOf(
            "....#####.....",
            "..#########..#",
            ".###########.#",
            "#############.",
            "#############.",
            ".###########.#",
            "..#########..#",
            "....#####.....",
        ),
    )

    val LETTER_A = Shape.Template(
        "letter_a", "Letter A", 0.58,
        listOf(
            "...####...",
            "..######..",
            ".###..###.",
            ".###..###.",
            "###....###",
            "##########",
            "##########",
            "###....###",
            "###....###",
            "###....###",
        ),
    )

    val LETTER_X = Shape.Implicit("letter_x", "Letter X", 0.52) { nx, ny ->
        abs(nx - ny) <= 0.5 || abs(nx + ny) <= 0.5
    }

    val DIGIT_7 = Shape.Template(
        "digit_7", "Number 7", 0.48,
        listOf(
            "##########",
            "##########",
            "......####",
            ".....####.",
            "....####..",
            "...####...",
            "...###....",
            "..####....",
            "..###.....",
            "..###.....",
        ),
    )

    val DIGIT_8 = Shape.Template(
        "digit_8", "Number 8", 0.62,
        listOf(
            ".########.",
            "####..####",
            "###....###",
            "####..####",
            ".########.",
            "####..####",
            "###....###",
            "###....###",
            "####..####",
            ".########.",
        ),
    )

    val all: List<Shape> = listOf(
        HEART, STAR, BUTTERFLY, FLOWER, CAT, FISH, DIAMOND, CIRCLE, MOUNTAIN, ROCKET,
        HEXAGON, RING, CROSS, HOURGLASS, WAVE, LETTER_A, LETTER_X, DIGIT_7, DIGIT_8,
    )

    /** Silhouettes that fill at least 55% of their bounding box. */
    val compact: List<Shape> by lazy { all.filter { it.measuredFill >= 0.55 } }

    fun byId(id: String): Shape? = all.firstOrNull { it.id == id }
}
