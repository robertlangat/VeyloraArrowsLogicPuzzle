package com.mobitech.arrovexa.game.levels

import com.mobitech.arrovexa.game.engine.Arrow
import com.mobitech.arrovexa.game.engine.Board
import com.mobitech.arrovexa.game.engine.Cell
import com.mobitech.arrovexa.game.engine.Difficulty
import com.mobitech.arrovexa.game.engine.Puzzle

/**
 * Parses hand-drawn levels. Each arrow uses one letter: lowercase cells form the body and the
 * single uppercase cell is the arrowhead. The head faces away from the body cell it touches.
 * `.` is an empty playable cell and a space is outside the board's silhouette.
 */
object AsciiLevel {
    fun parse(key: String, difficulty: Difficulty, rows: List<String>): Puzzle {
        val h = rows.size
        val w = rows.maxOf { it.length }
        val grid = rows.map { it.padEnd(w, ' ') }
        val mask = BooleanArray(w * h) { i -> grid[i / w][i % w] != ' ' }
        val board = Board(w, h, if (mask.all { it }) null else mask)
        val heads = LinkedHashMap<Char, Cell>()
        for (y in 0 until h) for (x in 0 until w) {
            val ch = grid[y][x]
            if (ch.isUpperCase()) {
                require(ch !in heads) { "$key: letter $ch has two heads" }
                heads[ch] = Cell(x, y)
            }
        }
        val arrows = ArrayList<List<Cell>>()
        for ((letter, head) in heads) {
            val body = letter.lowercaseChar()
            val chain = arrayListOf(head)
            val visited = hashSetOf(head)
            var cur = head
            while (true) {
                val next = listOf(Cell(cur.x + 1, cur.y), Cell(cur.x - 1, cur.y), Cell(cur.x, cur.y + 1), Cell(cur.x, cur.y - 1))
                    .filter { it.x in 0 until w && it.y in 0 until h && grid[it.y][it.x] == body && it !in visited }
                require(next.size <= 1) { "$key: arrow $letter branches at $cur" }
                if (next.isEmpty()) break
                cur = next[0]
                visited += cur
                chain += cur
            }
            val total = grid.sumOf { row -> row.count { it == body } }
            require(total == chain.size - 1) { "$key: arrow $letter has disconnected body cells" }
            arrows += chain.asReversed().toList()
        }
        val sorted = arrows.sortedWith(compareBy({ it.last().y }, { it.last().x }))
        return Puzzle(key, board, sorted.mapIndexed { i, c -> Arrow(i, c) }, difficulty)
    }
}
