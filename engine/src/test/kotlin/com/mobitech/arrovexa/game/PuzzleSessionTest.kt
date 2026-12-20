package com.mobitech.arrovexa.game

import com.mobitech.arrovexa.game.engine.Cell
import com.mobitech.arrovexa.game.engine.PuzzleSession
import com.mobitech.arrovexa.game.engine.SessionRules
import com.mobitech.arrovexa.game.engine.SessionSnapshot
import com.mobitech.arrovexa.game.engine.SessionStatus
import com.mobitech.arrovexa.game.engine.TapOutcome
import com.mobitech.arrovexa.game.levels.HandcraftedLevels
import com.mobitech.arrovexa.game.levels.LevelCatalog
import com.mobitech.arrovexa.game.solver.PuzzleSolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleSessionTest {

    @Test
    fun freeArrowEscapesAndFreesTheNext() {
        val s = PuzzleSession(TestBoards.simple)
        val out = s.tap(0)
        assertTrue(out is TapOutcome.Escaped)
        assertTrue(s.isRemoved(0))
        assertNull(s.arrowIdAt(Cell(2, 0)))
        assertTrue(s.tap(1) is TapOutcome.Escaped)
        assertEquals(1, s.remainingCount)
        assertEquals(3, s.lives)
    }

    @Test
    fun blockedTapCostsOneLifeAndChangesNothingElse() {
        val s = PuzzleSession(TestBoards.simple)
        val out = s.tap(1)
        assertTrue(out is TapOutcome.Blocked)
        out as TapOutcome.Blocked
        assertEquals(0, out.blockerId)
        assertEquals(2, out.livesLeft)
        assertEquals(2, s.lives)
        assertEquals(1, s.mistakes)
        assertEquals(3, s.remainingCount)
        assertFalse(s.isRemoved(1))
    }

    @Test
    fun correctMovesNeverCostLives() {
        val s = PuzzleSession(TestBoards.simple)
        s.tap(0); s.tap(2); s.tap(1)
        assertEquals(3, s.lives)
        assertEquals(0, s.mistakes)
        assertEquals(100, s.accuracy)
    }

    @Test
    fun losingAllHeartsFailsTheLevel() {
        val s = PuzzleSession(TestBoards.simple)
        repeat(2) { assertFalse((s.tap(1) as TapOutcome.Blocked).failed) }
        val last = s.tap(1) as TapOutcome.Blocked
        assertTrue(last.failed)
        assertEquals(SessionStatus.FAILED, s.status)
        assertEquals(TapOutcome.Ignored, s.tap(0))
    }

    @Test
    fun extraLifeContinuesAFailedLevel() {
        val s = PuzzleSession(TestBoards.simple)
        repeat(3) { s.tap(1) }
        assertTrue(s.grantExtraLife())
        assertEquals(SessionStatus.PLAYING, s.status)
        assertEquals(1, s.lives)
        assertTrue(s.tap(0) is TapOutcome.Escaped)
    }

    @Test
    fun relaxModeHasUnlimitedLives() {
        val s = PuzzleSession(TestBoards.simple, SessionRules.RELAX)
        repeat(20) { s.tap(1) }
        assertEquals(SessionStatus.PLAYING, s.status)
        assertEquals(20, s.mistakes)
        assertFalse(s.grantExtraLife())
    }

    @Test
    fun clearingEveryArrowCompletesTheLevel() {
        val s = PuzzleSession(TestBoards.simple)
        s.tap(0); s.tap(1)
        val last = s.tap(2) as TapOutcome.Escaped
        assertTrue(last.completed)
        assertEquals(SessionStatus.WON, s.status)
        assertEquals(TapOutcome.Ignored, s.tap(2))
    }

    @Test
    fun removedArrowCannotBeTappedTwice() {
        val s = PuzzleSession(TestBoards.simple)
        s.tap(0)
        assertEquals(TapOutcome.Ignored, s.tap(0))
        assertEquals(1, s.taps)
    }

    @Test
    fun undoRestoresTheLastArrow() {
        val s = PuzzleSession(TestBoards.simple)
        assertFalse(s.canUndo)
        s.tap(0)
        s.tap(1)
        assertEquals(1, s.undo())
        assertFalse(s.isRemoved(1))
        assertEquals(1, s.arrowIdAt(Cell(1, 1)))
        assertEquals(0, s.undo())
        assertEquals(3, s.remainingCount)
        // after undoing arrow 0, arrow 1 is blocked again
        assertTrue(s.tap(1) is TapOutcome.Blocked)
        assertEquals(2, s.undosUsed)
    }

    @Test
    fun hintAlwaysPointsAtAnEscapableArrowUntilTheEnd() {
        for (level in listOf(1, 5, 8, 30, 120, 450)) {
            val puzzle = LevelCatalog.generate(level)
            val s = PuzzleSession(puzzle)
            while (s.status == SessionStatus.PLAYING) {
                val hint = s.suggestHint()
                assertNotNull("level $level had no hint with ${s.remainingCount} arrows left", hint)
                s.consumeHint()
                assertTrue(s.tap(hint!!) is TapOutcome.Escaped)
            }
            assertEquals(SessionStatus.WON, s.status)
            assertEquals(puzzle.arrowCount, s.hintsUsed)
        }
    }

    @Test
    fun hintPrefersArrowThatUnblocksOthers() {
        val s = PuzzleSession(TestBoards.simple)
        assertEquals(0, s.suggestHint())
        assertEquals(0, s.hintsUsed) // suggesting alone consumes nothing
    }

    @Test
    fun expertModeLimitsHints() {
        val s = PuzzleSession(HandcraftedLevels.level(5), SessionRules.EXPERT)
        assertNotNull(s.suggestHint())
        s.consumeHint()
        assertNull(s.suggestHint())
        assertEquals(0, s.hintsRemainingThisPuzzle)
    }

    @Test
    fun snapshotRestoresExactState() {
        val puzzle = LevelCatalog.generate(60)
        val order = PuzzleSolver.solve(puzzle).order
        val s = PuzzleSession(puzzle)
        order.take(5).forEach { s.tap(it) }
        val blockedCandidate = puzzle.arrows.indices.firstOrNull { !s.isRemoved(it) && it !in s.freeArrows() }
        if (blockedCandidate != null) s.tap(blockedCandidate)
        s.consumeHint()
        val encoded = s.snapshot().encode()
        val restored = PuzzleSession.restore(puzzle, SessionRules.CLASSIC, SessionSnapshot.decode(encoded)!!)
        assertEquals(s.removed, restored.removed)
        assertEquals(s.lives, restored.lives)
        assertEquals(s.mistakes, restored.mistakes)
        assertEquals(s.hintsUsed, restored.hintsUsed)
        assertEquals(s.taps, restored.taps)
        assertEquals(s.freeArrows(), restored.freeArrows())
        for (i in 0 until puzzle.board.cellCount) {
            val c = puzzle.board.cellAt(i)
            assertEquals(s.arrowIdAt(c), restored.arrowIdAt(c))
        }
    }

    @Test
    fun corruptSnapshotDecodesToNull() {
        assertNull(SessionSnapshot.decode("garbage"))
    }

    @Test
    fun accuracyReflectsMistakes() {
        val s = PuzzleSession(TestBoards.simple)
        s.tap(1) // miss
        s.tap(0); s.tap(1); s.tap(2)
        assertEquals(75, s.accuracy)
    }
}
