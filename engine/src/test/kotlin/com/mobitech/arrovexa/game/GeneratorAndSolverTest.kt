package com.mobitech.arrovexa.game

import com.mobitech.arrovexa.game.engine.Difficulty
import com.mobitech.arrovexa.game.engine.PuzzleSession
import com.mobitech.arrovexa.game.engine.SessionStatus
import com.mobitech.arrovexa.game.engine.TapOutcome
import com.mobitech.arrovexa.game.generator.GeneratorParams
import com.mobitech.arrovexa.game.generator.PuzzleGenerator
import com.mobitech.arrovexa.game.generator.SeededRandom
import com.mobitech.arrovexa.game.generator.ShapeMasks
import com.mobitech.arrovexa.game.levels.LevelCodec
import com.mobitech.arrovexa.game.levels.ModePuzzles
import com.mobitech.arrovexa.game.solver.PuzzleSolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeneratorAndSolverTest {

    @Test
    fun solverDetectsCircularDependency() {
        val r = PuzzleSolver.solve(TestBoards.pinwheel)
        assertFalse(r.solvable)
        assertEquals(setOf(0, 1, 2, 3), r.stuck.toSet())
        assertFalse(PuzzleSolver.validate(TestBoards.pinwheel).valid)
    }

    @Test
    fun validatorRejectsSelfBlockingArrow() {
        val report = PuzzleSolver.validate(TestBoards.selfBlocking)
        assertFalse(report.valid)
        assertTrue(report.problems.any { "own body" in it })
    }

    @Test
    fun solverFindsOrderForSimpleBoard() {
        val r = PuzzleSolver.solve(TestBoards.simple)
        assertTrue(r.solvable)
        assertEquals(2, r.depth)
        assertEquals(2, r.initialFree)
        assertTrue(r.order.indexOf(0) < r.order.indexOf(1))
    }

    @Test
    fun generationIsDeterministic() {
        val g = PuzzleGenerator()
        for (d in Difficulty.entries) {
            val p1 = g.generate(42L + d.ordinal, GeneratorParams.forTier(d, 0.5, SeededRandom(7)))
            val p2 = g.generate(42L + d.ordinal, GeneratorParams.forTier(d, 0.5, SeededRandom(7)))
            assertEquals(p1.fingerprint, p2.fingerprint)
        }
    }

    @Test
    fun everyShapeProducesValidPuzzles() {
        val g = PuzzleGenerator()
        for ((i, shape) in ShapeMasks.all.withIndex()) {
            for (d in listOf(Difficulty.NORMAL, Difficulty.HARD)) {
                val p = g.generate(1000L + i, GeneratorParams.forTier(d, 0.5, SeededRandom(i.toLong()), shape))
                assertTrue("${shape.id}/$d: ${PuzzleSolver.validate(p)}", PuzzleSolver.validate(p).valid)
                assertEquals(shape.id, p.shape)
                assertTrue(p.board.hasMask)
            }
        }
    }

    @Test
    fun codecRoundTripsGeneratedPuzzles() {
        val g = PuzzleGenerator()
        val p = g.generate(99, GeneratorParams.forTier(Difficulty.HARD, 0.3, SeededRandom(3), ShapeMasks.HEART))
        val back = LevelCodec.decode(LevelCodec.encode(p))
        assertEquals(p.fingerprint, back.fingerprint)
        assertEquals(p.key, back.key)
        assertEquals(p.difficulty, back.difficulty)
    }

    @Test
    fun solutionReplaysThroughTheGameEngine() {
        val g = PuzzleGenerator()
        for (seed in 0L until 40L) {
            val d = Difficulty.entries[(seed % Difficulty.entries.size).toInt()]
            val p = g.generate(seed, GeneratorParams.forTier(d, (seed % 5) / 4.0, SeededRandom(seed)))
            val s = PuzzleSession(p)
            for (id in PuzzleSolver.solve(p).order) assertTrue(s.tap(id) is TapOutcome.Escaped)
            assertEquals(SessionStatus.WON, s.status)
            assertEquals(3, s.lives)
        }
    }

    @Test
    fun harderTiersHaveDeeperDependencies() {
        val g = PuzzleGenerator()
        fun avgDepth(d: Difficulty) = (0 until 12).map { i ->
            PuzzleSolver.solve(g.generate(500L + i, GeneratorParams.forTier(d, 0.5, SeededRandom(i.toLong())))).depth
        }.average()
        assertTrue(avgDepth(Difficulty.EXPERT) > avgDepth(Difficulty.NORMAL))
        assertTrue(avgDepth(Difficulty.NORMAL) > avgDepth(Difficulty.BEGINNER))
    }

    @Test
    fun modePuzzlesAreValidAndDeterministic() {
        val g = PuzzleGenerator()
        for (day in 20_000L until 20_014L) {
            val p = ModePuzzles.daily(day, g)
            assertTrue(PuzzleSolver.validate(p).valid)
            assertEquals(p.fingerprint, ModePuzzles.daily(day, g).fingerprint)
        }
        for (i in 1..12) {
            assertTrue(PuzzleSolver.validate(ModePuzzles.relax(i, g)).valid)
            assertTrue(PuzzleSolver.validate(ModePuzzles.expert(i * 13, g)).valid)
            assertTrue(PuzzleSolver.validate(ModePuzzles.endless(777L, i * 3, g)).valid)
        }
    }

    /** Generates 10,000 puzzles from distinct seeds across every tier and validates each one. */
    @Test
    fun tenThousandSeedsAreAllSolvable() {
        val g = PuzzleGenerator()
        val tiers = Difficulty.entries
        val fingerprints = HashSet<String>()
        var failures = 0
        for (i in 0 until 10_000) {
            // Spend more of the run on the faster lower tiers but cover every tier many times.
            val d = tiers[when {
                i % 10 < 4 -> i % 4
                i % 10 < 8 -> 4 + i % 2
                else -> 6 + i % 2
            }]
            val seed = SeededRandom.mix(0x7E57L, i.toLong())
            val shape = if (i % 7 == 0) ShapeMasks.all[i % ShapeMasks.all.size] else null
            val p = g.generate(seed, GeneratorParams.forTier(d, (i % 11) / 10.0, SeededRandom(seed), shape))
            val report = PuzzleSolver.validate(p)
            if (!report.valid) failures++
            fingerprints += p.fingerprint
        }
        assertEquals(0, failures)
        assertTrue("too many duplicate layouts: ${fingerprints.size}", fingerprints.size >= 9_950)
    }
}
