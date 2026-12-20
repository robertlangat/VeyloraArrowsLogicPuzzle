package com.mobitech.arrovexa.game

import com.mobitech.arrovexa.game.collision.CollisionDetector
import com.mobitech.arrovexa.game.collision.PathCheck
import com.mobitech.arrovexa.game.engine.Arrow
import com.mobitech.arrovexa.game.engine.ArrowPath
import com.mobitech.arrovexa.game.engine.Board
import com.mobitech.arrovexa.game.engine.Cell
import com.mobitech.arrovexa.game.engine.Direction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CollisionAndMovementTest {

    private val simple = TestBoards.simple

    @Test
    fun arrowDirectionFollowsLastSegment() {
        assertEquals(Direction.RIGHT, simple.arrows[0].direction)
        assertEquals(Direction.UP, simple.arrows[1].direction)
        assertEquals(Direction.RIGHT, simple.arrows[2].direction)
    }

    @Test
    fun forwardRayRunsToBoardEdge() {
        val det = CollisionDetector(simple.board)
        assertEquals(listOf(Cell(3, 0)), det.forwardRay(simple.arrows[0]))
        assertEquals(listOf(Cell(1, 0)), det.forwardRay(simple.arrows[1]))
        assertEquals(emptyList<Cell>(), det.forwardRay(simple.arrows[2]))
    }

    @Test
    fun clearPathAndBlockedPathAreDetected() {
        val det = CollisionDetector(simple.board)
        val occ = CollisionDetector.buildOccupancy(simple.board, simple.arrows)
        assertTrue(det.check(simple.arrows[0], occ) is PathCheck.Clear)
        val blocked = det.check(simple.arrows[1], occ)
        assertTrue(blocked is PathCheck.Blocked)
        blocked as PathCheck.Blocked
        assertEquals(0, blocked.blockerId)
        assertEquals(Cell(1, 0), blocked.blockedAt)
        assertEquals(0, blocked.freeSteps)
    }

    @Test
    fun selfIntersectionIsDetected() {
        val p = TestBoards.selfBlocking
        val det = CollisionDetector(p.board)
        val occ = CollisionDetector.buildOccupancy(p.board, p.arrows)
        assertTrue(det.check(p.arrows[0], occ) is PathCheck.SelfBlocked)
    }

    @Test(expected = IllegalArgumentException::class)
    fun overlappingArrowsAreRejected() {
        val board = Board(3, 3)
        CollisionDetector.buildOccupancy(
            board,
            listOf(Arrow(0, listOf(Cell(0, 0), Cell(1, 0))), Arrow(1, listOf(Cell(1, 1), Cell(1, 0)))),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun nonContiguousArrowIsRejected() {
        Arrow(0, listOf(Cell(0, 0), Cell(2, 0)))
    }

    @Test
    fun arrowEncodingRoundTrips() {
        val a = Arrow(4, listOf(Cell(2, 2), Cell(3, 2), Cell(3, 3), Cell(4, 3)))
        assertEquals("2,2:RDR", a.encode())
        assertEquals(a.cells, Arrow.decode(4, a.encode()).cells)
        assertEquals(2, a.turns)
    }

    @Test
    fun exitTrackLetsBodyFollowHead() {
        val board = Board(5, 5)
        val a = Arrow(0, listOf(Cell(0, 4), Cell(0, 3), Cell(1, 3))) // L-shape, faces right
        val track = ArrowPath.exitTrack(a, board)
        assertEquals(a.cells, track.subList(0, 3))
        assertEquals(Cell(2, 3), track[3])
        assertEquals(3, ArrowPath.distanceToEdge(a, board))
        assertEquals(6, ArrowPath.exitDistance(a, board))
        // once fully moved, the tail lies beyond the right edge
        val tailIndex = ArrowPath.exitDistance(a, board)
        assertFalse(board.inBounds(track[tailIndex]))
        val mid = ArrowPath.pointAt(track, 1.5f)
        assertEquals(1.0f, mid.first, 1e-4f)
        assertEquals(3.5f, mid.second, 1e-4f)
    }
}
