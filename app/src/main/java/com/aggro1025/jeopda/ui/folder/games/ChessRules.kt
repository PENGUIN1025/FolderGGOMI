package com.aggro1025.jeopda.ui.folder.games

import kotlin.math.abs
import kotlin.random.Random

/** Positive pieces are white, negative pieces are black. Rows run from Black's side to White's. */
internal object ChessRules {
    const val PAWN = 1
    const val KNIGHT = 2
    const val BISHOP = 3
    const val ROOK = 4
    const val QUEEN = 5
    const val KING = 6
    private val straight = listOf(Cell(0, -1), Cell(0, 1), Cell(-1, 0), Cell(1, 0))
    private val diagonal = listOf(Cell(-1, -1), Cell(1, -1), Cell(-1, 1), Cell(1, 1))
    private val knight = listOf(Cell(-2, -1), Cell(-2, 1), Cell(2, -1), Cell(2, 1), Cell(-1, -2), Cell(1, -2), Cell(-1, 2), Cell(1, 2))
    private val values = intArrayOf(0, 100, 320, 330, 500, 900, 20_000)

    data class Move(val from: Int, val to: Int, val promotion: Int = 0)
    data class Position(val board: IntArray, val turn: Int = 1, val castle: Int = 15, val enPassant: Int = -1,
                        val halfMoves: Int = 0,
                        val whiteLost: List<Int> = missingFromStart(board, 1),
                        val blackLost: List<Int> = missingFromStart(board, -1)) {
        fun key(): String = board.joinToString(",") + ":$turn:$castle:$enPassant"
    }

    fun initial(): Position {
        val back = intArrayOf(ROOK, KNIGHT, BISHOP, QUEEN, KING, BISHOP, KNIGHT, ROOK)
        return Position(IntArray(64) { i -> when (i / 8) {
            0 -> -back[i % 8]; 1 -> -PAWN; 6 -> PAWN; 7 -> back[i % 8]; else -> 0
        } })
    }
    private fun at(i: Int) = Cell(i % 8, i / 8)
    private fun castleBit(side: Int, kingSide: Boolean): Int = if (side == 1) {
        if (kingSide) 1 else 2
    } else if (kingSide) 4 else 8

    fun checked(position: Position, side: Int = position.turn): Boolean {
        val king = position.board.indexOf(side * KING)
        return king >= 0 && attacked(position.board, king, -side)
    }

    private fun attacked(board: IntArray, target: Int, side: Int): Boolean {
        val p = at(target)
        val pawnRow = p.y + side
        if (pawnRow in 0..7 && listOf(p.x - 1, p.x + 1).any { x -> x in 0..7 && board[pawnRow * 8 + x] == side * PAWN }) return true
        if (knight.any { d -> (p + d).let { it.inside(8) && board[it.index(8)] == side * KNIGHT } }) return true
        return (straight + diagonal).any { d ->
            var q = p + d
            var distance = 1
            while (q.inside(8) && board[q.index(8)] == 0) { q += d; distance++ }
            if (!q.inside(8)) false else {
                val piece = board[q.index(8)] * side
                piece == QUEEN || piece == KING && distance == 1 ||
                    piece == ROOK && (d.x == 0 || d.y == 0) || piece == BISHOP && d.x != 0 && d.y != 0
            }
        }
    }

    fun legalMoves(position: Position): List<Move> = pseudoMoves(position).filter { move -> !checked(apply(position, move), position.turn) }

    private fun pseudoMoves(position: Position): List<Move> = buildList {
        val board = position.board
        val side = position.turn
        for (from in board.indices) {
            val piece = board[from] * side
            if (piece <= 0) continue
            val p = at(from)
            fun addTo(point: Cell, promotion: Boolean = false) {
                if (!point.inside(8)) return
                val to = point.index(8)
                if (board[to] * side > 0 || abs(board[to]) == KING) return
                if (promotion) for (choice in listOf(QUEEN, ROOK, BISHOP, KNIGHT)) add(Move(from, to, choice))
                else add(Move(from, to))
            }
            when (piece) {
                PAWN -> {
                    val forward = Cell(p.x, p.y - side)
                    if (forward.inside(8) && board[forward.index(8)] == 0) {
                        addTo(forward, forward.y == 0 || forward.y == 7)
                        val double = Cell(p.x, p.y - 2 * side)
                        if (p.y == (if (side == 1) 6 else 1) && board[double.index(8)] == 0) addTo(double)
                    }
                    for (dx in listOf(-1, 1)) {
                        val q = Cell(p.x + dx, p.y - side)
                        if (q.inside(8) && (board[q.index(8)] * side < 0 || q.index(8) == position.enPassant)) {
                            addTo(q, q.y == 0 || q.y == 7)
                        }
                    }
                }
                KNIGHT -> knight.forEach { addTo(p + it) }
                KING -> {
                    (straight + diagonal).forEach { addTo(p + it) }
                    val homeRow = if (side == 1) 7 else 0
                    if (p == Cell(4, homeRow) && !attacked(board, from, -side)) {
                        for (kingSide in listOf(true, false)) {
                            val rook = homeRow * 8 + if (kingSide) 7 else 0
                            val empty = if (kingSide) listOf(5, 6) else listOf(1, 2, 3)
                            val pass = if (kingSide) listOf(5, 6) else listOf(3, 2)
                            if (position.castle and castleBit(side, kingSide) != 0 && board[rook] == side * ROOK &&
                                empty.all { board[homeRow * 8 + it] == 0 } && pass.all { !attacked(board, homeRow * 8 + it, -side) }) {
                                add(Move(from, homeRow * 8 + if (kingSide) 6 else 2))
                            }
                        }
                    }
                }
                else -> {
                    val directions = when (piece) { ROOK -> straight; BISHOP -> diagonal; else -> straight + diagonal }
                    for (d in directions) {
                        var q = p + d
                        while (q.inside(8)) {
                            val destination = board[q.index(8)]
                            addTo(q)
                            if (destination != 0) break
                            q += d
                        }
                    }
                }
            }
        }
    }

    fun apply(position: Position, move: Move): Position {
        val board = position.board.copyOf()
        val piece = board[move.from]
        val side = position.turn
        val enPassantCapture = abs(piece) == PAWN && move.to == position.enPassant && board[move.to] == 0
        val captureSquare = if (enPassantCapture) move.to + side * 8 else move.to
        val captured = board[captureSquare]
        board[move.from] = 0
        board[move.to] = if (move.promotion != 0) side * move.promotion else piece
        if (enPassantCapture) board[captureSquare] = 0
        if (abs(piece) == KING && abs(move.to - move.from) == 2) {
            val kingSide = move.to > move.from
            val rook = move.from / 8 * 8 + if (kingSide) 7 else 0
            board[move.from + if (kingSide) 1 else -1] = board[rook]
            board[rook] = 0
        }
        var rights = position.castle
        if (abs(piece) == KING) rights = rights and (castleBit(side, true) or castleBit(side, false)).inv()
        mapOf(63 to 1, 56 to 2, 7 to 4, 0 to 8).forEach { (square, bit) ->
            if (move.from == square || move.to == square) rights = rights and bit.inv()
        }
        val ep = if (abs(piece) == PAWN && abs(move.from - move.to) == 16) (move.from + move.to) / 2 else -1
        val whiteLost = if (captured > 0) position.whiteLost + captured else position.whiteLost
        val blackLost = if (captured < 0) position.blackLost + abs(captured) else position.blackLost
        return Position(board, -side, rights, ep, if (abs(piece) == PAWN || captured != 0) 0 else position.halfMoves + 1,
            whiteLost, blackLost)
    }

    fun insufficient(position: Position): Boolean {
        val pieces = position.board.indices.filter { position.board[it] != 0 && abs(position.board[it]) != KING }
        if (pieces.isEmpty()) return true
        if (pieces.size == 1) return abs(position.board[pieces.first()]) in listOf(KNIGHT, BISHOP)
        return pieces.all { abs(position.board[it]) == BISHOP } && pieces.map { (it / 8 + it % 8) % 2 }.distinct().size == 1
    }

    // Preserve the conventional starting-material estimate for independently constructed positions.
    private fun missingFromStart(board: IntArray, side: Int): List<Int> {
        val start = mapOf(PAWN to 8, KNIGHT to 2, BISHOP to 2, ROOK to 2, QUEEN to 1)
        return listOf(QUEEN, ROOK, BISHOP, KNIGHT, PAWN).flatMap { type ->
            val have = board.count { it == side * type }
            List((start.getValue(type) - have).coerceAtLeast(0)) { type }
        }
    }

    /** The pieces actually captured during play, independently of pawn promotion. */
    fun capturedPieces(position: Position): Pair<List<Int>, List<Int>> =
        position.whiteLost.sortedDescending() to position.blackLost.sortedDescending()

    /** Material on the current board, in standard pawn-point units. */
    fun materialLead(position: Position): Int {
        val points = intArrayOf(0, 1, 3, 3, 5, 9, 0)
        return position.board.sumOf { piece -> points[abs(piece)] * if (piece < 0) -1 else 1 }
    }

    private fun letter(piece: Int) = when (piece) { KNIGHT -> "N"; BISHOP -> "B"; ROOK -> "R"; QUEEN -> "Q"; KING -> "K"; else -> "" }
    private fun square(i: Int) = "${'a' + i % 8}${8 - i / 8}"

    /** 기보 표기 (예: e4, Nxf3+, O-O, e8=Q#). [move]를 두기 전 [position] 기준 */
    fun notation(position: Position, move: Move): String {
        val piece = abs(position.board[move.from])
        val capture = position.board[move.to] != 0 || (piece == PAWN && move.to == position.enPassant)
        val text = when {
            piece == KING && abs(move.to - move.from) == 2 -> if (move.to > move.from) "O-O" else "O-O-O"
            piece == PAWN -> (if (capture) "${'a' + move.from % 8}x" else "") + square(move.to) +
                if (move.promotion != 0) "=" + letter(move.promotion) else ""
            else -> {
                val others = legalMoves(position).filter { it.to == move.to && it.from != move.from && abs(position.board[it.from]) == piece }
                val which = when {
                    others.isEmpty() -> ""
                    others.none { it.from % 8 == move.from % 8 } -> "${'a' + move.from % 8}"
                    others.none { it.from / 8 == move.from / 8 } -> "${8 - move.from / 8}"
                    else -> square(move.from)
                }
                letter(piece) + which + (if (capture) "x" else "") + square(move.to)
            }
        }
        val next = apply(position, move)
        return text + if (!checked(next)) "" else if (legalMoves(next).isEmpty()) "#" else "+"
    }

    /** 체크된 쪽 왕의 칸. 체크가 아니면 -1 */
    fun checkedKing(position: Position): Int =
        if (checked(position)) position.board.indexOf(position.turn * KING) else -1

    private fun piecePlace(piece: Int, i: Int, queens: Boolean): Int {
        val side = if (piece > 0) 1 else -1
        val x = i % 8
        val y = i / 8
        val forward = if (side == 1) 6 - y else y - 1 // 앞으로 나간 칸 수 (폰 기준)
        val centrality = 7 - abs(x * 2 - 7) - abs(y * 2 - 7)
        return when (abs(piece)) {
            PAWN -> forward * 7 + (if (x in 3..4) forward * 3 else 0)
            KNIGHT -> centrality * 4 - (if (x == 0 || x == 7) 15 else 0)
            BISHOP -> centrality * 3
            ROOK -> if (forward == 5) 20 else 0
            QUEEN -> centrality
            KING -> if (queens) {
                val home = if (side == 1) 7 else 0
                (if (y == home) 15 else -20) + (if (x <= 2 || x >= 6) 15 else 0)
            } else centrality * 3
            else -> 0
        }
    }

    private fun evaluate(position: Position, side: Int): Int {
        val queens = position.board.any { abs(it) == QUEEN }
        var total = 0
        for (i in position.board.indices) {
            val p = position.board[i]
            if (p == 0) continue
            val value = values[abs(p)] + piecePlace(p, i, queens)
            total += if (p * side > 0) value else -value
        }
        return total
    }

    /** 잡기 수만 끝까지 따라가서 수 교환 도중에 판단을 멈추지 않게 한다 */
    private fun quiescence(p: Position, side: Int, alpha: Int, beta: Int, depth: Int): Int {
        val stand = evaluate(p, side)
        val maximizing = p.turn == side
        if (depth == 0) return stand
        var low = alpha
        var high = beta
        if (maximizing) { if (stand >= high) return stand; low = maxOf(low, stand) }
        else { if (stand <= low) return stand; high = minOf(high, stand) }
        val captures = legalMoves(p).filter { p.board[it.to] != 0 || it.promotion != 0 }
            .sortedByDescending { abs(p.board[it.to]) * 10 - abs(p.board[it.from]) }
        var value = stand
        for (m in captures) {
            val score = quiescence(apply(p, m), side, low, high, depth - 1)
            if (maximizing) { value = maxOf(value, score); low = maxOf(low, value) }
            else { value = minOf(value, score); high = minOf(high, value) }
            if (low >= high) break
        }
        return value
    }

    fun computerMove(position: Position, difficulty: GameDifficulty, random: Random = Random.Default): Move? {
        val moves = legalMoves(position)
        if (moves.isEmpty()) return null
        val side = position.turn
        val depth = when (difficulty) { GameDifficulty.EASY -> 1; GameDifficulty.NORMAL -> 2; GameDifficulty.HARD -> 3 }
        val quiet = when (difficulty) { GameDifficulty.EASY -> 0; GameDifficulty.NORMAL -> 2; GameDifficulty.HARD -> 4 }
        fun search(p: Position, remaining: Int, alpha: Int, beta: Int): Int {
            if (remaining == 0) return quiescence(p, side, alpha, beta, quiet)
            val legal = legalMoves(p)
            if (legal.isEmpty()) return if (checked(p)) (if (p.turn == side) -100_000 - remaining else 100_000 + remaining) else 0
            if (p.halfMoves >= 100 || insufficient(p)) return 0
            var low = alpha
            var high = beta
            var value = if (p.turn == side) -100_001 else 100_001
            for (m in legal.sortedByDescending { abs(p.board[it.to]) * 10 - abs(p.board[it.from]) }) {
                val score = search(apply(p, m), remaining - 1, low, high)
                if (p.turn == side) { value = maxOf(value, score); low = maxOf(low, value) }
                else { value = minOf(value, score); high = minOf(high, value) }
                if (low >= high) break
            }
            return value
        }
        if (difficulty == GameDifficulty.EASY) {
            return moves.maxBy { move -> search(apply(position, move), depth - 1, -100_001, 100_001) + random.nextInt(120) }
        }
        // 가장 좋은 점수보다 확실히 나쁜 수는 일찍 끊고, 같은 점수끼리는 무작위로 고른다
        var bestScore = Int.MIN_VALUE
        val best = mutableListOf<Move>()
        for (move in moves.sortedByDescending { abs(position.board[it.to]) * 10 - abs(position.board[it.from]) }) {
            val floor = if (bestScore == Int.MIN_VALUE) -100_001 else bestScore - 1
            val score = search(apply(position, move), depth - 1, floor, 100_001)
            if (score > bestScore) { bestScore = score; best.clear(); best.add(move) }
            else if (score == bestScore) best.add(move)
        }
        return best.random(random)
    }
}
