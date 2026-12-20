package com.mobitech.arrovexa.game.levels

import com.mobitech.arrovexa.game.engine.Difficulty
import com.mobitech.arrovexa.game.engine.Puzzle
import com.mobitech.arrovexa.game.generator.GeneratorParams
import com.mobitech.arrovexa.game.generator.PuzzleGenerator
import com.mobitech.arrovexa.game.generator.SeededRandom
import com.mobitech.arrovexa.game.generator.ShapeMasks

/** Deterministic puzzles for the non-classic game modes. Each mode has its own seed space. */
object ModePuzzles {
    private const val DAILY_SALT = 0x0D_A1_1EL
    private const val RELAX_SALT = 0x5E_1A_A1L
    private const val EXPERT_SALT = 0x0E_8E_27L
    private const val ENDLESS_SALT = 0x0E_4D_1E_55L

    private fun build(salt: Long, index: Long, difficulty: Difficulty, progress: Double, key: String,
                      generator: PuzzleGenerator, shapeIndex: Int? = null, winding: Boolean = false): Puzzle {
        val seed = SeededRandom.mix(salt, LevelCatalog.GENERATOR_VERSION.toLong(), index)
        val rng = SeededRandom(seed xor 0x5DEECE66DL)
        val shape = shapeIndex?.let { ShapeMasks.all[Math.floorMod(it, ShapeMasks.all.size)] }
        var params = GeneratorParams.forTier(difficulty, progress, rng, shape)
        if (winding) {
            params = params.copy(windiness = (params.windiness + 0.2).coerceAtMost(0.8), maxLength = params.maxLength + 2,
                blockBias = 1.0)
        }
        return generator.generate(seed, params, key)
    }

    /** Day of week for an epoch day, 0 = Monday. */
    fun dayOfWeek(epochDay: Long): Int = Math.floorMod(epochDay + 3, 7L).toInt()

    /** Daily challenges get harder through the week: Monday is Normal, the weekend is Hard. */
    fun dailyDifficulty(epochDay: Long): Difficulty = when (dayOfWeek(epochDay)) {
        0, 1 -> Difficulty.NORMAL
        2, 3, 4 -> Difficulty.INTERMEDIATE
        else -> Difficulty.HARD
    }

    fun daily(epochDay: Long, generator: PuzzleGenerator = PuzzleGenerator()): Puzzle {
        val shapeIndex = if (dayOfWeek(epochDay) == 6) (epochDay / 7).toInt() else null
        return build(DAILY_SALT, epochDay, dailyDifficulty(epochDay), 0.5, "daily:$epochDay", generator, shapeIndex)
    }

    fun relaxDifficulty(index: Int): Difficulty = when (Math.floorMod(index, 6)) {
        0, 1 -> Difficulty.EASY
        2, 3, 4 -> Difficulty.NORMAL
        else -> Difficulty.INTERMEDIATE
    }

    fun relax(index: Int, generator: PuzzleGenerator = PuzzleGenerator()): Puzzle =
        build(RELAX_SALT, index.toLong(), relaxDifficulty(index), (index % 10) / 9.0, "relax:$index", generator,
            if (index % 3 == 2) index else null)

    fun expertDifficulty(index: Int): Difficulty = when {
        index <= 40 -> Difficulty.EXPERT
        index <= 120 -> Difficulty.MASTER
        else -> Difficulty.GRANDMASTER
    }

    fun expert(index: Int, generator: PuzzleGenerator = PuzzleGenerator()): Puzzle =
        build(EXPERT_SALT, index.toLong(), expertDifficulty(index), (index % 40) / 39.0, "expert:$index", generator,
            if (index % 5 == 0) index else null, winding = true)

    /** Endless runs ramp up one tier every few puzzles and then stay at the top. */
    fun endlessDifficulty(step: Int): Difficulty {
        val tiers = Difficulty.entries
        return tiers[(step / 4).coerceIn(0, tiers.size - 1)]
    }

    fun endless(runSeed: Long, step: Int, generator: PuzzleGenerator = PuzzleGenerator()): Puzzle =
        build(ENDLESS_SALT xor runSeed, step.toLong(), endlessDifficulty(step), (step % 4) / 3.0,
            "endless:$runSeed:$step", generator)
}
