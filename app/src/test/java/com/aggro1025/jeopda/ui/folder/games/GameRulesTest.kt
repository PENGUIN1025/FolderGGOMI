package com.aggro1025.jeopda.ui.folder.games

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class GameRulesTest {
    @Test fun gomokuComputerTakesWinningMoveAndBlocksOpponent() {
        val board = IntArray(225)
        (3..6).forEach { board[7 * 15 + it] = 2 }
        val win = GomokuRules.computerMove(board, GameDifficulty.EASY, Random(1))!!
        assertTrue(GomokuRules.winner(board, win, 2))
        board.fill(0)
        (3..6).forEach { board[7 * 15 + it] = 1 }
        val block = GomokuRules.computerMove(board, GameDifficulty.HARD, Random(2))!!
        assertTrue(GomokuRules.winner(board, block, 1))
    }

    @Test fun sudokuPuzzlesHaveValidSolutionsAndPreserveClues() {
        for (difficulty in GameDifficulty.entries) {
            val puzzle = SudokuRules.create(difficulty, Random(12))
            assertTrue(puzzle.clues.count { it == 0 } >= 30)
            assertTrue(puzzle.solution.all { it in 1..9 })
            assertTrue(puzzle.solution.indices.none { SudokuRules.conflicts(puzzle.solution, it) })
            assertTrue(puzzle.clues.indices.all { puzzle.clues[it] == 0 || puzzle.clues[it] == puzzle.solution[it] })
        }
    }

    @Test fun chessInitialMoveTreeAndCheckmateAreLegal() {
        val initial = ChessRules.initial()
        val first = ChessRules.legalMoves(initial)
        assertEquals(20, first.size)
        assertEquals(400, first.sumOf { ChessRules.legalMoves(ChessRules.apply(initial, it)).size })
        val mate = listOf(ChessRules.Move(53, 45), ChessRules.Move(12, 28), ChessRules.Move(54, 38), ChessRules.Move(3, 39))
        var position = initial
        mate.forEach { move ->
            assertTrue(ChessRules.legalMoves(position).contains(move))
            position = ChessRules.apply(position, move)
        }
        assertTrue(ChessRules.checked(position))
        assertTrue(ChessRules.legalMoves(position).isEmpty())
    }

    @Test fun chessCastlingEnPassantAndPromotion() {
        val castleBoard = IntArray(64).apply { this[4] = -ChessRules.KING; this[60] = ChessRules.KING; this[63] = ChessRules.ROOK }
        val castle = ChessRules.Position(castleBoard)
        val move = ChessRules.Move(60, 62)
        assertTrue(ChessRules.legalMoves(castle).contains(move))
        val castled = ChessRules.apply(castle, move)
        assertEquals(ChessRules.ROOK, castled.board[61])
        assertEquals(ChessRules.KING, castled.board[62])
        val epBoard = IntArray(64).apply { this[4] = -6; this[60] = 6; this[28] = 1; this[27] = -1 }
        val ep = ChessRules.Position(epBoard, enPassant = 19)
        val epMove = ChessRules.Move(28, 19)
        assertTrue(ChessRules.legalMoves(ep).contains(epMove))
        assertEquals(0, ChessRules.apply(ep, epMove).board[27])
        val promote = ChessRules.Position(IntArray(64).apply { this[4] = -6; this[60] = 6; this[8] = 1 })
        val choices = ChessRules.legalMoves(promote).filter { it.from == 8 && it.to == 0 }
        assertEquals(setOf(2, 3, 4, 5), choices.map { it.promotion }.toSet())
    }

    @Test fun snakeGrowsAndCannotReverseIntoItself() {
        val original = SnakeState.start(Random(1)).copy(food = Cell(8, 7))
        val next = original.tick(Cell(-1, 0), Random(1))
        assertEquals(Cell(8, 7), next.body.first())
        assertEquals(4, next.body.size)
        assertEquals(1, next.score)
        val wall = next.copy(body = listOf(Cell(14, 7)))
        assertTrue(wall.tick(Cell(1, 0)).ended)
    }

    @Test fun blocksClearFilledRowsAndSpawnWithinTheBoard() {
        val board = IntArray(BlocksState.WIDTH * BlocksState.HEIGHT)
        val row = (BlocksState.HEIGHT - 1) * BlocksState.WIDTH
        (3 until BlocksState.WIDTH).forEach { board[row + it] = 1 }
        val game = BlocksState(board, listOf(Cell(0, 0), Cell(1, 0), Cell(2, 0)), Cell(0, BlocksState.HEIGHT - 1), 2)
        val next = game.fall(Random(1))
        assertEquals(1, next.lines)
        assertTrue(next.board.all { it == 0 })
        assertTrue(next.active.all { it.inside(BlocksState.WIDTH, BlocksState.HEIGHT) })
    }

    @Test fun basketballAimingCanScoreAndTenShotsEndTheRound() {
        var state = BasketballState(GameDifficulty.EASY)
        // Search the allowed aiming range using the same flight physics as the game.
        val winning = (30..75).any { angle -> (12..26).any { power ->
            var trial = state.copy(angle = angle.toFloat(), power = power / 10f).shoot()
            repeat(160) { trial = trial.tick(.032f) }
            trial.score == 1
        } }
        assertTrue(winning)
        repeat(10) {
            state = state.shoot()
            repeat(160) { state = state.tick(.032f) }
        }
        assertTrue(state.ended)
        assertEquals(10, state.shoot().shots)
    }
}
