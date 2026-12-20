package com.mobitech.arrovexa.game

import com.mobitech.arrovexa.game.engine.Arrow
import com.mobitech.arrovexa.game.engine.Board
import com.mobitech.arrovexa.game.engine.Cell
import com.mobitech.arrovexa.game.engine.Difficulty
import com.mobitech.arrovexa.game.engine.Puzzle
import com.mobitech.arrovexa.game.levels.AsciiLevel

/** Small hand-drawn boards shared by the tests. */
object TestBoards {
    /**
     * ```
     * aaA.   arrow 0: free, faces right
     * .B..   arrow 1: faces up, blocked by arrow 0
     * .bcC   arrow 2: free, faces right
     * ```
     */
    val simple: Puzzle = AsciiLevel.parse(
        "test:simple", Difficulty.BEGINNER,
        listOf(
            "aaA.",
            ".B..",
            ".bcC",
        ),
    )

    /** Four arrows chasing each other's tails around a 4x4 board: a circular dependency. */
    val pinwheel: Puzzle = Puzzle(
        "test:pinwheel",
        Board(4, 4),
        listOf(
            Arrow(0, listOf(Cell(0, 0), Cell(1, 0))), // right, runs into arrow 1
            Arrow(1, listOf(Cell(3, 0), Cell(3, 1))), // down, runs into arrow 2
            Arrow(2, listOf(Cell(3, 3), Cell(2, 3))), // left, runs into arrow 3
            Arrow(3, listOf(Cell(0, 3), Cell(0, 2))), // up, runs into arrow 0
        ),
        Difficulty.BEGINNER,
    )

    /** A U-shaped arrow whose head points back across its own body. */
    val selfBlocking: Puzzle = Puzzle(
        "test:self",
        Board(4, 4),
        listOf(
            Arrow(0, listOf(Cell(1, 0), Cell(2, 0), Cell(3, 0), Cell(3, 1), Cell(3, 2), Cell(2, 2), Cell(1, 2), Cell(1, 1))),
        ),
        Difficulty.BEGINNER,
    )
}
