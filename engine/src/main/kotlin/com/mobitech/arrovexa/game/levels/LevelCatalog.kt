package com.mobitech.arrovexa.game.levels

import com.mobitech.arrovexa.game.engine.Arrow
import com.mobitech.arrovexa.game.engine.Board
import com.mobitech.arrovexa.game.engine.Difficulty
import com.mobitech.arrovexa.game.engine.Puzzle
import com.mobitech.arrovexa.game.generator.GeneratorParams
import com.mobitech.arrovexa.game.generator.PuzzleGenerator
import com.mobitech.arrovexa.game.generator.SeededRandom
import com.mobitech.arrovexa.game.generator.Shape
import com.mobitech.arrovexa.game.generator.ShapeMasks

/**
 * Maps classic level numbers to difficulty tiers, chapters, shapes and seeds. Levels 1..8 are
 * hand-designed; every other level is produced deterministically by the generator from its seed,
 * so the catalogue can grow past 10,000 levels without shipping more data.
 */
object LevelCatalog {
    const val INITIAL_LEVELS = 1000
    const val LEVELS_PER_CHAPTER = 25
    const val GENERATOR_VERSION = 1
    private const val CLASSIC_SALT = 0x41_72_72_6F_76_65_78_61L // "Arrovexa"

    private val tiers: List<Pair<IntRange, Difficulty>> = listOf(
        1..20 to Difficulty.BEGINNER,
        21..50 to Difficulty.EASY,
        51..100 to Difficulty.NORMAL,
        101..200 to Difficulty.INTERMEDIATE,
        201..400 to Difficulty.HARD,
        401..600 to Difficulty.EXPERT,
        601..800 to Difficulty.MASTER,
        801..1000 to Difficulty.GRANDMASTER,
    )

    fun difficultyFor(level: Int): Difficulty {
        require(level >= 1)
        return tiers.firstOrNull { level in it.first }?.second ?: Difficulty.GRANDMASTER
    }

    fun tierRange(d: Difficulty): IntRange = tiers.first { it.second == d }.first

    /** Position of the level inside its tier, 0..1. Levels past 1000 cycle through the top tier. */
    fun progressInTier(level: Int): Double {
        if (level > INITIAL_LEVELS) return ((level - INITIAL_LEVELS - 1) % 200) / 199.0
        val r = tierRange(difficultyFor(level))
        return if (r.last == r.first) 0.0 else (level - r.first).toDouble() / (r.last - r.first)
    }

    fun chapterOf(level: Int): Int = (level - 1) / LEVELS_PER_CHAPTER + 1
    fun chapterRange(chapter: Int): IntRange =
        ((chapter - 1) * LEVELS_PER_CHAPTER + 1)..(chapter * LEVELS_PER_CHAPTER)
    val chapterCount: Int get() = INITIAL_LEVELS / LEVELS_PER_CHAPTER

    /**
     * Every 6th level from level 54 on is a silhouette board; shapes rotate through the collection.
     * On the largest tiers only compact silhouettes are used so boards stay a comfortable size.
     */
    fun shapeFor(level: Int): Shape? {
        if (level < 54 || level % 6 != 0) return null
        val pool = if (difficultyFor(level) >= Difficulty.MASTER) ShapeMasks.compact else ShapeMasks.all
        return pool[(level / 6) % pool.size]
    }

    fun seedFor(level: Int, variant: Int = 0): Long =
        SeededRandom.mix(CLASSIC_SALT, GENERATOR_VERSION.toLong(), level.toLong(), variant.toLong())

    fun key(level: Int) = "classic:$level"

    /** Builds a classic level from scratch (used by the build-time exporter and for levels > 1000). */
    fun generate(level: Int, generator: PuzzleGenerator = PuzzleGenerator(), variant: Int = 0): Puzzle {
        if (level <= HandcraftedLevels.count) return HandcraftedLevels.level(level)
        val seed = seedFor(level, variant)
        val rng = SeededRandom(seed xor 0x5DEECE66DL)
        val params = GeneratorParams.forTier(difficultyFor(level), progressInTier(level), rng, shapeFor(level))
        return generator.generate(seed, params, key(level))
    }
}

/**
 * Text format for shipped level packs, one level per line:
 * `key|DIFFICULTY|shape|width|height|mask|arrow;arrow;...` where each arrow is `x,y:MOVES`.
 */
object LevelCodec {
    fun encode(p: Puzzle): String = buildString {
        append(p.key).append('|').append(p.difficulty.name).append('|').append(p.shape).append('|')
        append(p.board.width).append('|').append(p.board.height).append('|').append(p.board.maskString()).append('|')
        p.arrows.joinTo(this, ";") { it.encode() }
    }

    fun decode(line: String): Puzzle {
        val parts = line.trim().split('|')
        require(parts.size == 7) { "Malformed level line" }
        val board = Board.fromMaskString(parts[3].toInt(), parts[4].toInt(), parts[5])
        val arrows = parts[6].split(';').filter { it.isNotBlank() }.mapIndexed { i, s -> Arrow.decode(i, s) }
        return Puzzle(parts[0], board, arrows, Difficulty.valueOf(parts[1]), parts[2])
    }

    fun decodePack(text: String): List<Puzzle> =
        text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.map(::decode).toList()
}
