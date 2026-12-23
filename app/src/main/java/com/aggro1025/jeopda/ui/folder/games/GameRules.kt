package com.aggro1025.jeopda.ui.folder.games

import kotlin.math.abs
import kotlin.random.Random

enum class GameKind(val title: String, val symbol: String, val description: String) {
    GOMOKU("오목", "●", "컴퓨터·혼자 두기"),
    CHESS("체스", "♞", "컴퓨터·혼자 두기"),
    SNAKE("스네이크", "▰", "먹이를 모아요"),
    SUDOKU("스도쿠", "▦", "빈 숫자 채우기"),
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
    /** 판 위 화점 (중앙과 네 귀) */
    val starPoints = listOf(Cell(3, 3), Cell(11, 3), Cell(7, 7), Cell(3, 11), Cell(11, 11))

    fun winner(board: IntArray, point: Cell, color: Int): Boolean = winningLine(board, point, color) != null

    /** [point]에 놓인 [color] 돌로 다섯 개 이상 이어졌으면 그 줄의 칸들 (양 끝 포함) */
    fun winningLine(board: IntArray, point: Cell, color: Int): List<Cell>? {
        for (d in directions) {
            val forward = count(board, point, d, color)
            val back = count(board, point, Cell(-d.x, -d.y), color)
            if (1 + forward + back >= 5) {
                return (-back..forward).map { Cell(point.x + d.x * it, point.y + d.y * it) }
            }
        }
        return null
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

    /** An open three can become four consecutive stones with both ends open in one move. */
    private fun openThree(board: IntArray, point: Cell, direction: Cell, color: Int): Boolean {
        fun value(offset: Int): Int {
            if (offset == 0) return color
            val cell = Cell(point.x + direction.x * offset, point.y + direction.y * offset)
            return if (cell.inside(SIZE)) board[cell.index(SIZE)] else -1
        }
        return (-3..0).any { start ->
            value(start - 1) == 0 && value(start + 4) == 0 &&
                (start..start + 3).count { value(it) == color } == 3 &&
                (start..start + 3).count { value(it) == 0 } == 1
        }
    }

    /**
     * 한 방향의 모양 점수. 끊어진 모양(●●_● 같은)도 보도록 [point] 주변 9칸을 본다.
     * 반환값: 점수와 위협 단계 (2 = 막지 않으면 다음 수에 이김, 1 = 열린 셋처럼 두 수 뒤 위협)
     */
    private fun lineShape(board: IntArray, point: Cell, d: Cell, color: Int): Pair<Int, Int> {
        val cells = (-4..4).map { k ->
            val c = Cell(point.x + d.x * k, point.y + d.y * k)
            when {
                k == 0 -> color
                !c.inside(SIZE) -> -1
                else -> board[c.index(SIZE)].let { v -> if (v == 0) 0 else if (v == color) color else -1 }
            }
        }
        val a = count(board, point, d, color)
        val b = count(board, point, Cell(-d.x, -d.y), color)
        val length = 1 + a + b
        if (length >= 5) return 100_000 to 3
        val openEnds = listOf(4 + a + 1, 4 - b - 1).count { it in cells.indices && cells[it] == 0 }
        // 다섯 칸 창 안에 내 돌 n개 + 빈칸 (막힌 칸 없음) → 끊어진 넷/셋도 찾는다
        var bestFour = false
        for (start in 0..4) {
            val window = cells.subList(start, start + 5)
            if (window.any { it == -1 }) continue
            val mine = window.count { it == color }
            if (mine == 4) bestFour = true
        }
        val three = openThree(board, point, d, color)
        return when {
            length == 4 && openEnds == 2 -> 15_000 to 2
            length == 4 && openEnds == 1 -> 4_000 to 2
            bestFour -> 3_500 to 2
            three -> (if (length == 3) 1_200 else 900) to 1
            length == 3 && openEnds == 1 -> 180 to 0
            length == 2 && openEnds == 2 -> 90 to 0
            length == 2 -> 20 to 0
            else -> openEnds to 0
        }
    }

    /** 이 칸에 [color] 돌을 놓았을 때의 공격 점수. 위협이 두 방향 이상(4-3, 3-3)이면 크게 올린다. */
    private fun score(board: IntArray, p: Cell, color: Int, smart: Boolean): Int {
        var total = 0
        var fours = 0
        var threes = 0
        for (d in directions) {
            val (points, threat) = lineShape(board, p, d, color)
            total += points
            if (threat == 2) fours++ else if (threat == 1) threes++
        }
        if (smart) {
            if (fours >= 2 || fours >= 1 && threes >= 1) total += 20_000
            else if (threes >= 2) total += 6_000
        }
        return total
    }

    /**
     * 렌주식 3-3 금지: 흑이 [p]에 두면 열린 셋이 두 방향 이상 동시에 생기는 자리.
     * 다섯을 완성하는 수는 금지가 아니다.
     */
    fun forbidden(board: IntArray, p: Cell): Boolean {
        if (board[p.index(SIZE)] != 0 || winner(board, p, 1)) return false
        return directions.count { d -> openThree(board, p, d, 1) } >= 2
    }

    /** [me]: 컴퓨터 돌 색 (1 흑, 2 백). [renju]가 켜져 있으면 흑은 3-3 자리에 두지 않는다 */
    fun computerMove(board: IntArray, difficulty: GameDifficulty, random: Random = Random.Default, me: Int = 2,
                     renju: Boolean = false): Cell? {
        val you = 3 - me
        val empty = board.indices.filter { board[it] == 0 }.map { Cell(it % SIZE, it / SIZE) }
        if (empty.isEmpty()) return null
        if (empty.size == board.size) return Cell(SIZE / 2, SIZE / 2)
        val legal = empty.filterNot { renju && me == 1 && forbidden(board, it) }
        if (legal.isEmpty()) return null
        val candidates = legal.filter { p ->
            (-2..2).any { y -> (-2..2).any { x ->
                val near = p + Cell(x, y)
                near.inside(SIZE) && board[near.index(SIZE)] != 0
            } }
        }.ifEmpty { legal }
        candidates.firstOrNull { winner(board, it, me) }?.let { return it }
        candidates.firstOrNull { winner(board, it, you) }?.let { return it }
        val smart = difficulty != GameDifficulty.EASY
        return candidates.maxBy { p ->
            val attack = score(board, p, me, smart)
            val defense = score(board, p, you, smart)
            val center = 14 - abs(p.x - 7) - abs(p.y - 7)
            when (difficulty) {
                GameDifficulty.EASY -> attack + defense / 3 + random.nextInt(160) + center
                GameDifficulty.NORMAL -> attack + defense * 3 / 4 + random.nextInt(20) + center
                GameDifficulty.HARD -> attack * 11 / 10 + defense + center
            }
        }
    }
}

internal data class SudokuPuzzle(val clues: IntArray, val solution: IntArray)

internal object SudokuRules {
    const val MAX_MISTAKES = 3
    const val HINTS = 3

    /** 같은 줄·칸·3×3 상자에 이미 있는 숫자를 뺀 후보 */
    fun candidates(board: IntArray, index: Int): Set<Int> {
        val row = index / 9
        val column = index % 9
        val used = board.indices.filter { i -> i != index &&
            (i / 9 == row || i % 9 == column || (i / 27 == row / 3 && i % 9 / 3 == column / 3)) }
            .map { board[it] }.toSet()
        return (1..9).filterNot { it in used }.toSet()
    }

    /** 같은 줄·칸·상자에 있는 칸들 (자기 자신 제외) */
    fun peers(index: Int): List<Int> {
        val row = index / 9
        val column = index % 9
        return (0 until 81).filter { i -> i != index &&
            (i / 9 == row || i % 9 == column || (i / 27 == row / 3 && i % 9 / 3 == column / 3)) }
    }

    /** 힌트로 채울 칸: 비었거나 틀린 칸 중 후보가 가장 적은 칸. 없으면 null */
    fun hintCell(board: IntArray, puzzle: SudokuPuzzle, prefer: Int = -1): Int? {
        val open = board.indices.filter { board[it] != puzzle.solution[it] }
        if (open.isEmpty()) return null
        if (prefer in open) return prefer
        return open.minBy { candidates(board, it).size }
    }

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
