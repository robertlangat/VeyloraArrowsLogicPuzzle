package com.mobitech.arrovexa.game

import com.mobitech.arrovexa.game.engine.Difficulty
import com.mobitech.arrovexa.game.engine.PuzzleSession
import com.mobitech.arrovexa.game.engine.SessionStatus
import com.mobitech.arrovexa.game.engine.TapOutcome
import com.mobitech.arrovexa.game.levels.HandcraftedLevels
import com.mobitech.arrovexa.game.levels.LevelCatalog
import com.mobitech.arrovexa.game.levels.LevelCodec
import com.mobitech.arrovexa.game.levels.LevelPackExporter
import com.mobitech.arrovexa.game.solver.PuzzleSolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LevelCatalogTest {

    private fun packFile(): File {
        val candidates = listOf(
            File("../app/src/main/assets/levels/classic_v1.txt"),
            File("app/src/main/assets/levels/classic_v1.txt"),
        )
        return candidates.first { it.exists() }
    }

    @Test
    fun difficultyBandsMatchTheDesign() {
        assertEquals(Difficulty.BEGINNER, LevelCatalog.difficultyFor(1))
        assertEquals(Difficulty.BEGINNER, LevelCatalog.difficultyFor(20))
        assertEquals(Difficulty.EASY, LevelCatalog.difficultyFor(21))
        assertEquals(Difficulty.NORMAL, LevelCatalog.difficultyFor(100))
        assertEquals(Difficulty.INTERMEDIATE, LevelCatalog.difficultyFor(101))
        assertEquals(Difficulty.HARD, LevelCatalog.difficultyFor(400))
        assertEquals(Difficulty.EXPERT, LevelCatalog.difficultyFor(401))
        assertEquals(Difficulty.MASTER, LevelCatalog.difficultyFor(800))
        assertEquals(Difficulty.GRANDMASTER, LevelCatalog.difficultyFor(801))
        assertEquals(Difficulty.GRANDMASTER, LevelCatalog.difficultyFor(12_000))
        assertEquals(40, LevelCatalog.chapterCount)
        assertEquals(26..50, LevelCatalog.chapterRange(2))
    }

    @Test
    fun handcraftedLevelsAreValidAndGrowInSize() {
        for (n in 1..HandcraftedLevels.count) {
            val p = HandcraftedLevels.level(n)
            assertTrue("level $n: ${PuzzleSolver.validate(p)}", PuzzleSolver.validate(p).valid)
        }
        assertTrue(HandcraftedLevels.level(HandcraftedLevels.count).arrowCount > HandcraftedLevels.level(1).arrowCount)
        assertTrue(PuzzleSolver.validate(HandcraftedLevels.tutorial).valid)
    }

    /** Every shipped level is decoded, validated by the independent solver and replayed through the engine. */
    @Test
    fun allShippedLevelsAreValidUniqueAndInRange() {
        val levels = LevelCodec.decodePack(packFile().readText())
        assertEquals(LevelCatalog.INITIAL_LEVELS, levels.size)
        val fingerprints = HashSet<String>()
        levels.forEachIndexed { i, p ->
            val number = i + 1
            assertEquals(LevelCatalog.key(number), p.key)
            assertEquals(LevelCatalog.difficultyFor(number), p.difficulty)
            val report = PuzzleSolver.validate(p)
            assertTrue("level $number: $report", report.valid)
            assertTrue("duplicate layout at level $number", fingerprints.add(p.fingerprint))
            val s = PuzzleSession(p)
            for (id in report.solve!!.order) assertTrue(s.tap(id) is TapOutcome.Escaped)
            assertEquals(SessionStatus.WON, s.status)
        }
    }

    @Test
    fun shippedPackMatchesTheGenerator() {
        val shipped = LevelCodec.decodePack(packFile().readText()).map { it.fingerprint }
        val fresh = LevelPackExporter.build().map { LevelCodec.decode(it).fingerprint }
        assertEquals(fresh, shipped)
    }

    @Test
    fun levelsBeyondTheInitialPackCanBeGenerated() {
        for (level in listOf(1001, 2500, 10_000, 10_001)) {
            val p = LevelCatalog.generate(level)
            assertTrue(PuzzleSolver.validate(p).valid)
            assertEquals(Difficulty.GRANDMASTER, p.difficulty)
        }
    }

    @Test
    fun shapedBoardsAppearInTheCatalogue() {
        val shaped = (1..LevelCatalog.INITIAL_LEVELS).mapNotNull { LevelCatalog.shapeFor(it)?.id }.toSet()
        assertTrue("only ${shaped.size} shapes used", shaped.size >= 12)
    }
}
