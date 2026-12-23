package com.aggro1025.jeopda.ui.folder.games

import kotlin.math.abs
import kotlin.random.Random

enum class GameKind(val title: String, val symbol: String, val description: String) {
    GOMOKU("오목", "●", "다섯 돌 잇기"),
    CHESS("체스", "♞", "컴퓨터와 대결"),
    SNAKE("스네이크", "▰", "먹이를 모아요"),
    SUDOKU("스도쿠", "▦", "빈 숫자 채우기"),
    BASKETBALL("농구", "◉", "골대에 슛하기"),
    BLOCKS("블록 쌓기", "▥", "가로줄 채우기"),
}

enum class GameDifficulty(val label: String) { EASY("쉬움"), NORMAL("보통"), HARD("어려움") }

data class Cell(val x: Int, val y: Int) {
    operator fun plus(other: Cell) = Cell(x + other.x, y + other.y)
    fun inside(width: Int, height: Int = width) = x in 0 until width && y in 0 until height
    fun index(width: Int) = y * width + x
}

internal object GomokuRules {
    const val SIZE = 15
    private val directions = listOf(Cell(1, 0), Cell(0, 1), Cell(1, 1), Cell(1, -1))

    fun winner(board: IntArray, point: Cell, color: Int): Boolean = directions.any { d ->
        1 + count(board, point, d, color) + count(board, point, Cell(-d.x, -d.y), color) >= 5
    }

    private fun count(board: IntArray, point: Cell, direction: Cell, color: Int): Int {
        var p = point + direction
        var n = 0
        while (p.inside(SIZE) && board[p.index(SIZE)] == color) {
            n++
            p += direction
        }
        return n
    }

    private fun score(board: IntArray, p: Cell, color: Int): Int = directions.sumOf { d ->
        val reverse = Cell(-d.x, -d.y)
        val a = count(board, p, d, color)
        val b = count(board, p, reverse, color)
        val ends = listOf(Cell(p.x + d.x * (a + 1), p.y + d.y * (a + 1)),
            Cell(p.x - d.x * (b + 1), p.y - d.y * (b + 1)))
        val open = ends.count { it.inside(SIZE) && board[it.index(SIZE)] == 0 }
        val length = 1 + a + b
        when {
            length >= 5 -> 100_000
            open == 0 -> 0
            length == 4 && open == 2 -> 12_000
            length == 4 -> 3_000
            length == 3 && open == 2 -> 1_000
            length == 3 -> 200
            length == 2 -> 30 * open
            else -> open
        }
    }

    fun computerMove(board: IntArray, difficulty: GameDifficulty, random: Random = Random.Default): Cell? {
        val empty = board.indices.filter { board[it] == 0 }.map { Cell(it % SIZE, it / SIZE) }
        if (empty.isEmpty()) return null
        if (empty.size == board.size) return Cell(SIZE / 2, SIZE / 2)
        val candidates = empty.filter { p ->
            (-2..2).any { y -> (-2..2).any { x ->
                val near = p + Cell(x, y)
                near.inside(SIZE) && board[near.index(SIZE)] != 0
            } }
        }.ifEmpty { empty }
        candidates.firstOrNull { winner(board, it, 2) }?.let { return it }
        candidates.firstOrNull { winner(board, it, 1) }?.let { return it }
        return candidates.maxBy { p ->
            val attack = score(board, p, 2)
            val defense = score(board, p, 1)
            val center = 14 - abs(p.x - 7) - abs(p.y - 7)
            when (difficulty) {
                GameDifficulty.EASY -> attack + defense / 3 + random.nextInt(120) + center
                GameDifficulty.NORMAL -> attack + defense * 2 / 3 + center
                GameDifficulty.HARD -> attack + defense + center
            }
        }
    }
}

internal data class SudokuPuzzle(val clues: IntArray, val solution: IntArray)

internal object SudokuRules {
    fun create(difficulty: GameDifficulty, random: Random = Random.Default): SudokuPuzzle {
        fun order(): List<Int> = (0..2).shuffled(random).flatMap { group -> (0..2).shuffled(random).map { group * 3 + it } }
        val digits = (1..9).shuffled(random)
        val rows = order()
        val columns = order()
        val solution = IntArray(81) { i -> digits[(rows[i / 9] * 3 + rows[i / 9] / 3 + columns[i % 9]) % 9] }
        val clues = solution.copyOf()
        val target = when (difficulty) { GameDifficulty.EASY -> 32; GameDifficulty.NORMAL -> 42; GameDifficulty.HARD -> 52 }
        var removed = 0
        for (i in clues.indices.shuffled(random)) {
            if (removed >= target) break
            val old = clues[i]
            clues[i] = 0
            if (solutionCount(clues.copyOf()) == 1) removed++ else clues[i] = old
        }
        return SudokuPuzzle(clues, solution)
    }

    fun conflicts(board: IntArray, index: Int): Boolean {
        val value = board[index]
        if (value == 0) return false
        val row = index / 9
        val column = index % 9
        return board.indices.any { i -> i != index && board[i] == value &&
            (i / 9 == row || i % 9 == column || (i / 27 == row / 3 && i % 9 / 3 == column / 3)) }
    }

    private fun solutionCount(board: IntArray): Int {
        var best = -1
        var options = emptyList<Int>()
        for (i in board.indices) if (board[i] == 0) {
            val digits = (1..9).filter { d ->
                board[i] = d
                val valid = !conflicts(board, i)
                board[i] = 0
                valid
            }
            if (digits.isEmpty()) return 0
            if (best < 0 || digits.size < options.size) {
                best = i
                options = digits
                if (digits.size == 1) break
            }
        }
        if (best < 0) return 1
        var count = 0
        for (d in options) {
            board[best] = d
            count += solutionCount(board)
            board[best] = 0
            if (count >= 2) return 2
        }
        return count
    }
}
